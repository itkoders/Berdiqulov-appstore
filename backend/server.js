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

const db = null; // Firestore is intentionally not used; Neon is the application database.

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
  const allowed = new Set(String(process.env.SUPER_ADMIN_UIDS || '').split(',').map(x => x.trim()).filter(Boolean));
  if (allowed.has(req.user.uid)) return next();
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

// Neon is the source of truth for developer profiles and submitted apps.
app.get('/api/v1/developer/profile', requireAuth, requireDatabase, async (req, res) => {
  try {
    const r = await pool.query('SELECT * FROM store_developers WHERE firebase_uid = $1', [req.user.uid]);
    return res.json({ profile: r.rows[0] || null });
  } catch (err) { return res.status(500).json({ error: 'Could not load developer profile from Neon' }); }
});

app.put('/api/v1/developer/profile', requireAuth, requireDatabase, async (req, res) => {
  const b = req.body || {};
  const studioName = String(b.studioName || '').trim().slice(0, 80);
  const bio = String(b.bio || '').trim().slice(0, 600);
  const supportEmail = String(b.supportEmail || req.user.email || '').trim().slice(0, 160);
  const website = String(b.website || '').trim().slice(0, 256);
  if (!studioName || !supportEmail) return res.status(400).json({ error: 'Studio name and support email are required' });
  try {
    const r = await pool.query(
      `INSERT INTO store_developers (firebase_uid,email,studio_name,bio,support_email,website)
       VALUES ($1,$2,$3,$4,$5,$6)
       ON CONFLICT (firebase_uid) DO UPDATE SET email=EXCLUDED.email,studio_name=EXCLUDED.studio_name,
       bio=EXCLUDED.bio,support_email=EXCLUDED.support_email,website=EXCLUDED.website,updated_at=NOW()
       RETURNING *`,
      [req.user.uid, String(req.user.email || ''), studioName, bio, supportEmail, website]
    );
    return res.json({ profile: r.rows[0] });
  } catch (err) { return res.status(500).json({ error: 'Could not save developer profile to Neon' }); }
});

app.get('/api/v1/developer/apps', requireAuth, requireDatabase, async (req, res) => {
  try {
    const r = await pool.query('SELECT * FROM store_apps WHERE developer_uid=$1 ORDER BY updated_at DESC NULLS LAST,created_at DESC NULLS LAST',[req.user.uid]);
    return res.json({ apps: r.rows });
  } catch (err) { return res.status(500).json({ error: 'Could not load developer apps from Neon' }); }
});

