// Bundled generated monastic editorial photography (zero fragile external hosts)
export const APP_IMAGES = {
  appIcon: '/buddha-app-icon.jpg',
  featuredBanner: '/src/assets/images/featured_dhamma_banner_1796642086831.jpg',
  lotusEmblem: '/src/assets/images/dhamma_lotus_emblem_1796640440618.jpg',
  vipassanaCover: '/src/assets/images/cover_vipassana_hall_1796642087587.jpg',
  abhidhammaCover: '/src/assets/images/cover_abhidhamma_palm_1796642088088.jpg',
} as const;

export const COVER_PRESETS: Array<{ label: string; url: string }> = [
  { label: 'မြတ်စွာဘုရား ရုပ်ပွားတော် (Buddha)', url: APP_IMAGES.appIcon },
  { label: 'ရွှေကြာပန်း (Lotus)', url: APP_IMAGES.lotusEmblem },
  { label: 'သပိတ်နှင့် ဖယောင်းတိုင် (Vipassana)', url: APP_IMAGES.vipassanaCover },
  { label: 'ပေစာကျမ်း (Abhidhamma)', url: APP_IMAGES.abhidhammaCover },
  { label: 'ကျောင်းတော်မြင်ကွင်း (Monastery)', url: APP_IMAGES.featuredBanner },
];

export function resolveCoverForCategory(categorySlugOrId: string, customCover?: string): string {
  if (customCover && isAllowedImageUrl(customCover)) {
    return customCover;
  }
  const key = categorySlugOrId.toLowerCase();
  if (key.includes('abhidhamma') || key.includes('paritta')) {
    return APP_IMAGES.abhidhammaCover;
  }
  if (key.includes('vipassana') || key.includes('meditation') || key.includes('satipatthana')) {
    return APP_IMAGES.vipassanaCover;
  }
  return APP_IMAGES.lotusEmblem;
}

export function isAllowedImageUrl(url: string): boolean {
  if (!url) return false;
  if (url === '/buddha-app-icon.jpg') return true;
  if (url.startsWith('/src/assets/images/')) return true;
  if (url.startsWith('/api/media/image?')) return true;
  try {
    const parsed = new URL(url);
    return parsed.protocol === 'https:';
  } catch {
    return false;
  }
}

export function isAllowedHttpsUrl(url: string): boolean {
  if (!url) return false;
  try {
    const parsed = new URL(url);
    return parsed.protocol === 'https:';
  } catch {
    return false;
  }
}

/**
 * Compresses an uploaded image file client-side before uploading to Firebase Storage,
 * preserving sharp quality while keeping portraits and cover art fast to load.
 */
export async function compressImageFile(
  file: File,
  options?: { maxDimension?: number; quality?: number }
): Promise<Blob> {
  const maxDim = options?.maxDimension ?? 960;
  const quality = options?.quality ?? 0.84;

  const bitmap = await createImageBitmap(file);
  const scale = Math.min(1, maxDim / Math.max(bitmap.width, bitmap.height));
  const width = Math.max(1, Math.round(bitmap.width * scale));
  const height = Math.max(1, Math.round(bitmap.height * scale));

  const canvas = document.createElement('canvas');
  canvas.width = width;
  canvas.height = height;
  const ctx = canvas.getContext('2d');
  if (!ctx) {
    bitmap.close();
    return file;
  }

  ctx.imageSmoothingEnabled = true;
  ctx.imageSmoothingQuality = 'high';
  ctx.drawImage(bitmap, 0, 0, width, height);
  bitmap.close();

  const blob = await new Promise<Blob | null>((resolve) => {
    canvas.toBlob((res) => resolve(res), 'image/jpeg', quality);
  });
  return blob ?? file;
}

/**
 * Extracts real audio duration from a locally selected File using HTML5 Audio metadata.
 */
export async function measureLocalAudioDuration(file: File): Promise<number> {
  const objectUrl = URL.createObjectURL(file);
  try {
    return await new Promise<number>((resolve) => {
      const audio = new Audio();
      audio.preload = 'metadata';
      audio.onloadedmetadata = () => {
        resolve(Number.isFinite(audio.duration) ? Math.round(audio.duration) : 0);
      };
      audio.onerror = () => resolve(0);
      audio.src = objectUrl;
    });
  } finally {
    URL.revokeObjectURL(objectUrl);
  }
}

export function getInitials(name: string): string {
  const clean = name.trim();
  if (!clean) return 'ဓ';
  const chars = Array.from(clean);
  return chars.slice(0, 2).join('');
}
