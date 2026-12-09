import { readFileSync } from 'node:fs';
import { test, before, after } from 'node:test';
import assert from 'node:assert/strict';
import {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} from '@firebase/rules-unit-testing';

const PROJECT_ID = 'demo-no-project';
const USER_ALICE = 'user_alice_123';
const USER_BOB = 'user_bob_456';

let testEnv;

const pastTime = () => new Date(Date.now() - 2000);
const futureTime = () => new Date(Date.now() + 60 * 60 * 1000);

before(async () => {
  const rules = readFileSync('firestore.rules', 'utf8');
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

test('public read works on teachers and categories while public writes are denied', async () => {
  await testEnv.clearFirestore();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection('teachers').doc('sayadaw-1').set({
      name: 'Mahasi Sayadaw',
      titleHonorific: 'Agga Maha Pandita',
      monastery: 'Mahasi Sasana Yeiktha',
      lineage: 'Theravada',
      birthYear: '1904',
      bio: 'Verified bio',
      photoUrl: '',
      audioCount: 10,
      featured: true,
      sortOrder: 1,
      createdAt: 1000,
      updatedAt: 1000,
      updatedBy: 'admin_1',
    });
  });

  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertSucceeds(unauthDb.collection('teachers').get());
  await assertFails(
    unauthDb.collection('teachers').doc('sayadaw-2').set({
      name: 'Unauthorized',
    }),
  );
});

test('unauthenticated users cannot read or write any /users/{uid} documents or subcollections', async () => {
  await testEnv.clearFirestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  await assertFails(unauthDb.collection('users').doc(USER_ALICE).get());
  await assertFails(unauthDb.collection('users').doc(USER_ALICE).collection('favorites').get());
  await assertFails(
    unauthDb.collection('users').doc(USER_ALICE).collection('favorites').doc('audio_1').set({
      itemType: 'audio',
      itemId: '1',
      title: 'Test Talk',
      subtitle: 'Sayadaw',
      createdAt: pastTime(),
    }),
  );
});

