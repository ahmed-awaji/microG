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
const BOB_UID = "bob_456";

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

test("Unauthenticated user cannot read or write quickLinks or scanHistory", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("quickLinks").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("quickLinks").doc("link_1").set({
      userId: ALICE_UID,
      title: "Aw.Gxx Quick Launch",
      targetUrl: "https://awgxx.app/quick",
      linkType: "WEB_INSTANT",
      targetTab: "CHECK",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("scanHistory").get());
});

test("Owner can create, list, update, and delete valid quickLinks", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const col = aliceDb.collection("users").doc(ALICE_UID).collection("quickLinks");

  await assertSucceeds(
    col.doc("link_1").set({
      userId: ALICE_UID,
      title: "Aw.Gxx Instant",
      targetUrl: "https://ais-pre-dmy5ucr5wjroov545nu4q5-995056222956.europe-west2.run.app",
      linkType: "WEB_INSTANT",
      targetTab: "CHECK",
      description: "Launch instantly in browser",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Without optional description
  await assertSucceeds(
    col.doc("link_2").set({
      userId: ALICE_UID,
      title: "Huawei Quick App",
      targetUrl: "hap://app/com.aistudio.masguide.hwemui/quick?tab=check",
      linkType: "HUAWEI_QUICK",
      targetTab: "CHECK",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Deep link scheme
  await assertSucceeds(
    col.doc("link_3").set({
      userId: ALICE_UID,
      title: "Steps Direct Link",
      targetUrl: "awgxx://quick?tab=steps",
      linkType: "APP_LINK",
      targetTab: "STEPS",
      createdAt: created,
      updatedAt: created,
    })
  );

  // List matches repository query
  await assertSucceeds(col.get());

  // Partial update preserving createdAt and userId
  await assertSucceeds(
    col.doc("link_1").update({
      title: "Aw.Gxx Web Launch",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Delete
  await assertSucceeds(col.doc("link_3").delete());
});

test("quickLinks reject invalid schemes, extra fields, future timestamps, and immutable mutations", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const col = aliceDb.collection("users").doc(ALICE_UID).collection("quickLinks");

  // Reject javascript: URL
  await assertFails(
    col.doc("bad_scheme").set({
      userId: ALICE_UID,
      title: "Bad",
      targetUrl: "javascript:alert(1)",
      linkType: "WEB_INSTANT",
      targetTab: "CHECK",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject @DocumentId `id` field inside payload
  await assertFails(
    col.doc("bad_id_field").set({
      id: "bad_id_field",
      userId: ALICE_UID,
      title: "Extra ID",
      targetUrl: "https://awgxx.app/quick",
      linkType: "WEB_INSTANT",
      targetTab: "CHECK",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject ghost field
  await assertFails(
    col.doc("ghost").set({
      userId: ALICE_UID,
      title: "Ghost",
      targetUrl: "https://awgxx.app/quick",
      linkType: "WEB_INSTANT",
      targetTab: "CHECK",
      isAdmin: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    col.doc("future_ts").set({
      userId: ALICE_UID,
      title: "Future",
      targetUrl: "https://awgxx.app/quick",
      linkType: "WEB_INSTANT",
      targetTab: "CHECK",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Seed valid doc then try mutating createdAt
  await assertSucceeds(
    col.doc("ok_doc").set({
      userId: ALICE_UID,
      title: "Valid",
      targetUrl: "https://awgxx.app/quick",
      linkType: "DIRECT_APK",
      targetTab: "CHECK",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(
    col.doc("ok_doc").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Cross-user isolation blocks Bob from reading or modifying Alice's quickLinks or scanHistory", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const now = new Date(Date.now() - 10000);
    await ctx.firestore().collection("users").doc(ALICE_UID).collection("quickLinks").doc("alice_link").set({
      userId: ALICE_UID,
      title: "Alice QR",
      targetUrl: "https://awgxx.app/quick",
      linkType: "WEB_INSTANT",
      targetTab: "CHECK",
      createdAt: now,
      updatedAt: now,
    });
    await ctx.firestore().collection("users").doc(ALICE_UID).collection("scanHistory").doc("alice_scan").set({
      userId: ALICE_UID,
      deviceModel: "HUAWEI Pura 90 Max",
      emuiVersion: "EMUI 15",
      completedPoints: 4,
      hwVariants: 2,
      createdAt: now,
      updatedAt: now,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("quickLinks").doc("alice_link").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("quickLinks").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("quickLinks").doc("alice_link").delete());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("scanHistory").get());
});

test("Owner can create and read valid scanHistory snapshots; invalid bounds fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);
  const col = aliceDb.collection("users").doc(ALICE_UID).collection("scanHistory");

  await assertSucceeds(
    col.doc("scan_1").set({
      userId: ALICE_UID,
      deviceModel: "HUAWEI Pura 90 Max",
      emuiVersion: "EMUI 15.0",
      completedPoints: 4,
      hwVariants: 2,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(col.get());

  // Invalid completedPoints (> 4)
  await assertFails(
    col.doc("scan_bad").set({
      userId: ALICE_UID,
      deviceModel: "HUAWEI Pura 90 Max",
      emuiVersion: "EMUI 15.0",
      completedPoints: 5,
      hwVariants: 2,
      createdAt: now,
      updatedAt: now,
    })
  );
});