app.post('/api/v1/developer/apps', requireAuth, requireDatabase, async (req, res) => {
  const b = req.body || {};
  const packageName = String(b.packageName || '').trim().slice(0, 200);
  const title = String(b.title || '').trim().slice(0, 120);
  const apkUrl = String(b.apkUrl || '').trim();
  const versionName = String(b.versionName || '1.0').trim().slice(0, 40);
  const versionCode = Math.max(1, Number(b.versionCode || 1));
  const fileSizeBytes = Math.max(0, Number(b.fileSizeBytes || 0));
  const submitForReview = b.submitForReview === true;
  const isBetaRelease = b.isBetaRelease === true;
  if (!packageName || !title || !/^https:\/\//i.test(apkUrl)) return res.status(400).json({ error: 'Package name, title and valid HTTPS APK URL are required' });
  try {
    const isRootAdmin = String(req.user.email || '').toLowerCase() === SUPER_ADMIN_EMAIL && req.user.email_verified === true;
    const devResult = await pool.query('SELECT * FROM store_developers WHERE firebase_uid=$1',[req.user.uid]);
    const dev = devResult.rows[0];
    if (!isRootAdmin && (!dev || dev.approval_status !== 'APPROVED' || dev.suspended)) {
      return res.status(403).json({ error: 'Avval Creator arizasini yuboring va tasdiqlanishini kuting.' });
    }
    if (!isRootAdmin) {
      const count = await pool.query('SELECT COUNT(*)::int AS count FROM store_apps WHERE developer_uid=$1',[req.user.uid]);
      if (count.rows[0].count >= 5) return res.status(403).json({ error: 'Starter tarif limiti: 5 ta ilova.' });
      if (fileSizeBytes > 100 * 1024 * 1024) return res.status(413).json({ error: 'Starter tarif limiti: APK 100 MB dan oshmasin.' });
    }
    const values = [
      title, String(b.categoryName || b.categoryId || '').slice(0,80), String(b.description || '').slice(0,10000),
      String(b.iconUrl || ''), versionName, apkUrl, JSON.stringify(Array.isArray(b.screenshotUrls) ? b.screenshotUrls.slice(0,10) : []),
      false, false, packageName, req.user.uid, String(b.developerName || 'ITKODERS Developer').slice(0,160),
      String(b.shortDescription || '').slice(0,240), submitForReview ? 'PENDING' : 'DRAFT',
      String(b.securityStatus || 'PENDING_REVIEW'), String(b.sha256 || '').slice(0,64), String(b.signingCertSha256 || '').slice(0,64),
      versionCode, fileSizeBytes, Math.max(21,Math.min(36,Number(b.minSdk || 24))),
      JSON.stringify(Array.isArray(b.permissions) ? b.permissions.slice(0,40) : []), String(b.changelog || '').slice(0,2000),
      isBetaRelease, isBetaRelease ? versionName : '', isBetaRelease ? versionCode : 0,
      isBetaRelease ? apkUrl : '', isBetaRelease ? String(b.sha256 || '').slice(0,64) : ''
    ];
    const r = await pool.query(
      `INSERT INTO store_apps
       (name,category,description,icon,version,apk_url,screenshots,featured,enabled,package_name,developer_uid,developer_name,
        short_description,status,security_status,sha256,signing_cert_sha256,version_code,file_size_bytes,min_sdk,permissions,
        changelog,has_beta,beta_version_name,beta_version_code,beta_apk_url,beta_sha256,created_at,updated_at)
       VALUES ($1,$2,$3,$4,$5,$6,$7,$8,$9,$10,$11,$12,$13,$14,$15,$16,$17,$18,$19,$20,$21::jsonb,$22,$23,$24,$25,$26,$27,NOW(),NOW())
       ON CONFLICT (package_name) WHERE package_name IS NOT NULL DO UPDATE SET
        name=EXCLUDED.name,category=EXCLUDED.category,description=EXCLUDED.description,version=EXCLUDED.version,apk_url=EXCLUDED.apk_url,
        developer_uid=EXCLUDED.developer_uid,developer_name=EXCLUDED.developer_name,short_description=EXCLUDED.short_description,
        status=EXCLUDED.status,security_status=EXCLUDED.security_status,sha256=EXCLUDED.sha256,signing_cert_sha256=EXCLUDED.signing_cert_sha256,
        version_code=EXCLUDED.version_code,file_size_bytes=EXCLUDED.file_size_bytes,min_sdk=EXCLUDED.min_sdk,permissions=EXCLUDED.permissions,
        changelog=EXCLUDED.changelog,has_beta=EXCLUDED.has_beta,beta_version_name=EXCLUDED.beta_version_name,
        beta_version_code=EXCLUDED.beta_version_code,beta_apk_url=EXCLUDED.beta_apk_url,beta_sha256=EXCLUDED.beta_sha256,
        enabled=FALSE,updated_at=NOW()
       WHERE store_apps.developer_uid=EXCLUDED.developer_uid RETURNING *`, values
    );
    if (!r.rowCount) return res.status(409).json({ error: 'This package name belongs to another developer' });
    await pool.query('UPDATE store_developers SET app_count=(SELECT COUNT(*) FROM store_apps WHERE developer_uid=$1),updated_at=NOW() WHERE firebase_uid=$1',[req.user.uid]);
    return res.json({ app: r.rows[0] });
  } catch (err) {
    console.error('Neon app submission failed:', err);
    return res.status(500).json({ error: 'Neon app submission failed' });
  }
});


// Generic Neon-backed records for user data, catalog configuration and admin operations.
const USER_COLLECTIONS = new Set(['users','favorites','favorite_folders','notifications','downloads']);
const ADMIN_COLLECTIONS = new Set(['categories','banners','collections','announcements','tariff_plans','reports','admin_actions','store_releases','app_versions']);
const PUBLIC_COLLECTIONS = new Set(['categories','banners','collections','announcements','tariff_plans','store_releases','app_versions']);
const cleanRecordId = value => String(value || '').trim().slice(0,180);


app.get('/api/v1/public/records/:collection',requireDatabase,async(req,res)=>{
  const collection=String(req.params.collection||'');
  if(!PUBLIC_COLLECTIONS.has(collection)) return res.status(404).json({error:'Collection not found'});
  try {
    const r=await pool.query('SELECT record_id AS id,data,created_at,updated_at FROM store_records WHERE collection_name=$1 ORDER BY updated_at DESC LIMIT 500',[collection]);
    return res.json({records:r.rows.map(x=>({id:x.id,...x.data,createdAt:x.created_at,updatedAt:x.updated_at}))});
  } catch(err){return res.status(500).json({error:'Could not load catalog records'});}
});

app.get('/api/v1/public/developers',requireDatabase,async(_req,res)=>{
  try {
    const r=await pool.query("SELECT firebase_uid AS user_id,studio_name,bio,website,support_email,logo_url,approval_status,assigned_plan_id,verified,suspended,total_downloads,average_rating,app_count,created_at,updated_at FROM store_developers WHERE verified=TRUE AND suspended=FALSE ORDER BY total_downloads DESC LIMIT 100");
    return res.json({developers:r.rows});
  } catch(err){return res.status(500).json({error:'Could not load developers'});}
});


app.get('/api/v1/apps/:id/versions',requireDatabase,async(req,res)=>{
  try{
    const r=await pool.query("SELECT record_id AS id,data,created_at FROM store_records WHERE collection_name='app_versions' AND data->>'appId'=$1 AND data->>'appStatus'='APPROVED' ORDER BY created_at DESC LIMIT 100",[String(req.params.id)]);
    return res.json({versions:r.rows.map(x=>({id:x.id,...x.data,createdAt:x.created_at}))});
  }catch(err){return res.status(500).json({error:'Could not load app versions'});}
});
app.post('/api/v1/admin/users/:uid/notifications',requireAuth,requireSuperAdmin,requireDatabase,async(req,res)=>{
  const uid=String(req.params.uid), id=crypto.randomUUID(), b=req.body||{};
  const data={userId:uid,type:String(b.type||'ANNOUNCEMENT'),title:String(b.title||'').slice(0,120),body:String(b.body||'').slice(0,600),targetAppId:String(b.targetAppId||''),read:false};
  try{
    await pool.query("INSERT INTO store_records(collection_name,record_id,user_id,data) VALUES('notifications',$1,$2,$3::jsonb)",[id,uid,JSON.stringify(data)]);
    return res.json({ok:true,id});
  }catch(err){return res.status(500).json({error:'Could not create user notification'});}
});

app.get('/api/v1/apps/:id/reviews',requireDatabase,async(req,res)=>{
  try {
    const r=await pool.query("SELECT record_id AS id,data,created_at,updated_at FROM store_records WHERE collection_name='reviews' AND data->>'appId'=$1 AND COALESCE((data->>'moderatedHidden')::boolean,FALSE)=FALSE ORDER BY created_at DESC LIMIT 200",[String(req.params.id)]);
    return res.json({reviews:r.rows.map(x=>({id:x.id,...x.data,createdAt:x.created_at,updatedAt:x.updated_at}))});
  } catch(err){return res.status(500).json({error:'Could not load reviews'});}
});

app.post('/api/v1/apps/:id/reviews',requireAuth,requireDatabase,async(req,res)=>{
  const rating=Math.max(1,Math.min(5,Number(req.body?.rating||5)));
  const comment=String(req.body?.comment||'').trim().slice(0,1000);
  const id=String(req.params.id)+'_'+req.user.uid;
  try {
    const exists=await pool.query("SELECT data FROM store_records WHERE collection_name='reviews' AND record_id=$1",[id]);
    const old=exists.rows[0]?.data||{};
    const data={...old,appId:String(req.params.id),userId:req.user.uid,userName:String(req.user.name||req.user.email||'ITKODERS User').slice(0,80),rating,comment,reportedCount:old.reportedCount||0,moderatedHidden:false};
    await pool.query("INSERT INTO store_records(collection_name,record_id,user_id,data) VALUES('reviews',$1,'',$2::jsonb) ON CONFLICT(collection_name,record_id) DO UPDATE SET data=EXCLUDED.data,updated_at=NOW()",[id,JSON.stringify(data)]);
    const avg=await pool.query("SELECT AVG((data->>'rating')::numeric) AS avg,COUNT(*) AS count FROM store_records WHERE collection_name='reviews' AND data->>'appId'=$1 AND COALESCE((data->>'moderatedHidden')::boolean,FALSE)=FALSE",[String(req.params.id)]);
    await pool.query('UPDATE store_apps SET average_rating=$2,updated_at=NOW() WHERE id::text=$1 OR package_name=$1',[String(req.params.id),Number(avg.rows[0].avg||0)]);
    return res.json({review:{id,...data}});
  } catch(err){return res.status(500).json({error:'Could not save review'});}
});

app.post('/api/v1/reports',requireAuth,requireDatabase,async(req,res)=>{
  const id=crypto.randomUUID();
  const data={reporterId:req.user.uid,targetType:String(req.body?.targetType||'APP').slice(0,40),targetId:String(req.body?.targetId||'').slice(0,180),appId:String(req.body?.appId||'').slice(0,180),reason:String(req.body?.reason||'').slice(0,120),details:String(req.body?.details||'').slice(0,1000),status:'OPEN',resolutionNote:''};
  try {
    await pool.query("INSERT INTO store_records(collection_name,record_id,user_id,data) VALUES('reports',$1,'',$2::jsonb)",[id,JSON.stringify(data)]);
    return res.json({ok:true,id});
  } catch(err){return res.status(500).json({error:'Could not save report'});}
});

app.get('/api/v1/records/:collection', requireAuth, requireDatabase, async (req,res) => {
  const collection = String(req.params.collection || '');
  const isAdmin = req.user.email_verified && String(req.user.email || '').toLowerCase() === SUPER_ADMIN_EMAIL;
  if (!USER_COLLECTIONS.has(collection) && !ADMIN_COLLECTIONS.has(collection)) return res.status(404).json({error:'Collection not found'});
  if (ADMIN_COLLECTIONS.has(collection) && !isAdmin) return res.status(403).json({error:'Admin access required'});
  try {
    const values=[collection];
    let sql='SELECT record_id,user_id,data,created_at,updated_at FROM store_records WHERE collection_name=$1';
    if (USER_COLLECTIONS.has(collection)) { values.push(req.user.uid); sql+=' AND user_id=$2'; }
    sql+=' ORDER BY updated_at DESC LIMIT 500';
    const result=await pool.query(sql,values);
    return res.json({records:result.rows.map(row=>({id:row.record_id,...row.data,createdAt:row.created_at,updatedAt:row.updated_at}))});
  } catch(err) { return res.status(500).json({error:'Could not load Neon records'}); }
});

app.put('/api/v1/records/:collection/:id', requireAuth, requireDatabase, async (req,res) => {
  const collection=String(req.params.collection||''), id=cleanRecordId(req.params.id);
  const isAdmin=req.user.email_verified && String(req.user.email||'').toLowerCase()===SUPER_ADMIN_EMAIL;
  if ((!USER_COLLECTIONS.has(collection)&&!ADMIN_COLLECTIONS.has(collection))||!id) return res.status(400).json({error:'Invalid record'});
  if (ADMIN_COLLECTIONS.has(collection)&&!isAdmin) return res.status(403).json({error:'Admin access required'});
  const data=req.body?.data && typeof req.body.data==='object' && !Array.isArray(req.body.data) ? req.body.data : req.body;
  if (!data || typeof data!=='object' || Array.isArray(data)) return res.status(400).json({error:'Record data is required'});
  const userId=USER_COLLECTIONS.has(collection)?req.user.uid:'';
  try {
    const result=await pool.query(
      `INSERT INTO store_records(collection_name,record_id,user_id,data)
       VALUES($1,$2,$3,$4::jsonb)
       ON CONFLICT(collection_name,record_id) DO UPDATE SET data=EXCLUDED.data,updated_at=NOW()
       WHERE store_records.user_id=EXCLUDED.user_id OR $5=TRUE
       RETURNING record_id,user_id,data,created_at,updated_at`,
      [collection,id,userId,JSON.stringify(data),isAdmin]
    );
    if(!result.rowCount) return res.status(409).json({error:'Record belongs to another user'});
    return res.json({record:{id:result.rows[0].record_id,...result.rows[0].data}});
  } catch(err) { return res.status(500).json({error:'Could not save Neon record'}); }
});

app.delete('/api/v1/records/:collection/:id', requireAuth, requireDatabase, async (req,res) => {
  const collection=String(req.params.collection||''), id=cleanRecordId(req.params.id);
  const isAdmin=req.user.email_verified && String(req.user.email||'').toLowerCase()===SUPER_ADMIN_EMAIL;
  if ((!USER_COLLECTIONS.has(collection)&&!ADMIN_COLLECTIONS.has(collection))||!id) return res.status(400).json({error:'Invalid record'});
  if (ADMIN_COLLECTIONS.has(collection)&&!isAdmin) return res.status(403).json({error:'Admin access required'});
  try {
    const values=[collection,id];
    let sql='DELETE FROM store_records WHERE collection_name=$1 AND record_id=$2';
    if(USER_COLLECTIONS.has(collection)){values.push(req.user.uid);sql+=' AND user_id=$3';}
    const result=await pool.query(sql,values);
    return res.json({deleted:result.rowCount>0});
  } catch(err) { return res.status(500).json({error:'Could not delete Neon record'}); }
});


app.get('/api/v1/admin/apps',requireAuth,requireSuperAdmin,requireDatabase,async(_req,res)=>{
  try{const r=await pool.query('SELECT * FROM store_apps ORDER BY updated_at DESC LIMIT 1000');return res.json({apps:r.rows});}
  catch(err){return res.status(500).json({error:'Could not load apps'});}
});
app.get('/api/v1/admin/developers',requireAuth,requireSuperAdmin,requireDatabase,async(_req,res)=>{
  try{const r=await pool.query('SELECT * FROM store_developers ORDER BY updated_at DESC LIMIT 1000');return res.json({developers:r.rows});}
  catch(err){return res.status(500).json({error:'Could not load developers'});}
});
app.patch('/api/v1/admin/apps/:id',requireAuth,requireSuperAdmin,requireDatabase,async(req,res)=>{
  const b=req.body||{};
  try{
    const r=await pool.query(
      'UPDATE store_apps SET featured=COALESCE($2,featured),enabled=COALESCE($3,enabled),status=COALESCE($4,status),admin_feedback=COALESCE($5,admin_feedback),version=COALESCE($6,version),version_code=COALESCE($7,version_code),apk_url=COALESCE($8,apk_url),changelog=COALESCE($9,changelog),editor_choice=COALESCE($10,editor_choice),app_of_the_day=COALESCE($11,app_of_the_day),updated_at=NOW() WHERE id::text=$1 OR package_name=$1 RETURNING *',
      [String(req.params.id),typeof b.featured==='boolean'?b.featured:null,typeof b.enabled==='boolean'?b.enabled:null,b.status||null,b.adminFeedback||null,b.versionName||null,b.versionCode||null,b.apkUrl||null,b.changelog||null,typeof b.editorChoice==='boolean'?b.editorChoice:null,typeof b.appOfTheDay==='boolean'?b.appOfTheDay:null]
    );
    if(!r.rowCount)return res.status(404).json({error:'App not found'});
    return res.json({app:r.rows[0]});
  }catch(err){return res.status(500).json({error:'Could not update app'});}
});
app.delete('/api/v1/admin/apps/:id',requireAuth,requireSuperAdmin,requireDatabase,async(req,res)=>{
  try{const r=await pool.query('DELETE FROM store_apps WHERE id::text=$1 OR package_name=$1',[String(req.params.id)]);return res.json({deleted:r.rowCount>0});}
  catch(err){return res.status(500).json({error:'Could not delete app'});}
});
app.patch('/api/v1/admin/developers/:uid',requireAuth,requireSuperAdmin,requireDatabase,async(req,res)=>{
  const b=req.body||{};
  try{
    const r=await pool.query(
      'UPDATE store_developers SET verified=COALESCE($2,verified),suspended=COALESCE($3,suspended),approval_status=COALESCE($4,approval_status),assigned_plan_id=COALESCE($5,assigned_plan_id),admin_note=COALESCE($6,admin_note),updated_at=NOW() WHERE firebase_uid=$1 RETURNING *',
      [String(req.params.uid),typeof b.verified==='boolean'?b.verified:null,typeof b.suspended==='boolean'?b.suspended:null,b.approvalStatus||null,b.assignedPlanId||null,b.adminNote||null]
    );
    if(!r.rowCount)return res.status(404).json({error:'Developer not found'});
    return res.json({developer:r.rows[0]});
  }catch(err){return res.status(500).json({error:'Could not update developer'});}
});
app.patch('/api/v1/admin/users/:uid',requireAuth,requireSuperAdmin,requireDatabase,async(req,res)=>{
  try{
    const r=await pool.query("UPDATE store_records SET data=jsonb_set(data,'{banned}',to_jsonb($2::boolean),true),updated_at=NOW() WHERE collection_name='users' AND record_id=$1 AND user_id=$1 RETURNING data",[String(req.params.uid),!!req.body?.banned]);
    if(!r.rowCount)return res.status(404).json({error:'User profile not found'});
    return res.json({ok:true});
  }catch(err){return res.status(500).json({error:'Could not update user'});}
});
app.post('/api/v1/apps/:id/download',requireAuth,requireDatabase,async(req,res)=>{
  try{const r=await pool.query('UPDATE store_apps SET downloads=COALESCE(downloads,0)+1,updated_at=NOW() WHERE id::text=$1 OR package_name=$1',[String(req.params.id)]);return res.json({ok:true,updated:r.rowCount>0});}
  catch(err){return res.status(500).json({error:'Could not update download count'});}
});

app.get('/api/v1/admin/users',requireAuth,requireSuperAdmin,requireDatabase,async(_req,res)=>{
  try {
    const r=await pool.query("SELECT record_id AS id,data,created_at,updated_at FROM store_records WHERE collection_name='users' ORDER BY updated_at DESC LIMIT 1000");
    return res.json({users:r.rows.map(x=>({id:x.id,...x.data,createdAt:x.created_at,updatedAt:x.updated_at}))});
  } catch(err){return res.status(500).json({error:'Could not load users'});}
});

app.get('/api/v1/admin/records/:collection',requireAuth,requireSuperAdmin,requireDatabase,async(req,res)=>{
  const collection=String(req.params.collection||'');
  if(!ADMIN_COLLECTIONS.has(collection)) return res.status(404).json({error:'Collection not found'});
  try {
    const r=await pool.query('SELECT record_id AS id,data,created_at,updated_at FROM store_records WHERE collection_name=$1 ORDER BY updated_at DESC LIMIT 1000',[collection]);
    return res.json({records:r.rows.map(x=>({id:x.id,...x.data,createdAt:x.created_at,updatedAt:x.updated_at}))});
  } catch(err){return res.status(500).json({error:'Could not load admin records'});}
});

// Developer APK upload + ZIP/SHA-256 verification to Firebase Storage.
app.post('/api/v1/developer/upload-apk', requireAuth, requireDatabase, upload.single('apk'), async (req,res) => {
  if(!req.file) return res.status(400).json({error:'APK file is required'});
  try {
    const buffer=fs.readFileSync(req.file.path);
    if(buffer.length<4||buffer[0]!==0x50||buffer[1]!==0x4b) return res.status(400).json({error:'Invalid APK container signature'});
    const sha256=crypto.createHash('sha256').update(buffer).digest('hex');
    const id=crypto.randomUUID();
    const filename=String(req.file.originalname||'application.apk').replace(/[^a-zA-Z0-9._-]/g,'_').slice(0,180);
    await pool.query(
      'INSERT INTO store_uploads(id,firebase_uid,filename,content_type,data,sha256,file_size_bytes) VALUES($1,$2,$3,$4,$5,$6,$7)',
      [id,req.user.uid,filename,'application/vnd.android.package-archive',buffer,sha256,buffer.length]
    );
    const base=(process.env.PUBLIC_BASE_URL||'https://itkoders-app-store-api.onrender.com').replace(/\\/$/,'');
    return res.json({apkUrl:base+'/api/v1/uploads/'+id+'/apk',sha256,fileSizeBytes:buffer.length,uploadId:id});
  } catch(err) {
    console.error('Neon APK upload failed:',err);
    return res.status(503).json({error:'APK faylini Neon bazasiga saqlab bo‘lmadi'});
  } finally { fs.unlink(req.file.path,()=>{}); }
});

app.get('/api/v1/uploads/:id/apk',requireDatabase,async(req,res)=>{
  try {
    const r=await pool.query('SELECT filename,content_type,data FROM store_uploads WHERE id=$1',[req.params.id]);
    if(!r.rowCount) return res.status(404).json({error:'APK not found'});
    const file=r.rows[0];
    res.setHeader('Content-Type',file.content_type);
    res.setHeader('Content-Disposition','attachment; filename="'+String(file.filename).replace(/["\\\\]/g,'_')+'"');
    res.setHeader('Content-Length',file.data.length);
    return res.send(file.data);
  } catch(err){return res.status(500).json({error:'APK download failed'});}
});

app.post('/api/v1/admin/moderate-app', requireAuth, requireSuperAdmin, requireDatabase, async(req,res)=>{
  const {appId,status,feedback}=req.body||{};
  if(!appId||!['APPROVED','REJECTED','SUSPENDED'].includes(status)) return res.status(400).json({error:'Invalid appId or status'});
  try {
    const r=await pool.query(
      'UPDATE store_apps SET status=$2,enabled=$3,admin_feedback=$4,security_status=$5,updated_at=NOW() WHERE id::text=$1 OR package_name=$1 RETURNING id,name,package_name',
      [String(appId),status,status==='APPROVED',String(feedback||'').slice(0,500),status==='APPROVED'?'VERIFIED':'PENDING_REVIEW']
    );
    if(!r.rowCount) return res.status(404).json({error:'Application not found'});
    await pool.query(
      "INSERT INTO store_records(collection_name,record_id,user_id,data) VALUES('admin_actions',$1,'',$2::jsonb)",
      [crypto.randomUUID(),JSON.stringify({adminId:req.user.uid,adminEmail:req.user.email||SUPER_ADMIN_EMAIL,action:'SERVER_MODERATE_'+status,targetType:'APP',targetId:String(appId),details:String(feedback||''),createdAt:new Date().toISOString()})]
    );
    return res.json({ok:true,appId,status});
  } catch(err){console.error('Neon moderation failed:',err);return res.status(500).json({error:'Neon moderation failed'});}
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
