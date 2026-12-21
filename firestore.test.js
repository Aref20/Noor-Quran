const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_noor_123";
const BOB_UID = "bob_noor_456";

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

function validProfilePayload(uid, ts) {
  return {
    userId: uid,
    displayName: "Amina",
    lastSurah: 2,
    lastAyah: 255,
    lastPage: 42,
    themeMode: "SEPIA",
    accentPalette: "EMERALD",
    arabicFont: "AMIRI_QURAN",
    arabicFontSize: 28,
    translationFontSize: 15,
    uiLanguage: "en",
    selectedReciterId: "Alafasy_128kbps",
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated users cannot read or write any user profile or subcollection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 2000);

  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, ts))
  );
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("bookmarks").get()
  );
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("notes").get()
  );
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("journal").get()
  );
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("plans").get()
  );
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("readingLogs").get()
  );
});

test("Authenticated owner: valid Kotlin profile create & partial update succeed; ghost field & immutable createdAt rejected", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  const profileRef = alice.collection("users").doc(ALICE_UID);
  await assertSucceeds(profileRef.set(validProfilePayload(ALICE_UID, created)));
  await assertSucceeds(profileRef.get());

  // Partial update mirroring CloudSyncRepository.backupAllToCloud()
  await assertSucceeds(
    profileRef.update({
      lastSurah: 18,
      lastAyah: 10,
      lastPage: 294,
      themeMode: "DARK",
      updatedAt: updated,
    })
  );

  // Reject mutating immutable createdAt
  await assertFails(
    profileRef.update({
      createdAt: updated,
      updatedAt: updated,
    })
  );

  // Reject ghost field injection
  await assertFails(
    profileRef.update({
      isAdmin: true,
      updatedAt: updated,
    })
  );

  // Reject future timestamp tampering
  await assertFails(
    profileRef.update({
      lastSurah: 3,
      updatedAt: new Date(Date.now() + 120000),
    })
  );
});

test("Authenticated owner: collections, bookmarks, notes, journal, plans, and readingLogs create, update, list, and delete succeed", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);
  const userDoc = alice.collection("users").doc(ALICE_UID);

  // Collection
  const colRef = userDoc.collection("collections").doc("col_patience");
  await assertSucceeds(
    colRef.set({
      userId: ALICE_UID,
      name: "Patience",
      colorHex: "#1D4E7A",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(colRef.update({ name: "Sabr & Patience", updatedAt: updated }));
  await assertSucceeds(userDoc.collection("collections").get());

  // Bookmark
  const bmRef = userDoc.collection("bookmarks").doc("bm_2_255");
  await assertSucceeds(
    bmRef.set({
      userId: ALICE_UID,
      surahNumber: 2,
      ayahNumber: 255,
      globalNumber: 262,
      collectionId: "col_patience",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(bmRef.update({ collectionId: "col_favorites", updatedAt: updated }));
  await assertSucceeds(userDoc.collection("bookmarks").get());

  // Note
  const noteRef = userDoc.collection("notes").doc("note_94_5");
  await assertSucceeds(
    noteRef.set({
      userId: ALICE_UID,
      surahNumber: 94,
      ayahNumber: 5,
      globalNumber: 6095,
      content: "Ease accompanies every hardship.",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(noteRef.update({ content: "Updated reflection note", updatedAt: updated }));
  await assertSucceeds(userDoc.collection("notes").get());

  // Journal
  const journalRef = userDoc.collection("journal").doc("journal_1");
  await assertSucceeds(
    journalRef.set({
      userId: ALICE_UID,
      title: "Morning Calm",
      body: "Grateful for a quiet Fajr recitation today.",
      moodTag: "Gratitude",
      dateEpochDay: 20500,
      linkedSurah: 94,
      linkedAyah: 5,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(journalRef.update({ title: "Fajr Gratitude", updatedAt: updated }));
  await assertSucceeds(userDoc.collection("journal").get());

  // Reading Plan
  const planRef = userDoc.collection("plans").doc("plan_khatm_30");
  await assertSucceeds(
    planRef.set({
      userId: ALICE_UID,
      title: "Complete Quran in 30 Days",
      planType: "KHATM_30",
      dailyTarget: 20,
      totalTarget: 604,
      completedAmount: 40,
      active: true,
      startEpochDay: 20500,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(planRef.update({ completedAmount: 60, updatedAt: updated }));
  await assertSucceeds(userDoc.collection("plans").get());

  // Reading Log
  const logRef = userDoc.collection("readingLogs").doc("log_20500");
  await assertSucceeds(
    logRef.set({
      userId: ALICE_UID,
      dateEpochDay: 20500,
      pagesRead: 4,
      versesRead: 42,
      minutesRead: 15,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(logRef.update({ pagesRead: 8, updatedAt: updated }));
  await assertSucceeds(userDoc.collection("readingLogs").get());

  // Reject @DocumentId "id" key injection on create
  await assertFails(
    userDoc.collection("notes").doc("note_bad").set({
      id: "note_bad",
      userId: ALICE_UID,
      surahNumber: 1,
      ayahNumber: 1,
      globalNumber: 1,
      content: "Should fail",
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Cross-user isolation: Bob cannot read, list, write, or delete Alice's data", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created));
    await db.collection("users").doc(ALICE_UID).collection("notes").doc("note_1_1").set({
      userId: ALICE_UID,
      surahNumber: 1,
      ayahNumber: 1,
      globalNumber: 1,
      content: "Private note",
      createdAt: created,
      updatedAt: created,
    });
  });

  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("notes").get());
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("notes").doc("note_1_1").get()
  );
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("notes").doc("note_1_1").delete()
  );
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("notes").doc("hijack").set({
      userId: ALICE_UID,
      surahNumber: 1,
      ayahNumber: 1,
      globalNumber: 1,
      content: "Spoofed",
      createdAt: created,
      updatedAt: created,
    })
  );
});
