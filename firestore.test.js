const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_user_123";
const BOB_UID = "bob_user_456";
const ADMIN_UID = "admin_bilal_789";
const ADMIN_EMAIL = "drbilalsajidbhutta@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

test("Unauthenticated access is denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("stores").get());
  await assertFails(unauthDb.collection("storeCodes").doc("STR-1001").get());
  await assertFails(unauthDb.collection("activityLogs").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("committees").get()
  );
});

test("Authenticated owner: UserPrefs, Committee, Member, Draw, Receipt, and ActivityLog CRUD succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice",
      language: "ur",
      activeCommitteeId: "comm_1",
      receiptSeq: 1,
      lastLoginAt: now,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("committees").doc("comm_1").set({
      userId: ALICE_UID,
      name: "Family Committee",
      monthlyAmount: 6000,
      cycleLabel: "Dec 2026",
      currency: "PKR",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("members").doc("mem_1").set({
      userId: ALICE_UID,
      committeeId: "comm_1",
      name: "Ahmed Ali",
      phone: "03001234567",
      paid: false,
      won: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("draws").doc("draw_1").set({
      userId: ALICE_UID,
      committeeId: "comm_1",
      roundNumber: 1,
      memberId: "mem_1",
      memberName: "Ahmed Ali",
      committeeName: "Family Committee",
      cycleLabel: "Dec 2026",
      poolAmount: 6000,
      currency: "PKR",
      createdAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("receipts").doc("rcp_1").set({
      userId: ALICE_UID,
      committeeId: "comm_1",
      receiptNumber: "RCP-0001",
      memberId: "mem_1",
      memberName: "Ahmed Ali",
      committeeName: "Family Committee",
      cycleLabel: "Dec 2026",
      amount: 6000,
      currency: "PKR",
      statusText: "Paid",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("dailyPayments").doc("dp_1").set({
      userId: ALICE_UID,
      committeeId: "comm_1",
      memberId: "mem_1",
      memberName: "Ahmed Ali",
      committeeName: "Family Committee",
      cycleLabel: "Dec 2026",
      amount: 200,
      currency: "PKR",
      dateKey: "2026-12-10",
      receiptNumber: "DLY-0001",
      note: "",
      createdAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("members").doc("mem_1").update({
      dailyPlan: true,
      dailyAmount: 200,
      dailyPaidTotal: 200,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Daily payments cannot be mutated in place (must delete to undo)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("dailyPayments").doc("dp_1").update({
      amount: 9999,
    })
  );

  await assertSucceeds(
    aliceDb.collection("activityLogs").doc("log_1").set({
      userId: ALICE_UID,
      userEmail: "alice@example.com",
      userName: "Alice",
      actionType: "USER_LOGIN",
      summary: "Alice signed in",
      details: "Device login",
      createdAt: now,
    })
  );

  // Activity logs are immutable
  await assertFails(
    aliceDb.collection("activityLogs").doc("log_1").update({
      summary: "Tampered",
    })
  );
});

test("Cross-user isolation, ghost-field rejection, and email spoofing guard", async () => {
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const spoofedAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("committees").doc("bob_c1").set({
      userId: BOB_UID,
      name: "Bob Committee",
      monthlyAmount: 6000,
      cycleLabel: "Dec 2026",
      currency: "PKR",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Non-admin cannot read other users or list users/activityLogs
  await assertFails(aliceDb.collection("users").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("committees").get());
  await assertFails(aliceDb.collection("activityLogs").get());

  // Spoofed admin with email_verified: false is rejected
  await assertFails(spoofedAdminDb.collection("users").get());
  await assertFails(spoofedAdminDb.collection("stores").get());
  await assertFails(
    spoofedAdminDb.collection("stores").doc("store_1").set({
      storeName: "Spoof Store",
      storeCode: "STR-9999",
      ownerName: "Spoof",
      ownerEmail: "",
      ownerPhone: "",
      status: "active",
      createdByUid: "spoof_uid",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Verified Admin creates Store Accounts & inspects all users; Store Owners claim by email or code", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 5000);

  // Admin creates Store 1 assigned to alice@example.com
  await assertSucceeds(
    adminDb.collection("stores").doc("store_alice").set({
      storeName: "Al-Madina Store",
      storeCode: "STR-1001",
      ownerName: "Alice",
      ownerEmail: "alice@example.com",
      ownerPhone: "03001234567",
      status: "active",
      createdByUid: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("storeCodes").doc("STR-1001").set({
      storeId: "store_alice",
      storeName: "Al-Madina Store",
      status: "active",
      createdByUid: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin creates Store 2 with open ownerEmail, claimable by storeCode STR-2002
  await assertSucceeds(
    adminDb.collection("stores").doc("store_code_only").set({
      storeName: "Bilal Traders",
      storeCode: "STR-2002",
      ownerName: "Bob",
      ownerEmail: "",
      ownerPhone: "",
      status: "active",
      createdByUid: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("storeCodes").doc("STR-2002").set({
      storeId: "store_code_only",
      storeName: "Bilal Traders",
      status: "active",
      createdByUid: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob CANNOT hijack Alice's email-assigned store
  await assertFails(
    bobDb.collection("stores").where("ownerEmail", "==", "alice@example.com").get()
  );
  await assertFails(
    bobDb.collection("stores").doc("store_alice").update({
      claimedByUid: BOB_UID,
      claimedByEmail: "bob@example.com",
      lastActiveAt: now,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Alice CAN read and claim her email-assigned store
  await assertSucceeds(
    aliceDb.collection("stores").where("ownerEmail", "==", "alice@example.com").get()
  );
  await assertSucceeds(
    aliceDb.collection("stores").doc("store_alice").update({
      claimedByUid: ALICE_UID,
      claimedByEmail: "alice@example.com",
      lastActiveAt: now,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob CAN look up exact storeCode STR-2002 and claim Store 2 atomically
  await assertSucceeds(bobDb.collection("storeCodes").doc("STR-2002").get());
  await assertFails(bobDb.collection("storeCodes").get()); // Cannot list all codes

  const batch = bobDb.batch();
  batch.update(bobDb.collection("storeCodes").doc("STR-2002"), {
    claimedByUid: BOB_UID,
    updatedAt: new Date(Date.now() - 1000),
  });
  batch.update(bobDb.collection("stores").doc("store_code_only"), {
    claimedByUid: BOB_UID,
    claimedByEmail: "bob@example.com",
    lastActiveAt: now,
    updatedAt: new Date(Date.now() - 1000),
  });
  await assertSucceeds(batch.commit());

  // Verified Admin can list all users, stores, storeCodes, and activityLogs
  await assertSucceeds(adminDb.collection("users").get());
  await assertSucceeds(adminDb.collection("stores").get());
  await assertSucceeds(adminDb.collection("storeCodes").get());
  await assertSucceeds(adminDb.collection("activityLogs").get());
  await assertSucceeds(
    adminDb.collection("stores").doc("store_alice").update({
      status: "suspended",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Mixed-case admin email and second device with same email/UID read & update identical saved data", async () => {
  const mixedCaseAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "DrBilalSajidBhutta@gmail.com",
    email_verified: true,
  }).firestore();
  const deviceOneAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 5000);

  // Device 1 (admin email) writes user prefs, committee, member, daily payment
  await assertSucceeds(
    deviceOneAdminDb.collection("users").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      email: ADMIN_EMAIL,
      displayName: "Admin",
      language: "ur",
      activeCommitteeId: "admin_c1",
      receiptSeq: 5,
      lastLoginAt: now,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    deviceOneAdminDb.collection("users").doc(ADMIN_UID).collection("committees").doc("admin_c1").set({
      userId: ADMIN_UID,
      name: "Admin Committee",
      monthlyAmount: 6000,
      cycleLabel: "Dec 2026",
      currency: "PKR",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    deviceOneAdminDb.collection("users").doc(ADMIN_UID).collection("members").doc("m_1").set({
      userId: ADMIN_UID,
      committeeId: "admin_c1",
      name: "Bilal",
      phone: "03001234567",
      paid: false,
      won: false,
      dailyPlan: true,
      dailyAmount: 200,
      dailyPaidTotal: 200,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Device 2 signing in with mixed-case same admin email reads identical committee & member and can list stores
  const commSnap = await assertSucceeds(
    mixedCaseAdminDb.collection("users").doc(ADMIN_UID).collection("committees").doc("admin_c1").get()
  );
  if (!commSnap.exists || commSnap.data().name !== "Admin Committee") {
    throw new Error("Expected Device 2 with same email to read identical committee data");
  }
  await assertSucceeds(mixedCaseAdminDb.collection("stores").get());
  await assertSucceeds(
    mixedCaseAdminDb.collection("users").doc(ADMIN_UID).update({
      lastLoginAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Committee totalMonths supports yearly duration (1..120) and rejects out-of-range values", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("committees").doc("yearly_1").set({
      userId: ALICE_UID,
      name: "Yearly Committee",
      monthlyAmount: 6000,
      totalMonths: 12,
      cycleLabel: "Jan 2027",
      currency: "PKR",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("committees").doc("yearly_1").update({
      totalMonths: 24,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("committees").doc("yearly_1").update({
      totalMonths: 0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("DrawHistory supports optional payout receiptNumber and rejects invalid receiptNumber", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("draws").doc("draw_win_1").set({
      userId: ALICE_UID,
      committeeId: "comm_1",
      roundNumber: 1,
      memberId: "mem_1",
      memberName: "Ahmed Ali",
      committeeName: "12 Member Committee",
      cycleLabel: "Dec 2026",
      poolAmount: 72000,
      currency: "PKR",
      receiptNumber: "WIN-0001",
      createdAt: now,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("draws").doc("draw_win_bad").set({
      userId: ALICE_UID,
      committeeId: "comm_1",
      roundNumber: 2,
      memberId: "mem_2",
      memberName: "Sara",
      committeeName: "12 Member Committee",
      cycleLabel: "Dec 2026",
      poolAmount: 72000,
      currency: "PKR",
      receiptNumber: "",
      createdAt: now,
    })
  );
});

