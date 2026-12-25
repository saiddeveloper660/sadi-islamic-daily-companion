const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_google_123";
const BOB_UID = "bob_google_456";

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

test("Unauthenticated user: cannot read, list, or create user profiles", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      createdAt: now,
      lastLoginAt: now,
      updatedAt: now,
    })
  );
});

test("Authenticated new user: valid Kotlin create payload (with & without photoUrl) and own get succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice Rahman",
      email: "alice@example.com",
      photoUrl: "https://lh3.googleusercontent.com/a/avatar-alice",
      createdAt: created,
      lastLoginAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // User without profile picture (photoUrl omitted via filterValues { it != null })
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).set({
      uid: BOB_UID,
      displayName: "Bob",
      email: "bob@example.com",
      createdAt: created,
      lastLoginAt: created,
      updatedAt: created,
    })
  );
});

test("Existing user repeat login: partial update preserves createdAt and uid without duplicating account", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice Old",
      email: "alice@example.com",
      createdAt: created,
      lastLoginAt: created,
      updatedAt: created,
    })
  );

  const later = new Date(Date.now() - 1000);
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice Updated",
      email: "alice@example.com",
      photoUrl: "https://lh3.googleusercontent.com/a/new-photo",
      lastLoginAt: later,
      updatedAt: later,
    })
  );

  // Immutable createdAt cannot be mutated
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: later,
      lastLoginAt: later,
      updatedAt: later,
    })
  );

  // Immutable uid cannot be mutated
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      uid: BOB_UID,
      lastLoginAt: later,
      updatedAt: later,
    })
  );
});

test("Security bounds: reject collection listing, cross-user access, ghost fields, future timestamps, and explicit nulls", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const t = new Date(Date.now() - 10000);
    await ctx.firestore().collection("users").doc(BOB_UID).set({
      uid: BOB_UID,
      displayName: "Bob Private",
      email: "bob@example.com",
      createdAt: t,
      lastLoginAt: t,
      updatedAt: t,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Cannot list /users collection (prevents PII scraping)
  await assertFails(aliceDb.collection("users").get());

  // Cannot read, write, update, or delete another user's profile
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).set({
      uid: ALICE_UID,
      displayName: "Hijack",
      email: "alice@example.com",
      createdAt: now,
      lastLoginAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).update({
      displayName: "Hijack",
      lastLoginAt: now,
      updatedAt: now,
    })
  );
  await assertFails(aliceDb.collection("users").doc(BOB_UID).delete());

  // Reject ghost fields (e.g. role / isAdmin / @DocumentId id)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      id: ALICE_UID,
      uid: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      createdAt: now,
      lastLoginAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      role: "admin",
      createdAt: now,
      lastLoginAt: now,
      updatedAt: now,
    })
  );

  // Reject future timestamp (> request.time)
  const future = new Date(Date.now() + 60000);
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      createdAt: future,
      lastLoginAt: future,
      updatedAt: future,
    })
  );

  // Reject explicit null optional field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      photoUrl: null,
      createdAt: now,
      lastLoginAt: now,
      updatedAt: now,
    })
  );

  // Reject oversized displayName (> 120 chars)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "A".repeat(121),
      email: "alice@example.com",
      createdAt: now,
      lastLoginAt: now,
      updatedAt: now,
    })
  );
});

test("Authenticated owner: can delete own profile", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      createdAt: now,
      lastLoginAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).delete());
});
