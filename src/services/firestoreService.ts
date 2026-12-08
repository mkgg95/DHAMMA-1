import {
  collection,
  deleteDoc,
  doc,
  getDoc,
  getDocs,
  limit,
  orderBy,
  query,
  setDoc,
  updateDoc,
  where,
  writeBatch,
} from 'firebase/firestore';
import { getDownloadURL, ref, uploadBytesResumable } from 'firebase/storage';
import {
  BOOTSTRAP_ADMIN_EMAIL,
  auth,
  db,
  handleFirestoreError,
  OperationType,
  storage,
} from '../lib/firebase';
import { compressImageFile } from '../lib/mediaAssets';
import {
  CANONICAL_CATEGORIES,
  SCHEMA_LIMITS,
  type AudioFormat,
  type DhammaAudio,
  type DhammaCategory,
  type Teacher,
} from '../types/app';

function cleanStr(val: string, maxLen: number): string {
  return val
    .replace(/[\u0000-\u0008\u000B\u000C\u000E-\u001F\u007F]/g, '')
    .trim()
    .normalize('NFC')
    .slice(0, maxLen);
}

export function makeSafeDocId(prefix: string): string {
  const rand = Math.random().toString(36).slice(2, 10);
  const ts = Date.now().toString(36);
  return `${prefix}-${ts}-${rand}`.replace(/[^a-zA-Z0-9_-]/g, '');
}

export function makeSafeSlug(input: string): string {
  const ascii = input
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, '-')
    .replace(/^-+|-+$/g, '')
    .slice(0, 60);
  return ascii || `cat-${Date.now().toString(36)}`;
}

// ===== Admin Role Verification (No client-side self-creation allowed) =====
export async function checkIsCurrentUserAdmin(): Promise<boolean> {
  const user = auth.currentUser;
  if (!user) return false;
  if (user.email === BOOTSTRAP_ADMIN_EMAIL && user.emailVerified) {
    return true;
  }
  try {
    const snap = await getDoc(doc(db, 'admins', user.uid));
    return snap.exists() && snap.data()?.role === 'admin';
  } catch {
    return false;
  }
}

// ===== Public Catalog Reads (No login required; bounded with limit) =====
export async function fetchTeachers(): Promise<Teacher[]> {
  const path = 'teachers';
  try {
    const q = query(collection(db, path), orderBy('sortOrder', 'asc'), limit(150));
    const snap = await getDocs(q);
    return snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<Teacher, 'id'>) }));
  } catch (error) {
    handleFirestoreError(error, OperationType.LIST, path);
  }
}

export async function fetchCategories(): Promise<DhammaCategory[]> {
  const path = 'categories';
  try {
    const q = query(collection(db, path), orderBy('sortOrder', 'asc'), limit(50));
    const snap = await getDocs(q);
    return snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<DhammaCategory, 'id'>) }));
  } catch (error) {
    handleFirestoreError(error, OperationType.LIST, path);
  }
}

export async function fetchAudios(includeUnpublished = false): Promise<DhammaAudio[]> {
  const path = 'audios';
  try {
    const q = includeUnpublished
      ? query(collection(db, path), orderBy('createdAt', 'desc'), limit(250))
      : query(
          collection(db, path),
          where('published', '==', true),
          limit(250)
        );
    const snap = await getDocs(q);
    const items = snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<DhammaAudio, 'id'>) }));
    return items.sort((a, b) => b.createdAt - a.createdAt);
  } catch (error) {
    handleFirestoreError(error, OperationType.LIST, path);
  }
}

// ===== Admin Writes: Categories =====
export async function initializeCanonicalCategories(): Promise<void> {
  const path = 'categories';
  try {
    const batch = writeBatch(db);
    const now = Date.now();
    for (const cat of CANONICAL_CATEGORIES) {
      batch.set(doc(db, 'categories', cat.id), {
        name: cleanStr(cat.name, SCHEMA_LIMITS.CATEGORY_NAME_MAX),
        slug: cat.slug,
        description: cleanStr(cat.description, SCHEMA_LIMITS.CATEGORY_DESC_MAX),
        sortOrder: cat.sortOrder,
        createdAt: now,
        updatedAt: now,
      });
    }
    await batch.commit();
  } catch (error) {
    handleFirestoreError(error, OperationType.WRITE, path);
  }
}

