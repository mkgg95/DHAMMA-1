const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

const PROJECT_ID = process.env.GCP_PROJECT || "gen-lang-client-0178279777";
const DATABASE_ID = "ai-studio-android-dhamma1-6cca90a2-2ea9-487e-92f4-1c4f29dd8740";
const RULES_PATH = "./firestore.rules";

const [EMULATOR_HOST, EMULATOR_PORT_STR] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const EMULATOR_PORT = parseInt(EMULATOR_PORT_STR || "8085", 10);

let testEnv;

before(async () => {
  const rules = fs.readFileSync(RULES_PATH, "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      host: EMULATOR_HOST,
      port: EMULATOR_PORT,
      rules,
    },
  });
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

function ownerDb(uid = "user_alice") {
  return testEnv
    .authenticatedContext(uid, { email: `${uid}@example.com` })
    .firestore(DATABASE_ID);
}

function anonDb() {
  return testEnv.unauthenticatedContext().firestore(DATABASE_ID);
}

test("unauthenticated users cannot read or write any user path", async () => {
  const db = anonDb();
  const past = new Date(Date.now() - 5000);
  await assertFails(db.collection("users").doc("user_alice").get());
  await assertFails(db.collection("users").doc("user_alice").collection("favorites").get());
  await assertFails(
    db.collection("users").doc("user_alice").set({
      uid: "user_alice",
      email: "a@example.com",
      displayName: "Alice",
      photoUrl: "",
      lastSyncAt: 100,
      lastBackupAt: 100,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("owner can create, read, update, and delete user profile while preserving createdAt", async () => {
  const db = ownerDb("user_alice");
  const profileRef = db.collection("users").doc("user_alice");
  const created = new Date(Date.now() - 10000);
  const later = new Date(Date.now() - 1000);
  const future = new Date(Date.now() + 60000);

  await assertSucceeds(
    profileRef.set({
      uid: "user_alice",
      email: "alice@example.com",
      displayName: "Alice",
      photoUrl: "https://example.com/p.jpg",
      lastSyncAt: 1000,
      lastBackupAt: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  const snap = await assertSucceeds(profileRef.get());
  const createdTs = snap.data().createdAt;

  // Valid update preserving createdAt
  await assertSucceeds(
    profileRef.update({
      lastSyncAt: 2000,
      lastBackupAt: 2000,
      createdAt: createdTs,
      updatedAt: later,
    })
  );

  // Mutating createdAt on update must fail
  await assertFails(
    profileRef.update({
      lastSyncAt: 3000,
      createdAt: later,
      updatedAt: later,
    })
  );

  // Future timestamp must fail
  await assertFails(
    profileRef.update({
      lastSyncAt: 4000,
      createdAt: createdTs,
      updatedAt: future,
    })
  );

  // Writing to another user's profile must fail
  await assertFails(
    db.collection("users").doc("user_bob").set({
      uid: "user_bob",
      email: "b@example.com",
      displayName: "Bob",
      photoUrl: "",
      lastSyncAt: 0,
      lastBackupAt: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(profileRef.delete());
});

test("cross-user access is strictly blocked across all subcollections", async () => {
  const aliceDb = ownerDb("user_alice");
  const bobDb = ownerDb("user_bob");
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc("user_alice").collection("favorites").doc("audio_1").set({
      id: "audio_1",
      itemType: "audio",
      itemId: "1",
      title: "မေတ္တာသုတ်",
      subtitle: "သီတဂူဆရာတော်",
      deleted: false,
      clientUpdatedAt: 1234,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertFails(
    bobDb.collection("users").doc("user_alice").collection("favorites").doc("audio_1").get()
  );
  await assertFails(
    bobDb.collection("users").doc("user_alice").collection("favorites").get()
  );
  await assertFails(
    bobDb.collection("users").doc("user_alice").collection("favorites").doc("audio_1").delete()
  );
});

test("favorites, playlists, progress, bookmarks, and settings enforce strict schemas and reject ghost fields", async () => {
  const db = ownerDb("user_alice");
  const userRef = db.collection("users").doc("user_alice");
  const past = new Date(Date.now() - 5000);

  // Favorite (valid + invalid enum)
  await assertSucceeds(
    userRef.collection("favorites").doc("teacher_t1").set({
      id: "teacher_t1",
      itemType: "teacher",
      itemId: "t1",
      title: "မဟာစည်ဆရာတော်",
      subtitle: "၁၀ ပုဒ်",
      deleted: false,
      clientUpdatedAt: 500,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(userRef.collection("favorites").get());
  await assertFails(
    userRef.collection("favorites").doc("bad_fav").set({
      id: "bad_fav",
      itemType: "video",
      itemId: "v1",
      title: "Bad",
      subtitle: "",
      deleted: false,
      clientUpdatedAt: 500,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Playlist (valid + extra ghost field)
  await assertSucceeds(
    userRef.collection("playlists").doc("pl_1").set({
      id: "pl_1",
      name: "Morning Dhamma",
      description: "Daily",
      audioIds: ["a1", "a2"],
      deleted: false,
      clientUpdatedAt: 600,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(userRef.collection("playlists").get());
  await assertFails(
    userRef.collection("playlists").doc("pl_ghost").set({
      id: "pl_ghost",
      name: "Ghost",
      description: "",
      audioIds: [],
      deleted: false,
      isAdmin: true,
      clientUpdatedAt: 600,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Progress (Audio/Video/PDF)
  await assertSucceeds(
    userRef.collection("progress").doc("pdf_1").set({
      audioId: "pdf_1",
      mediaType: "PDF",
      title: "သတိပဋ္ဌာန် စာအုပ်",
      teacherId: "s1",
      teacherName: "မဟာစည်ဆရာတော်",
      categoryId: "cat-satipatthana",
      categoryName: "သတိပဋ္ဌာန်တရား",
      audioUrl: "https://www.dhammadownload.com/eBook/1.pdf",
      coverUrl: "",
      format: "PDF",
      positionSec: 12,
      durationSec: 100,
      lastReadPage: 12,
      totalPages: 100,
      completed: false,
      deleted: false,
      clientUpdatedAt: 700,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(userRef.collection("progress").get());

  // Bookmark (valid + invalid mediaType)
  await assertSucceeds(
    userRef.collection("bookmarks").doc("bm_1").set({
      id: "bm_1",
      mediaId: "vid_1",
      mediaType: "VIDEO",
      positionSec: 320,
      pageNumber: 0,
      note: "အရေးကြီးသည့် အပိုင်း",
      deleted: false,
      clientUpdatedAt: 800,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(userRef.collection("bookmarks").get());
  await assertFails(
    userRef.collection("bookmarks").doc("bm_bad").set({
      id: "bm_bad",
      mediaId: "vid_1",
      mediaType: "IMAGE",
      positionSec: 0,
      pageNumber: 0,
      note: "",
      deleted: false,
      clientUpdatedAt: 800,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Settings (must be docId == 'preferences')
  await assertSucceeds(
    userRef.collection("settings").doc("preferences").set({
      id: "preferences",
      audioQuality: "high",
      defaultSpeed: 1.25,
      wifiOnlyDownload: false,
      autoOfflineSave: true,
      allowMobileDataDownload: true,
      notificationsEnabled: true,
      pdfContinuousMode: true,
      clientUpdatedAt: 900,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    userRef.collection("settings").doc("other").set({
      id: "preferences",
      audioQuality: "high",
      defaultSpeed: 1.0,
      wifiOnlyDownload: false,
      autoOfflineSave: false,
      allowMobileDataDownload: true,
      notificationsEnabled: true,
      pdfContinuousMode: true,
      clientUpdatedAt: 900,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("unknown root paths are strictly denied by default", async () => {
  const db = ownerDb("user_alice");
  await assertFails(db.collection("public_catalog").get());
  await assertFails(db.collection("admins").doc("a1").set({ role: "ADMIN" }));
});
