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

function validProfilePayload(uid, createdAt = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    displayName: "Alex Rivera",
    email: "alex@example.com",
    photoUrl: "https://example.com/pfp.png",
    createdAt,
    updatedAt: createdAt,
  };
}

function validPresetPayload(uid, createdAt = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    name: "Obsidian Bloom #1",
    category: "Custom",
    description: "28dp radius · 68% squircle",
    cornerRadiusDp: 28,
    squircleSmoothing: 0.68,
    surfaceStyle: "FROSTED_GLASS",
    glassOpacity: 0.78,
    accentBorder: true,
    blurEnabled: true,
    blurStrength: 0.34,
    backdrop: "AURORA",
    preferredPalette: "NOCTURNE_COBALT",
    createdAt,
    updatedAt: createdAt,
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user: cannot read or write profiles or presets", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("presets").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("presets").doc("user_abc").set(validPresetPayload(ALICE_UID))
  );
});

test("Authenticated owner: profile create & partial update succeed; cross-user PII denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 8000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alex R.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user PII read & spoof write must fail
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hijack" }));

  // Immutable createdAt change and ghost field must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Authenticated owner: preset CRUD, bounds & parent-doc check succeed; cross-user & ghost id rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 8000);

  // Creating a preset before parent /users/{uid} exists fails exists() gate
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("presets").doc("user_p1").set(validPresetPayload(ALICE_UID, created))
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );

  // Valid create + list + update + delete
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("presets").doc("user_p1").set(validPresetPayload(ALICE_UID, created))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("presets").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("presets").doc("user_p1").update({
      name: "Obsidian Bloom #2",
      blurStrength: 0.55,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject extra @DocumentId 'id' field, out-of-range blur, future timestamp, and Bob's access
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("presets").doc("user_p2").set({
      ...validPresetPayload(ALICE_UID, created),
      id: "user_p2",
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("presets").doc("user_p3").set({
      ...validPresetPayload(ALICE_UID, created),
      cornerRadiusDp: 99,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("presets").doc("user_p4").set(
      validPresetPayload(ALICE_UID, new Date(Date.now() + 60000))
    )
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("presets").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("presets").doc("user_p1").delete());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("presets").doc("user_p1").delete()
  );
});