export async function saveCategory(input: {
  id?: string;
  name: string;
  slug?: string;
  description: string;
  sortOrder: number;
  createdAt?: number;
}): Promise<string> {
  const id = input.id && SCHEMA_LIMITS.ID_PATTERN.test(input.id) ? input.id : makeSafeDocId('cat');
  const now = Date.now();
  const slugCandidate = input.slug?.trim() ? makeSafeSlug(input.slug) : makeSafeSlug(input.name);
  const name = cleanStr(input.name, SCHEMA_LIMITS.CATEGORY_NAME_MAX);
  if (!name) throw new Error('အမျိုးအစား အမည် ထည့်သွင်းပေးပါ။');

  const path = `categories/${id}`;
  try {
    if (input.id && input.createdAt) {
      await updateDoc(doc(db, 'categories', id), {
        name,
        slug: slugCandidate.slice(0, SCHEMA_LIMITS.CATEGORY_SLUG_MAX),
        description: cleanStr(input.description, SCHEMA_LIMITS.CATEGORY_DESC_MAX),
        sortOrder: Math.max(0, Math.min(10000, Math.round(input.sortOrder))),
        updatedAt: now,
      });
    } else {
      await setDoc(doc(db, 'categories', id), {
        name,
        slug: slugCandidate.slice(0, SCHEMA_LIMITS.CATEGORY_SLUG_MAX),
        description: cleanStr(input.description, SCHEMA_LIMITS.CATEGORY_DESC_MAX),
        sortOrder: Math.max(0, Math.min(10000, Math.round(input.sortOrder))),
        createdAt: now,
        updatedAt: now,
      });
    }
    return id;
  } catch (error) {
    handleFirestoreError(error, input.id ? OperationType.UPDATE : OperationType.CREATE, path);
  }
}

export async function removeCategory(id: string): Promise<void> {
  const path = `categories/${id}`;
  try {
    await deleteDoc(doc(db, 'categories', id));
  } catch (error) {
    handleFirestoreError(error, OperationType.DELETE, path);
  }
}

// ===== Admin Writes: Teachers =====
export async function saveTeacher(input: {
  id?: string;
  name: string;
  titleHonorific: string;
  monastery: string;
  lineage: string;
  birthYear: string;
  bio: string;
  photoUrl: string;
  audioCount?: number;
  featured: boolean;
  sortOrder: number;
  createdAt?: number;
}): Promise<string> {
  const uid = auth.currentUser?.uid;
  if (!uid) throw new Error('Admin အကောင့်ဖြင့် ဝင်ရောက်ပေးပါ။');

  const id = input.id && SCHEMA_LIMITS.ID_PATTERN.test(input.id) ? input.id : makeSafeDocId('teacher');
  const now = Date.now();
  const name = cleanStr(input.name, SCHEMA_LIMITS.TEACHER_NAME_MAX);
  if (!name) throw new Error('ဆရာတော်ဘွဲ့အမည် ထည့်သွင်းပေးပါ။');

  const photoUrl = cleanStr(input.photoUrl, SCHEMA_LIMITS.URL_MAX);
  if (photoUrl && !photoUrl.startsWith('https://') && !photoUrl.startsWith('/src/assets/images/')) {
    throw new Error('ဓာတ်ပုံ URL သည် HTTPS ဖြစ်ရပါမည်။');
  }

  const payload = {
    name,
    titleHonorific: cleanStr(input.titleHonorific, SCHEMA_LIMITS.TEACHER_HONORIFIC_MAX),
    monastery: cleanStr(input.monastery, SCHEMA_LIMITS.TEACHER_MONASTERY_MAX),
    lineage: cleanStr(input.lineage, SCHEMA_LIMITS.TEACHER_LINEAGE_MAX),
    birthYear: cleanStr(input.birthYear, SCHEMA_LIMITS.TEACHER_BIRTH_MAX),
    bio: cleanStr(input.bio, SCHEMA_LIMITS.TEACHER_BIO_MAX),
    photoUrl,
    audioCount: Math.max(0, Math.round(input.audioCount ?? 0)),
    featured: Boolean(input.featured),
    sortOrder: Math.max(0, Math.min(100000, Math.round(input.sortOrder))),
    updatedAt: now,
    updatedBy: uid,
  };

  const path = `teachers/${id}`;
  try {
    if (input.id && input.createdAt) {
      await updateDoc(doc(db, 'teachers', id), payload);
    } else {
      await setDoc(doc(db, 'teachers', id), { ...payload, createdAt: now });
    }
    return id;
  } catch (error) {
    handleFirestoreError(error, input.id ? OperationType.UPDATE : OperationType.CREATE, path);
  }
}

export async function removeTeacher(id: string): Promise<void> {
  const path = `teachers/${id}`;
  try {
    await deleteDoc(doc(db, 'teachers', id));
  } catch (error) {
    handleFirestoreError(error, OperationType.DELETE, path);
  }
}