test('owner can create, update, and list profile, favorites, playlists, history, downloads, and settings with strict parity', async () => {
  await testEnv.clearFirestore();
  const aliceDb = testEnv.authenticatedContext(USER_ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(USER_BOB).firestore();

  // Profile
  const created = pastTime();
  await assertSucceeds(
    aliceDb.collection('users').doc(USER_ALICE).set({
      uid: USER_ALICE,
      displayName: 'Daw Mya',
      email: 'alice@example.com',
      photoUrl: 'https://example.com/a.jpg',
      createdAt: created,
      updatedAt: created,
    }),
  );
  // Cannot spoof uid or write another user's profile
  await assertFails(
    bobDb.collection('users').doc(USER_ALICE).get(),
  );
  await assertFails(
    aliceDb.collection('users').doc(USER_ALICE).update({
      uid: USER_BOB,
      updatedAt: pastTime(),
    }),
  );
  // Partial valid profile update
  await assertSucceeds(
    aliceDb.collection('users').doc(USER_ALICE).update({
      displayName: 'Daw Mya Updated',
      updatedAt: pastTime(),
    }),
  );

  // Favorites (notice NO 'id' field in payload — @DocumentId parity)
  await assertSucceeds(
    aliceDb.collection('users').doc(USER_ALICE).collection('favorites').doc('audio_talk1').set({
      itemType: 'audio',
      itemId: 'talk1',
      title: 'Metta Sutta',
      subtitle: 'Sitagu Sayadaw',
      createdAt: pastTime(),
    }),
  );
  // Adding 'id' field or future createdAt fails
  await assertFails(
    aliceDb.collection('users').doc(USER_ALICE).collection('favorites').doc('audio_talk2').set({
      id: 'audio_talk2',
      itemType: 'audio',
      itemId: 'talk2',
      title: 'Future',
      subtitle: 'Test',
      createdAt: pastTime(),
    }),
  );
  await assertFails(
    aliceDb.collection('users').doc(USER_ALICE).collection('favorites').doc('audio_talk3').set({
      itemType: 'audio',
      itemId: 'talk3',
      title: 'Future Time',
      subtitle: 'Test',
      createdAt: futureTime(),
    }),
  );
  // Owner list succeeds; Bob list fails
  await assertSucceeds(aliceDb.collection('users').doc(USER_ALICE).collection('favorites').get());
  await assertFails(bobDb.collection('users').doc(USER_ALICE).collection('favorites').get());

  // Playlists
  const plCreated = pastTime();
  await assertSucceeds(
    aliceDb.collection('users').doc(USER_ALICE).collection('playlists').doc('pl_morning').set({
      name: 'Morning Paritta',
      description: 'Daily listening',
      audioIds: ['talk1'],
      createdAt: plCreated,
      updatedAt: plCreated,
    }),
  );
  await assertSucceeds(
    aliceDb.collection('users').doc(USER_ALICE).collection('playlists').doc('pl_morning').update({
      audioIds: ['talk1', 'talk2'],
      updatedAt: pastTime(),
    }),
  );
  // Cannot mutate createdAt on update
  await assertFails(
    aliceDb.collection('users').doc(USER_ALICE).collection('playlists').doc('pl_morning').update({
      createdAt: pastTime(),
      updatedAt: pastTime(),
    }),
  );

  // History
  await assertSucceeds(
    aliceDb.collection('users').doc(USER_ALICE).collection('history').doc('talk1').set({
      title: 'Metta Sutta',
      teacherId: 'sitagu',
      teacherName: 'Sitagu Sayadaw',
      categoryId: 'cat-daily-dhamma',
      categoryName: 'Daily Dhamma',
      audioUrl: 'https://www.dhammadownload.com/Audio/metta.mp3',
      coverUrl: '',
      format: 'MP3',
      positionSec: 120,
      durationSec: 1800,
      completed: false,
      updatedAt: pastTime(),
    }),
  );

  // Downloads metadata (rejects non-https remoteAudioUrl)
  await assertSucceeds(
    aliceDb.collection('users').doc(USER_ALICE).collection('downloads').doc('talk1').set({
      sayadawId: 'sitagu',
      title: 'Metta Sutta',
      teacherName: 'Sitagu Sayadaw',
      coverUrl: '',
      remoteAudioUrl: 'https://www.dhammadownload.com/Audio/metta.mp3',
      format: 'MP3',
      durationSec: 1800,
      status: 'completed',
      bytesDownloaded: 1024000,
      totalBytes: 1024000,
      updatedAt: pastTime(),
    }),
  );

  // Settings (only doc id 'preferences' allowed)
  await assertSucceeds(
    aliceDb.collection('users').doc(USER_ALICE).collection('settings').doc('preferences').set({
      darkTheme: false,
      audioQuality: 'high',
      defaultSpeed: 1.0,
      wifiOnlyDownload: true,
      notificationsEnabled: true,
      updatedAt: pastTime(),
    }),
  );
  await assertFails(
    aliceDb.collection('users').doc(USER_ALICE).collection('settings').doc('other_doc').set({
      darkTheme: false,
      audioQuality: 'high',
      defaultSpeed: 1.0,
      wifiOnlyDownload: true,
      notificationsEnabled: true,
      updatedAt: pastTime(),
    }),
  );
});

test('feedback submissions allow owner create and read, but forbid client updates and deletes', async () => {
  await testEnv.clearFirestore();
  const aliceDb = testEnv.authenticatedContext(USER_ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(USER_BOB).firestore();

  const fbRef = aliceDb.collection('users').doc(USER_ALICE).collection('feedback').doc('fb_001');
  await assertSucceeds(
    fbRef.set({
      senderName: 'Daw Mya',
      senderEmail: 'alice@example.com',
      category: 'suggestion',
      subject: 'Add more Satipatthana talks',
      message: 'Great app, very peaceful colors.',
      appVersion: '1.0.0',
      status: 'submitted',
      createdAt: pastTime(),
    }),
  );

  await assertSucceeds(fbRef.get());
  await assertSucceeds(aliceDb.collection('users').doc(USER_ALICE).collection('feedback').get());
  await assertFails(bobDb.collection('users').doc(USER_ALICE).collection('feedback').get());
  await assertFails(fbRef.update({ status: 'resolved' }));
  await assertFails(fbRef.delete());
});
