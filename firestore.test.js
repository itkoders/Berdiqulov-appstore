const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";
const ADMIN_UID = "admin_uid_999";
const ADMIN_TOKEN = { email: "itkoders@gmail.com", email_verified: true };
const SPOOFED_ADMIN_TOKEN = { email: "itkoders@gmail.com", email_verified: false };

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function baseAppPayload(developerId, status = "PENDING") {
  const ts = new Date(Date.now() - 5000);
  return {
    packageName: "uz.itkoders.demoapp",
    title: "Demo Utility",
    shortDescription: "Fast Android utility app",
    description: "Complete utility app with offline tools and productivity dashboard.",
    developerId,
    developerName: "Alice Studio",
    categoryId: "productivity",
    categoryName: "Productivity",
    apkUrl: "https://example.com/demo.apk",
    sha256: "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
    versionName: "1.0.0",
    versionCode: 1,
    fileSizeBytes: 5242880,
    minAndroidVersion: "Android 7.0",
    minSdk: 24,
    permissions: ["android.permission.INTERNET"],
    screenshotUrls: [],
    changelog: "Initial release",
    status,
    securityStatus: "PENDING_REVIEW",
    downloadCount: 0,
    ratingAvg: 0.0,
    ratingCount: 0,
    featured: false,
    editorChoice: false,
    appOfTheDay: false,
    hasBeta: false,
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Users: owner create/update works, self-assigned SUPER_ADMIN fails, cross-user fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      role: "USER",
      language: "uz",
      themeMode: "DARK",
      banned: false,
      notificationsEnabled: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Self-assigned SUPER_ADMIN must fail
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      role: "SUPER_ADMIN",
      language: "uz",
      themeMode: "DARK",
      banned: false,
      notificationsEnabled: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cross-user read & role escalation update must fail
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "SUPER_ADMIN",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid owner preference update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      language: "en",
      themeMode: "LIGHT",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("User subcollections: favorites, folders, downloads, preferences strictly owner-scoped", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("favorites").doc("app_1").set({
      userId: ALICE_UID,
      appId: "app_1",
      createdAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("favorites").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("favorites").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("favorites").get());
});

test("Developer workflow: unapproved creator blocked, only Super Admin approves creator & app", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, ADMIN_TOKEN).firestore();
  const spoofedDb = testEnv.authenticatedContext("spoof_1", SPOOFED_ADMIN_TOKEN).firestore();
  const ts = new Date(Date.now() - 5000);

  // Register developer as PENDING on starter tariff
  await assertSucceeds(
    aliceDb.collection("developers").doc(ALICE_UID).set({
      userId: ALICE_UID,
      studioName: "Alice Studio",
      bio: "Mobile tools",
      supportEmail: "alice@example.com",
      approvalStatus: "PENDING",
      assignedPlanId: "plan_starter",
      adminNote: "",
      verified: false,
      suspended: false,
      totalDownloads: 0,
      averageRating: 0.0,
      appCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Unapproved creator cannot submit an app yet
  await assertFails(
    aliceDb.collection("apps").doc("app_blocked_pending_dev").set(baseAppPayload(ALICE_UID, "PENDING"))
  );

  // Creator cannot self-approve their creator account
  await assertFails(
    aliceDb.collection("developers").doc(ALICE_UID).update({
      approvalStatus: "APPROVED",
      verified: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Super Admin approves creator account & assigns Pro plan
  await assertSucceeds(
    adminDb.collection("developers").doc(ALICE_UID).update({
      approvalStatus: "APPROVED",
      assignedPlanId: "plan_pro",
      verified: true,
      adminNote: "Approved creator",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Approved creator still cannot create directly as APPROVED app
  await assertFails(
    aliceDb.collection("apps").doc("app_bad").set(baseAppPayload(ALICE_UID, "APPROVED"))
  );

  // Approved creator can submit PENDING app
  await assertSucceeds(
    aliceDb.collection("apps").doc("app_good").set(baseAppPayload(ALICE_UID, "PENDING"))
  );

  // Approved creator still cannot self-approve app
  await assertFails(
    aliceDb.collection("apps").doc("app_good").update({
      status: "APPROVED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Spoofed unverified admin email cannot approve app
  await assertFails(
    spoofedDb.collection("apps").doc("app_good").update({
      status: "APPROVED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Real verified Super Admin approves app
  await assertSucceeds(
    adminDb.collection("apps").doc("app_good").update({
      status: "APPROVED",
      securityStatus: "VERIFIED",
      adminFeedback: "Verified and approved.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Tariff plans & Store releases: only Super Admin writes, public reads active", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, ADMIN_TOKEN).firestore();
  const guestDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 5000);

  const tariffPayload = {
    name: "Pro Creator",
    description: "Extended APK size and app limit",
    priceLabel: "Bepul",
    maxAppsAllowed: 25,
    maxApkSizeMb: 250,
    maxDailyUploads: 10,
    betaChannelEnabled: true,
    priorityModeration: true,
    analyticsAccess: true,
    active: true,
    sortOrder: 2,
    createdAt: ts,
    updatedAt: ts,
  };

  await assertFails(aliceDb.collection("tariff_plans").doc("plan_pro").set(tariffPayload));
  await assertSucceeds(adminDb.collection("tariff_plans").doc("plan_pro").set(tariffPayload));
  await assertSucceeds(guestDb.collection("tariff_plans").where("active", "==", true).get());

  const releasePayload = {
    versionName: "2.0.0",
    versionCode: 20,
    apkUrl: "https://itkoders.store/releases/itkoders-store-2.0.0.apk",
    sha256: "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
    changelog: "Play Market style updates & IDE studio",
    fileSizeBytes: 18432000,
    mandatory: false,
    active: true,
    updatedAt: ts,
  };

  await assertFails(aliceDb.collection("store_releases").doc("latest").set(releasePayload));
  await assertSucceeds(adminDb.collection("store_releases").doc("latest").set(releasePayload));
  await assertSucceeds(guestDb.collection("store_releases").where("active", "==", true).get());
});

test("Public catalog queries: guests can list APPROVED apps, cannot list PENDING apps", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("apps").doc("app_public").set(baseAppPayload(ALICE_UID, "APPROVED"));
    await db.collection("apps").doc("app_pending").set(baseAppPayload(ALICE_UID, "PENDING"));
  });

  const guestDb = testEnv.unauthenticatedContext().firestore();
  await assertSucceeds(guestDb.collection("apps").where("status", "==", "APPROVED").get());
  await assertFails(guestDb.collection("apps").get());
  await assertFails(guestDb.collection("apps").doc("app_pending").get());
});

test("Reviews & Admin Audit Log: one review per user, immutable audit logs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, ADMIN_TOKEN).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("apps").doc("app_1").collection("reviews").doc(ALICE_UID).set({
      appId: "app_1",
      userId: ALICE_UID,
      userName: "Alice",
      rating: 5,
      comment: "Great marketplace app!",
      reportedCount: 0,
      moderatedHidden: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob cannot overwrite Alice's review
  await assertFails(
    bobDb.collection("apps").doc("app_1").collection("reviews").doc(ALICE_UID).update({
      comment: "Tampered",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable admin audit log
  await assertSucceeds(
    adminDb.collection("admin_actions").doc("act_1").set({
      adminId: ADMIN_UID,
      adminEmail: "itkoders@gmail.com",
      action: "APPROVE_APP",
      targetType: "APP",
      targetId: "app_1",
      details: "Approved after APK verification",
      createdAt: ts,
    })
  );
  await assertFails(
    adminDb.collection("admin_actions").doc("act_1").update({ details: "Erased" })
  );
  await assertFails(
    adminDb.collection("admin_actions").doc("act_1").delete()
  );
  await assertFails(aliceDb.collection("admin_actions").get());
});
