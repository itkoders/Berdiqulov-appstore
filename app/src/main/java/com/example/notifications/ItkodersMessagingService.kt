package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.example.MainActivity
import com.example.R
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

object NotificationChannels {
    const val CHANNEL_DOWNLOADS = "itkoders_downloads"
    const val CHANNEL_UPDATES = "itkoders_updates"
    const val CHANNEL_ANNOUNCEMENTS = "itkoders_announcements"

    fun ensureCreated(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channels = listOf(
                NotificationChannel(
                    CHANNEL_DOWNLOADS,
                    "APK Downloads",
                    NotificationManager.IMPORTANCE_LOW
                ).apply { description = "APK download progress and verification status" },
                NotificationChannel(
                    CHANNEL_UPDATES,
                    "App Updates & Reviews",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply { description = "Available app updates and developer submission statuses" },
                NotificationChannel(
                    CHANNEL_ANNOUNCEMENTS,
                    "Marketplace Announcements",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply { description = "Important marketplace announcements and security alerts" }
            )
            channels.forEach { manager.createNotificationChannel(it) }
        }
    }

    fun showLocalNotification(
        context: Context,
        notificationId: Int,
        channelId: String,
        title: String,
        body: String,
        targetAppId: String? = null
    ) {
        ensureCreated(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val intent = if (!targetAppId.isNullOrBlank()) {
            Intent(Intent.ACTION_VIEW, "itkoders://app/$targetAppId".toUri(), context, MainActivity::class.java)
        } else {
            Intent(context, MainActivity::class.java)
        }.apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(notificationId, notification)
    }

    fun subscribeDefaultTopics(context: Context) {
        try {
            if (com.google.firebase.FirebaseApp.getApps(context).isEmpty()) return
            FirebaseMessaging.getInstance().subscribeToTopic("all_users")
            FirebaseMessaging.getInstance().subscribeToTopic("security_alerts")
        } catch (e: Exception) {
            Log.w("FCM", "Topic subscription skipped: ${e.message}")
        }
    }
}

class ItkodersMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d("ItkodersFCM", "FCM token refreshed (length=${token.length})")
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val title = message.notification?.title ?: message.data["title"] ?: "ITKODERS APP STORE"
        val body = message.notification?.body ?: message.data["body"] ?: ""
        val targetAppId = message.data["appId"]
        val type = message.data["type"] ?: "ANNOUNCEMENT"
        val channel = if (type == "UPDATE" || type == "APPROVAL") {
            NotificationChannels.CHANNEL_UPDATES
        } else {
            NotificationChannels.CHANNEL_ANNOUNCEMENTS
        }
        if (body.isNotBlank()) {
            NotificationChannels.showLocalNotification(
                context = applicationContext,
                notificationId = (System.currentTimeMillis() and 0x7FFFFFFF).toInt(),
                channelId = channel,
                title = title,
                body = body,
                targetAppId = targetAppId
            )
        }
    }
}
