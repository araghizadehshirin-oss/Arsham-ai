const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const ALICE_EMAIL = "alice@example.com";
const BOB_UID = "bob_456";
const BOB_EMAIL = "bob@example.com";
const ADMIN_UID = "admin_arsham";
const ADMIN_EMAIL = "arshamabdolhoseinzadeh@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfile(uid, email, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    userId: uid,
    email,
    firstName: "علی",
    lastName: "رضایی",
    nationalId: "0012345679",
    phoneNumber: "09123456789",
    privacyAccepted: true,
    totalMessages: 0,
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

function validMessage(uid, overrides = {}) {
  return {
    userId: uid,
    role: "user",
    mode: "chat",
    content: "سلام آرشام! منظومه شمسی چند سیاره دارد؟",
    meta: "gemini-4-hydrogen",
    createdAt: new Date(Date.now() - 2000),
    ...overrides,
  };
}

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write profiles or messages", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").get());
  await assertFails(db.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, ALICE_EMAIL)));
  await assertFails(db.collection("users").doc(ALICE_UID).collection("messages").get());
});

test("Regular user creates valid profile, updates allowed fields, cannot spoof email or nationalId", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: ALICE_EMAIL,
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, ALICE_EMAIL))
  );

  // Reject spoofed email on create
  await assertFails(
    aliceDb.collection("users").doc("spoof_user").set(validProfile("spoof_user", ADMIN_EMAIL))
  );

  // Allowed partial update (e.g., incrementing totalMessages & updating phone)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      phoneNumber: "09120001122",
      totalMessages: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject owner modifying immutable nationalId
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      nationalId: "1111111111",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field injection
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      totalMessages: 3,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Cross-user PII & message isolation blocks Alice from reading Bob or listing users", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminBypass = ctx.firestore();
    await adminBypass.collection("users").doc(BOB_UID).set(validProfile(BOB_UID, BOB_EMAIL));
    await adminBypass.collection("users").doc(BOB_UID).collection("messages").doc("msg1").set(validMessage(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: ALICE_EMAIL,
    email_verified: true,
  }).firestore();

  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("messages").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("messages").doc("msg2").set(validMessage(BOB_UID)));
});

test("Unverified email spoofing admin Gmail is strictly denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(BOB_UID).set(validProfile(BOB_UID, BOB_EMAIL));
  });

  const spoofDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();

  await assertFails(spoofDb.collection("users").get());
  await assertFails(spoofDb.collection("users").doc(BOB_UID).get());
});

test("Verified admin arshamabdolhoseinzadeh@gmail.com can list users and read/delete messages", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, ALICE_EMAIL));
    await db.collection("users").doc(ALICE_UID).collection("messages").doc("m1").set(validMessage(ALICE_UID));
  });

  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  await assertSucceeds(adminDb.collection("users").get());
  await assertSucceeds(adminDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(adminDb.collection("users").doc(ALICE_UID).collection("messages").get());
  await assertSucceeds(adminDb.collection("users").doc(ALICE_UID).collection("messages").doc("m1").delete());
});

test("Messages are append-only for owners and cannot be updated or deleted by regular users", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: ALICE_EMAIL,
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("messages").doc("m1").set(validMessage(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("messages").doc("m2").set(
      validMessage(ALICE_UID, { role: "model", mode: "music_lyrics", content: "شعر و آکورد..." })
    )
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("messages").get()
  );

  // Reject message update & delete by owner
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("messages").doc("m1").update({ content: "tampered" })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("messages").doc("m1").delete()
  );

  // Reject invalid mode
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("messages").doc("m3").set(
      validMessage(ALICE_UID, { mode: "hacked_mode" })
    )
  );
});