// ===== Admin Writes: Dhamma Audios =====
export async function saveAudio(input: {
  id?: string;
  title: string;
  teacherId: string;
  teacherName: string;
  categoryId: string;
  categoryName: string;
  audioUrl: string;
  coverUrl: string;
  durationSec: number;
  format: AudioFormat;
  description: string;
  playCount?: number;
  featured: boolean;
  published: boolean;
  downloadable: boolean;
  createdAt?: number;
}): Promise<string> {
  const uid = auth.currentUser?.uid;
  if (!uid) throw new Error('Admin အကောင့်ဖြင့် ဝင်ရောက်ပေးပါ။');

  const title = cleanStr(input.title, SCHEMA_LIMITS.AUDIO_TITLE_MAX);
  const audioUrl = cleanStr(input.audioUrl, SCHEMA_LIMITS.URL_MAX);
  if (!title) throw new Error('တရားတော်အမည် ထည့်သွင်းပေးပါ။');
  if (!SCHEMA_LIMITS.HTTPS_PATTERN.test(audioUrl)) {
    throw new Error('Audio URL သည် ခွင့်ပြုထားသော https:// လင့်ခ် ဖြစ်ရပါမည်။');
  }
  if (!SCHEMA_LIMITS.ID_PATTERN.test(input.teacherId)) {
    throw new Error('ဆရာတော် ရွေးချယ်ပေးပါ။');
  }
  if (!SCHEMA_LIMITS.ID_PATTERN.test(input.categoryId)) {
    throw new Error('တရားတော်အမျိုးအစား ရွေးချယ်ပေးပါ။');
  }

  const coverUrl = cleanStr(input.coverUrl, SCHEMA_LIMITS.URL_MAX);
  if (coverUrl && !coverUrl.startsWith('https://') && !coverUrl.startsWith('/src/assets/images/')) {
    throw new Error('Cover ပုံ URL သည် HTTPS ဖြစ်ရပါမည်။');
  }

  const id = input.id && SCHEMA_LIMITS.ID_PATTERN.test(input.id) ? input.id : makeSafeDocId('audio');
  const now = Date.now();
  const payload = {
    title,
    teacherId: input.teacherId,
    teacherName: cleanStr(input.teacherName, SCHEMA_LIMITS.TEACHER_NAME_MAX),
    categoryId: input.categoryId,
    categoryName: cleanStr(input.categoryName, SCHEMA_LIMITS.CATEGORY_NAME_MAX),
    audioUrl,
    coverUrl,
    durationSec: Math.max(0, Math.min(86400, Math.round(input.durationSec || 0))),
    format: input.format,
    description: cleanStr(input.description, SCHEMA_LIMITS.AUDIO_DESC_MAX),
    playCount: Math.max(0, Math.round(input.playCount ?? 0)),
    featured: Boolean(input.featured),
    published: Boolean(input.published),
    downloadable: Boolean(input.downloadable),
    updatedAt: now,
    updatedBy: uid,
  };

  const path = `audios/${id}`;
  try {
    if (input.id && input.createdAt) {
      await updateDoc(doc(db, 'audios', id), payload);
    } else {
      await setDoc(doc(db, 'audios', id), { ...payload, createdAt: now });
    }
    return id;
  } catch (error) {
    handleFirestoreError(error, input.id ? OperationType.UPDATE : OperationType.CREATE, path);
  }
}

export async function removeAudio(id: string): Promise<void> {
  const path = `audios/${id}`;
  try {
    await deleteDoc(doc(db, 'audios', id));
  } catch (error) {
    handleFirestoreError(error, OperationType.DELETE, path);
  }
}

// ===== Firebase Storage Uploads (Admin only, with automatic client-side image compression) =====
export async function uploadCompressedImage(
  file: File,
  folder: 'teachers' | 'covers',
  onProgress?: (pct: number) => void
): Promise<string> {
  const compressed = await compressImageFile(file, {
    maxDimension: folder === 'teachers' ? 800 : 1080,
    quality: 0.84,
  });
  const fileName = `${Date.now()}-${Math.random().toString(36).slice(2, 8)}.jpg`;
  const storageRef = ref(storage, `${folder}/${fileName}`);
  return uploadBlobWithProgress(storageRef, compressed, 'image/jpeg', onProgress);
}

export async function uploadAudioFile(
  file: File,
  onProgress?: (pct: number) => void
): Promise<string> {
  const ext = (file.name.split('.').pop() || 'mp3').toLowerCase().replace(/[^a-z0-9]/g, '');
  const fileName = `${Date.now()}-${Math.random().toString(36).slice(2, 8)}.${ext}`;
  const storageRef = ref(storage, `audios/${fileName}`);
  return uploadBlobWithProgress(storageRef, file, file.type || 'audio/mpeg', onProgress);
}

function uploadBlobWithProgress(
  storageRef: ReturnType<typeof ref>,
  data: Blob,
  contentType: string,
  onProgress?: (pct: number) => void
): Promise<string> {
  return new Promise((resolve, reject) => {
    const task = uploadBytesResumable(storageRef, data, { contentType });
    task.on(
      'state_changed',
      (snap) => {
        if (snap.totalBytes > 0 && onProgress) {
          onProgress(Math.round((snap.bytesTransferred / snap.totalBytes) * 100));
        }
      },
      (err) => {
        reject(
          new Error(
            `Firebase Storage Upload မအောင်မြင်ပါ (${err.code || err.message})။ Storage Rules ကို စစ်ဆေးပါ သို့မဟုတ် ခွင့်ပြုထားသော HTTPS URL ကို တိုက်ရိုက်ထည့်သွင်းနိုင်ပါသည်။`
          )
        );
      },
      async () => {
        const url = await getDownloadURL(task.snapshot.ref);
        resolve(url);
      }
    );
  });
}
