package com.example

import android.app.Application
import com.example.di.AppContainer
import com.example.notifications.NotificationChannels

class ItkodersApp : Application() {
    val container: AppContainer by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        // Never initialize App Check or Firebase instances here;
        // MainActivity configures App Check first, then lazily accesses container.
        NotificationChannels.ensureCreated(this)
    }
}
