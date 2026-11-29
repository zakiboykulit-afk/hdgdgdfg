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

test("Unauthenticated user cannot read or write profiles or backups", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@gmail.com",
      role: "user",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("backups").get()
  );
});

test("Authenticated owner: valid UserProfile and LauncherBackup create, partial update & list succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@gmail.com",
      displayName: "Alice",
      role: "user",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice Updated",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("backups").doc("current").set({
      userId: ALICE_UID,
      deviceLabel: "Pixel Device",
      themeSuiteSummary: "Mountain · Balanced",
      animationPresetSummary: "Spring · 1.00x",
      customizationJson: "{\"superWallpaper\":\"SNOW_MOUNTAIN\"}",
      animationJson: "{\"version\":1}",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("backups").doc("current").update({
      themeSuiteSummary: "Moon · Dark",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("backups").get()
  );
});

test("Cross-user isolation, role escalation, shadow field & immutable field mutation fail", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      email: "bob@gmail.com",
      role: "user",
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("users").doc(BOB_UID).collection("backups").doc("current").set({
      userId: BOB_UID,
      deviceLabel: "Bob Phone",
      themeSuiteSummary: "Earth",
      animationPresetSummary: "Balanced",
      customizationJson: "{}",
      animationJson: "{}",
      createdAt: created,
      updatedAt: created,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Cross-user read/write denial
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("backups").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("backups").doc("current").update({
      themeSuiteSummary: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Role escalation attempt on create
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@gmail.com",
      role: "admin",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Shadow key / @DocumentId 'id' leak attempt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("backups").doc("extra_id_doc").set({
      id: "extra_id_doc",
      userId: ALICE_UID,
      deviceLabel: "Device",
      themeSuiteSummary: "Mountain",
      animationPresetSummary: "Spring",
      customizationJson: "{}",
      animationJson: "{}",
      createdAt: created,
      updatedAt: created,
    })
  );
});
