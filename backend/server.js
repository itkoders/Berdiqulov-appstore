const express = require('express');
const cors = require('cors');
const crypto = require('crypto');
const fs = require('fs');
const multer = require('multer');
const admin = require('firebase-admin');

if (!admin.apps.length) {
  admin.initializeApp({
    storageBucket: process.env.FIREBASE_STORAGE_BUCKET || 'talim-markazi-e7ad3.firebasestorage.app'
  });
}

const dbId = process.env.FIRESTORE_DATABASE_ID || 'ai-studio-android-itkoders-5602b465-1da1-4fcd-a266-88363b623892';
const db = admin.firestore();
if (typeof db.settings === 'function') {
  db.settings({ databaseId: dbId });
}

const app = express();
app.use(cors());
app.use(express.json());

const upload = multer({
  dest: '/tmp/itkoders_uploads/',
  limits: { fileSize: 150 * 1024 * 1024 }
});

const SUPER_ADMIN_EMAIL = (process.env.SUPER_ADMIN_EMAIL || 'itkoders@gmail.com').toLowerCase();

async function requireAuth(req, res, next) {
  try {
    const authHeader = req.headers.authorization || '';
    if (!authHeader.startsWith('Bearer ')) {
      return res.status(401).json({ error: 'Missing Firebase ID token' });
    }
    const token = authHeader.slice(7);
    const decoded = await admin.auth().verifyIdToken(token);
    req.user = decoded;
    next();
  } catch (err) {
    return res.status(401).json({ error: 'Invalid Firebase ID token' });
  }
}

async function requireSuperAdmin(req, res, next) {
  if (!req.user) return res.status(401).json({ error: 'Unauthenticated' });
  if (req.user.email && req.user.email.toLowerCase() === SUPER_ADMIN_EMAIL && req.user.email_verified) {
    return next();
  }
  const adminDoc = await db.collection('admins').doc(req.user.uid).get();
  if (adminDoc.exists && adminDoc.data().active === true) {
    return next();
  }
  return res.status(403).json({ error: 'Super Admin access required' });
}

app.get('/health', (_req, res) => {
  res.json({ status: 'ok', service: 'itkoders-app-store-backend', databaseId: dbId });
});

// Developer APK upload + server-side ZIP/SHA-256 verification
app.post('/api/v1/developer/upload-apk', requireAuth, upload.single('apk'), async (req, res) => {
  if (!req.file) {
    return res.status(400).json({ error: 'APK file is required' });
  }
  try {
    const buffer = fs.readFileSync(req.file.path);
    // Verify ZIP/APK magic header (PK\x03\x04)
    if (buffer.length < 4 || buffer[0] !== 0x50 || buffer[1] !== 0x4b) {
      return res.status(400).json({ error: 'Invalid APK container signature' });
    }
    const sha256 = crypto.createHash('sha256').update(buffer).digest('hex');
    const bucket = admin.storage().bucket();
    const safeName = req.file.originalname.replace(/[^a-zA-Z0-9._-]/g, '_');
    const objectPath = `apks/${req.user.uid}/${Date.now()}_${safeName}`;
    await bucket.file(objectPath).save(buffer, {
      contentType: 'application/vnd.android.package-archive',
      metadata: { metadata: { uploadedBy: req.user.uid, sha256 } }
    });
    const [signedUrl] = await bucket.file(objectPath).getSignedUrl({
      action: 'read',
      expires: Date.now() + 365 * 24 * 60 * 60 * 1000
    });
    res.json({ apkUrl: signedUrl, sha256, fileSizeBytes: buffer.length, objectPath });
  } catch (err) {
    res.status(500).json({ error: err.message });
  } finally {
    fs.unlink(req.file.path, () => {});
  }
});

// Super Admin moderation + FCM push notification broadcast
app.post('/api/v1/admin/moderate-app', requireAuth, requireSuperAdmin, async (req, res) => {
  const { appId, status, feedback } = req.body || {};
  if (!appId || !['APPROVED', 'REJECTED', 'SUSPENDED'].includes(status)) {
    return res.status(400).json({ error: 'Invalid appId or status' });
  }
  try {
    const appRef = db.collection('apps').doc(appId);
    const snap = await appRef.get();
    if (!snap.exists) return res.status(404).json({ error: 'Application not found' });

    const data = snap.data();
    await appRef.update({
      status,
      adminFeedback: String(feedback || '').slice(0, 500),
      securityStatus: status === 'APPROVED' ? 'VERIFIED' : 'PENDING_REVIEW',
      updatedAt: admin.firestore.FieldValue.serverTimestamp()
    });

    if (status === 'APPROVED') {
      await admin.messaging().send({
        topic: 'new_apps',
        notification: {
          title: `Yangi ilova: ${data.title}`,
          body: data.shortDescription || 'ITKODERS APP STORE katalogiga qo\'shildi'
        },
        data: { target_app_id: appId }
      }).catch(() => {});
    }

    await db.collection('admin_actions').add({
      adminId: req.user.uid,
      adminEmail: req.user.email || SUPER_ADMIN_EMAIL,
      action: `SERVER_MODERATE_${status}`,
      targetType: 'APP',
      targetId: appId,
      details: String(feedback || ''),
      createdAt: admin.firestore.FieldValue.serverTimestamp()
    });

    res.json({ ok: true, appId, status });
  } catch (err) {
    res.status(500).json({ error: err.message });
  }
});

const port = process.env.PORT || 8080;
app.listen(port, () => {
  console.log(`ITKODERS APP STORE backend listening on port ${port}`);
});
