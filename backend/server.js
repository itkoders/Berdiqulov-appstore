const express = require('express');
const cors = require('cors');
const crypto = require('crypto');
const fs = require('fs');
const multer = require('multer');
const admin = require('firebase-admin');
const { Pool } = require('pg');

const app = express();
app.set('trust proxy', 1);
app.use(cors());
app.use(express.json({ limit: '2mb' }));

const databaseUrl = process.env.DATABASE_URL;
const pool = databaseUrl ? new Pool({
  connectionString: databaseUrl,
  ssl: databaseUrl.includes('neon.tech') ? { rejectUnauthorized: false } : undefined,
  max: 5,
  idleTimeoutMillis: 30000,
  connectionTimeoutMillis: 10000
}) : null;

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
    const decoded = await admin.auth().verifyIdToken(authHeader.slice(7));
    req.user = decoded;
    return next();
  } catch (err) {
    return res.status(401).json({ error: 'Invalid Firebase ID token' });
  }
}

async function requireSuperAdmin(req, res, next) {
  if (!req.user) return res.status(401).json({ error: 'Unauthenticated' });
  if (req.user.email && req.user.email.toLowerCase() === SUPER_ADMIN_EMAIL && req.user.email_verified) {
    return next();
  }
  try {
    const adminDoc = await db.collection('admins').doc(req.user.uid).get();
    if (adminDoc.exists && adminDoc.data().active === true) return next();
  } catch (err) {
    return res.status(503).json({ error: 'Firebase Admin is not configured for admin verification' });
  }
  return res.status(403).json({ error: 'Super Admin access required' });
}

function requireDatabase(req, res, next) {
  if (!pool) return res.status(503).json({ error: 'DATABASE_URL is not configured' });
  return next();
}

app.get('/health', async (_req, res) => {
  if (!pool) {
    return res.status(503).json({ status: 'degraded', service: 'itkoders-app-store-backend', database: 'not_configured' });
  }
  try {
    const result = await pool.query('SELECT current_database() AS database, NOW() AS server_time');
    return res.json({
      status: 'ok',
      service: 'itkoders-app-store-backend',
      database: 'connected',
      databaseName: result.rows[0].database,
      serverTime: result.rows[0].server_time
    });
  } catch (err) {
    return res.status(503).json({ status: 'degraded', database: 'unavailable', error: 'Neon database connection failed' });
  }
});

// Public catalog: only enabled apps are exposed.
app.get('/api/v1/apps', requireDatabase, async (req, res) => {
  try {
    const values = [];
    let where = 'WHERE COALESCE(enabled, TRUE) = TRUE';
    if (req.query.category) {
      values.push(String(req.query.category).slice(0, 80));
      where += ' AND category = $' + values.length;
    }
    if (req.query.q) {
      values.push('%' + String(req.query.q).slice(0, 100) + '%');
      where += ' AND (name ILIKE $' + values.length + ' OR COALESCE(description, \'\') ILIKE $' + values.length + ')';
    }
    const result = await pool.query(
      'SELECT id, name, category, description, icon, version, apk_url, screenshots, featured, enabled, downloads, created_at FROM store_apps ' + where + ' ORDER BY COALESCE(featured, FALSE) DESC, created_at DESC NULLS LAST LIMIT 200',
      values
    );
    return res.json({ apps: result.rows });
  } catch (err) {
    return res.status(500).json({ error: 'Could not load app catalog' });
  }
});

app.get('/api/v1/apps/:id', requireDatabase, async (req, res) => {
  try {
    const result = await pool.query(
      'SELECT id, name, category, description, icon, version, apk_url, screenshots, featured, enabled, downloads, created_at FROM store_apps WHERE id = $1 AND COALESCE(enabled, TRUE) = TRUE',
      [Number(req.params.id)]
    );
    if (!result.rowCount) return res.status(404).json({ error: 'App not found' });
    return res.json({ app: result.rows[0] });
  } catch (err) {
    return res.status(400).json({ error: 'Invalid app id' });
  }
});

app.get('/api/v1/apps/:id/apk', requireDatabase, async (req, res) => {
  try {
    const appId = Number(req.params.id);
    const result = await pool.query(
      'SELECT f.filename, f.content_type, f.data FROM store_apk_files f JOIN store_apps a ON a.id = f.app_id WHERE f.app_id = $1 AND COALESCE(a.enabled, TRUE) = TRUE',
      [appId]
    );
    if (!result.rowCount) return res.status(404).json({ error: 'APK not found' });
    const file = result.rows[0];
    await pool.query('UPDATE store_apps SET downloads = COALESCE(downloads, 0) + 1 WHERE id = $1', [appId]);
    await pool.query('INSERT INTO store_downloads (app_id, created_at) VALUES ($1, NOW())', [appId]);
    res.setHeader('Content-Type', file.content_type || 'application/vnd.android.package-archive');
    res.setHeader('Content-Disposition', 'attachment; filename="' + String(file.filename).replace(/["\\\\]/g, '_') + '"');
    res.setHeader('Content-Length', file.data.length);
    return res.send(file.data);
  } catch (err) {
    return res.status(500).json({ error: 'APK download failed' });
  }
});

// Developer APK upload + ZIP/SHA-256 verification to Firebase Storage.
app.post('/api/v1/developer/upload-apk', requireAuth, upload.single('apk'), async (req, res) => {
  if (!req.file) return res.status(400).json({ error: 'APK file is required' });
  try {
    const buffer = fs.readFileSync(req.file.path);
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
    return res.json({ apkUrl: signedUrl, sha256, fileSizeBytes: buffer.length, objectPath });
  } catch (err) {
    return res.status(503).json({ error: 'Firebase Storage service account or bucket is not configured' });
  } finally {
    fs.unlink(req.file.path, () => {});
  }
});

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
    return res.json({ ok: true, appId, status });
  } catch (err) {
    return res.status(503).json({ error: 'Firebase Admin is not configured or Firestore is unavailable' });
  }
});

const port = Number(process.env.PORT || 8080);
app.listen(port, '0.0.0.0', () => {
  console.log(`ITKODERS APP STORE backend listening on port ${port}`);
});

async function shutdown() {
  if (pool) await pool.end().catch(() => {});
  process.exit(0);
}
process.on('SIGTERM', shutdown);
process.on('SIGINT', shutdown);
