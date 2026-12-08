import { type FormEvent, useState } from 'react';
import {
  ArrowDown,
  ArrowLeft,
  ArrowUp,
  CheckCircle2,
  Eye,
  EyeOff,
  Loader2,
  LogOut,
  Pencil,
  Plus,
  Trash2,
  Upload,
} from 'lucide-react';
import { COVER_PRESETS, measureLocalAudioDuration } from '../lib/mediaAssets';
import {
  initializeCanonicalCategories,
  removeAudio,
  removeCategory,
  removeTeacher,
  saveAudio,
  saveCategory,
  saveTeacher,
  uploadAudioFile,
  uploadCompressedImage,
} from '../services/firestoreService';
import type {
  AudioFormat,
  DhammaAudio,
  DhammaCategory,
  Teacher,
} from '../types/app';
import { formatTime } from '../utils/format';
import { AdminSyncPanel } from './AdminSyncPanel';
import { TeacherAvatar } from './TeacherAvatar';

interface AdminDashboardProps {
  teachers: Teacher[];
  categories: DhammaCategory[];
  audios: DhammaAudio[];
  adminEmail?: string | null;
  onRefreshCatalog: () => Promise<void>;
  onRefreshLibrary?: () => void;
  onSignOut?: () => Promise<void>;
  onBack: () => void;
}

type AdminSection = 'sync' | 'audios' | 'teachers' | 'categories';

export function AdminDashboard({
  teachers,
  categories,
  audios,
  adminEmail,
  onRefreshCatalog,
  onRefreshLibrary,
  onSignOut,
  onBack,
}: AdminDashboardProps) {
  const [section, setSection] = useState<AdminSection>('sync');
  const [busy, setBusy] = useState(false);
  const [statusMsg, setStatusMsg] = useState<string | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [uploadPct, setUploadPct] = useState<number | null>(null);

  // Teacher form state
  const [editingTeacher, setEditingTeacher] = useState<Teacher | null>(null);
  const [tName, setTName] = useState('');
  const [tHonorific, setTHonorific] = useState('');
  const [tMonastery, setTMonastery] = useState('');
  const [tLineage, setTLineage] = useState('');
  const [tBirth, setTBirth] = useState('');
  const [tBio, setTBio] = useState('');
  const [tPhotoUrl, setTPhotoUrl] = useState('');
  const [tFeatured, setTFeatured] = useState(true);

  // Audio form state
  const [editingAudio, setEditingAudio] = useState<DhammaAudio | null>(null);
  const [aTitle, setATitle] = useState('');
  const [aTeacherId, setATeacherId] = useState('');
  const [aCategoryId, setACategoryId] = useState('');
  const [aAudioUrl, setAAudioUrl] = useState('');
  const [aCoverUrl, setACoverUrl] = useState<string>(COVER_PRESETS[0].url);
  const [aDurationSec, setADurationSec] = useState('0');
  const [aFormat, setAFormat] = useState<AudioFormat>('MP3');
  const [aDesc, setADesc] = useState('');
  const [aFeatured, setAFeatured] = useState(false);
  const [aPublished, setAPublished] = useState(true);
  const [aDownloadable, setADownloadable] = useState(true);

  // Category form state
  const [editingCategory, setEditingCategory] = useState<DhammaCategory | null>(null);
  const [cName, setCName] = useState('');
  const [cSlug, setCSlug] = useState('');
  const [cDesc, setCDesc] = useState('');

  const flashSuccess = (msg: string) => {
    setErrorMsg(null);
    setStatusMsg(msg);
    window.setTimeout(() => setStatusMsg(null), 3200);
  };

  const resetTeacherForm = () => {
    setEditingTeacher(null);
    setTName('');
    setTHonorific('');
    setTMonastery('');
    setTLineage('');
    setTBirth('');
    setTBio('');
    setTPhotoUrl('');
    setTFeatured(true);
  };

  const resetAudioForm = () => {
    setEditingAudio(null);
    setATitle('');
    setATeacherId(teachers[0]?.id || '');
    setACategoryId(categories[0]?.id || '');
    setAAudioUrl('');
    setACoverUrl(COVER_PRESETS[0].url);
    setADurationSec('0');
    setAFormat('MP3');
    setADesc('');
    setAFeatured(false);
    setAPublished(true);
    setADownloadable(true);
  };

  const resetCategoryForm = () => {
    setEditingCategory(null);
    setCName('');
    setCSlug('');
    setCDesc('');
  };

  const handleTeacherPhotoUpload = async (file: File) => {
    setErrorMsg(null);
    setUploadPct(0);
    try {
      const url = await uploadCompressedImage(file, 'teachers', setUploadPct);
      setTPhotoUrl(url);
      flashSuccess('ဆရာတော်ဓာတ်ပုံကို Compress လုပ်ပြီး Upload တင်ပြီးပါပြီ။');
    } catch (err: unknown) {
      setErrorMsg(err instanceof Error ? err.message : 'ဓာတ်ပုံ Upload မအောင်မြင်ပါ။');
    } finally {
      setUploadPct(null);
    }
  };

  const handleAudioCoverUpload = async (file: File) => {
    setErrorMsg(null);
    setUploadPct(0);
    try {
      const url = await uploadCompressedImage(file, 'covers', setUploadPct);
      setACoverUrl(url);
      flashSuccess('Cover ပုံ Upload တင်ပြီးပါပြီ။');
    } catch (err: unknown) {
      setErrorMsg(err instanceof Error ? err.message : 'Cover Upload မအောင်မြင်ပါ။');
    } finally {
      setUploadPct(null);
    }
  };

  const handleAudioFileUpload = async (file: File) => {
    setErrorMsg(null);
    setUploadPct(0);
    try {
      const measured = await measureLocalAudioDuration(file);
      if (measured > 0) setADurationSec(String(measured));
      const ext = (file.name.split('.').pop() || 'MP3').toUpperCase();
      if (ext === 'MP3' || ext === 'M4A' || ext === 'WAV' || ext === 'OGG') {
        setAFormat(ext);
      }
      const url = await uploadAudioFile(file, setUploadPct);
      setAAudioUrl(url);
      flashSuccess('Audio ဖိုင် Upload တင်ပြီးပါပြီ။');
    } catch (err: unknown) {
      setErrorMsg(err instanceof Error ? err.message : 'Audio Upload မအောင်မြင်ပါ။');
    } finally {
      setUploadPct(null);
    }
  };

  const handleSaveTeacher = async (e: FormEvent) => {
    e.preventDefault();
    setBusy(true);
    setErrorMsg(null);
    try {
      await saveTeacher({
        id: editingTeacher?.id,
        name: tName,
        titleHonorific: tHonorific,
        monastery: tMonastery,
        lineage: tLineage,
        birthYear: tBirth,
        bio: tBio,
        photoUrl: tPhotoUrl,
        audioCount: editingTeacher?.audioCount ?? 0,
        featured: tFeatured,
        sortOrder: editingTeacher?.sortOrder ?? teachers.length + 1,
        createdAt: editingTeacher?.createdAt,
      });
      await onRefreshCatalog();
      resetTeacherForm();
      flashSuccess(editingTeacher ? 'ဆရာတော် Profile ပြင်ဆင်ပြီးပါပြီ။' : 'ဆရာတော်အသစ် ထည့်သွင်းပြီးပါပြီ။');
    } catch (err: unknown) {
      setErrorMsg(err instanceof Error ? err.message : 'သိမ်းဆည်းမှု မအောင်မြင်ပါ။');
    } finally {
      setBusy(false);
    }
  };

  const handleSaveAudio = async (e: FormEvent) => {
    e.preventDefault();
    setBusy(true);
    setErrorMsg(null);
    try {
      const normalizedUrl = aAudioUrl.trim().toLowerCase();
      const duplicate = audios.find(
        (a) => a.audioUrl.trim().toLowerCase() === normalizedUrl && a.id !== editingAudio?.id
      );
      if (duplicate) {
        throw new Error(`ဤ Audio URL သည် "${duplicate.title}" အဖြစ် ထည့်သွင်းပြီးသားဖြစ်ပါသည်။`);
      }

      const teacher = teachers.find((t) => t.id === (aTeacherId || teachers[0]?.id));
      const category = categories.find((c) => c.id === (aCategoryId || categories[0]?.id));
      if (!teacher) throw new Error('အရင်ဆုံး ဆရာတော် Profile တစ်ပါး ထည့်သွင်းပေးပါ။');
      if (!category) throw new Error('အရင်ဆုံး တရားတော်အမျိုးအစား ထည့်သွင်းပေးပါ။');

      await saveAudio({
        id: editingAudio?.id,
        title: aTitle,
        teacherId: teacher.id,
        teacherName: teacher.name,
        categoryId: category.id,
        categoryName: category.name,
        audioUrl: aAudioUrl.trim(),
        coverUrl: aCoverUrl.trim(),
        durationSec: Math.max(0, Number.parseInt(aDurationSec || '0', 10) || 0),
        format: aFormat,
        description: aDesc,
        playCount: editingAudio?.playCount ?? 0,
        featured: aFeatured,
        published: aPublished,
        downloadable: aDownloadable,
        createdAt: editingAudio?.createdAt,
      });
      await onRefreshCatalog();
      resetAudioForm();
      flashSuccess(editingAudio ? 'တရားတော် ပြင်ဆင်ပြီးပါပြီ။' : 'တရားတော်အသစ် ထည့်သွင်းပြီးပါပြီ။');
    } catch (err: unknown) {
      setErrorMsg(err instanceof Error ? err.message : 'သိမ်းဆည်းမှု မအောင်မြင်ပါ။');
    } finally {
      setBusy(false);
    }
  };

  const handleSaveCategory = async (e: FormEvent) => {
    e.preventDefault();
    setBusy(true);
    setErrorMsg(null);
    try {
      await saveCategory({
        id: editingCategory?.id,
        name: cName,
        slug: cSlug,
        description: cDesc,
        sortOrder: editingCategory?.sortOrder ?? categories.length + 1,
        createdAt: editingCategory?.createdAt,
      });
      await onRefreshCatalog();
      resetCategoryForm();
      flashSuccess('အမျိုးအစား သိမ်းဆည်းပြီးပါပြီ။');
    } catch (err: unknown) {
      setErrorMsg(err instanceof Error ? err.message : 'သိမ်းဆည်းမှု မအောင်မြင်ပါ။');
    } finally {
      setBusy(false);
    }
  };

  const handleInitCategories = async () => {
    setBusy(true);
    setErrorMsg(null);
    try {
      await initializeCanonicalCategories();
      await onRefreshCatalog();
      flashSuccess('မူလ တရားတော်အမျိုးအစား ၈ ခုကို Firestore ထဲ ထည့်သွင်းပြီးပါပြီ။');
    } catch (err: unknown) {
      setErrorMsg(err instanceof Error ? err.message : 'ထည့်သွင်းမှု မအောင်မြင်ပါ။');
    } finally {
      setBusy(false);
    }
  };

  const handleMoveCategory = async (idx: number, dir: -1 | 1) => {
    const targetIdx = idx + dir;
    if (targetIdx < 0 || targetIdx >= categories.length) return;
    const a = categories[idx];
    const b = categories[targetIdx];
    setBusy(true);
    try {
      await saveCategory({ ...a, sortOrder: b.sortOrder });
      await saveCategory({ ...b, sortOrder: a.sortOrder });
      await onRefreshCatalog();
    } catch (err: unknown) {
      setErrorMsg(err instanceof Error ? err.message : 'အစီအစဉ် ပြောင်း၍ မရပါ။');
    } finally {
      setBusy(false);
    }
  };

  return (
    <section className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4">
        <div>
          <button
            type="button"
            onClick={onBack}
            className="inline-flex items-center gap-1.5 text-xs font-medium text-slate-500 dark:text-[#9E9A90] hover:text-[#D9A14A] mb-2"
          >
            <ArrowLeft className="w-3.5 h-3.5" />
            App သို့ ပြန်သွားရန်
          </button>
          <h1 className="text-2xl sm:text-3xl font-semibold tracking-tight text-slate-900 dark:text-[#F2EFE9]">
            Admin Content Management
          </h1>
          <p className="mt-1 text-xs text-slate-500 dark:text-[#8E8980]">
            {adminEmail ? `${adminEmail} · ` : ''}Custom ဆရာတော် ({teachers.length}) · Custom တရား ({audios.length}) · အမျိုးအစား ({categories.length})
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2 self-start sm:self-auto">
          <div className="inline-flex items-center p-1 rounded-xl bg-slate-900/[0.06] dark:bg-white/[0.06] overflow-x-auto max-w-full">
            {(
              [
                { id: 'sync', label: 'Sources & Sync' },
                { id: 'teachers', label: 'ဆရာတော်များ' },
                { id: 'audios', label: 'တရားတော်များ' },
                { id: 'categories', label: 'အမျိုးအစားများ' },
              ] as const
            ).map((t) => (
              <button
                key={t.id}
                type="button"
                onClick={() => setSection(t.id)}
                className={`px-3 py-2 rounded-lg text-xs font-medium whitespace-nowrap ${
                  section === t.id
                    ? 'bg-white dark:bg-[#D9A14A] text-slate-900 dark:text-[#0B0E12]'
                    : 'text-slate-600 dark:text-[#B9B4AA]'
                }`}
              >
                {t.label}
              </button>
            ))}
          </div>
          {onSignOut && (
            <button
              type="button"
              onClick={() => void onSignOut()}
              className="inline-flex items-center gap-1.5 px-3 h-10 rounded-xl bg-slate-900/[0.06] dark:bg-white/[0.08] text-xs font-medium hover:text-red-400"
            >
              <LogOut className="w-3.5 h-3.5" />
              ထွက်ရန်
            </button>
          )}
        </div>
      </div>

      {section === 'sync' && <AdminSyncPanel onSynced={onRefreshLibrary} />}

      {statusMsg && (
        <div className="rounded-xl bg-emerald-500/12 border border-emerald-500/30 px-4 py-3 text-xs text-emerald-700 dark:text-emerald-300 flex items-center gap-2">
          <CheckCircle2 className="w-4 h-4 shrink-0" />
          <span>{statusMsg}</span>
        </div>
      )}

      {errorMsg && (
        <div className="rounded-xl bg-red-500/12 border border-red-500/30 px-4 py-3 text-xs text-red-700 dark:text-red-300">
          {errorMsg}
        </div>
      )}

      {uploadPct !== null && (
        <div className="glass-panel rounded-xl p-3 flex items-center gap-3 text-xs">
          <Loader2 className="w-4 h-4 animate-spin text-[#D9A14A]" />
          <span className="font-mono-tabular">Uploading... {uploadPct}%</span>
          <div className="flex-1 h-1.5 rounded-full bg-slate-900/10 dark:bg-white/10 overflow-hidden">
            <div className="h-full bg-[#D9A14A]" style={{ width: `${uploadPct}%` }} />
          </div>
        </div>
      )}

      {/* A. TEACHER MANAGEMENT */}
      {section === 'teachers' && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
          <form onSubmit={handleSaveTeacher} className="lg:col-span-5 glass-panel rounded-2xl p-5 space-y-3.5">
            <h2 className="text-base font-semibold">
              {editingTeacher ? 'ဆရာတော် Profile ပြင်ဆင်ရန်' : 'ဆရာတော်အသစ် ထည့်သွင်းရန်'}
            </h2>
            <input
              type="text"
              required
              maxLength={160}
              value={tName}
              onChange={(e) => setTName(e.target.value)}
              placeholder="ဆရာတော်ဘွဲ့အမည် *"
              className="w-full h-11 px-3.5 rounded-xl bg-slate-900/[0.05] dark:bg-white/[0.07] text-sm focus:outline-none focus:ring-2 focus:ring-[#D9A14A]/60"
            />
            <input
              type="text"
              maxLength={200}
              value={tHonorific}
              onChange={(e) => setTHonorific(e.target.value)}
              placeholder="ဘွဲ့တံဆိပ်တော် (ဥပမာ - အဂ္ဂမဟာပဏ္ဍိတ)"
              className="w-full h-10 px-3.5 rounded-xl bg-slate-900/[0.05] dark:bg-white/[0.07] text-xs focus:outline-none focus:ring-2 focus:ring-[#D9A14A]/60"
            />
            <div className="grid grid-cols-2 gap-2.5">
              <input
                type="text"
                maxLength={200}
                value={tMonastery}
                onChange={(e) => setTMonastery(e.target.value)}
                placeholder="ကျောင်းတိုက် / ရိပ်သာ"
                className="h-10 px-3 rounded-xl bg-slate-900/[0.05] dark:bg-white/[0.07] text-xs focus:outline-none"
              />
              <input
                type="text"
                maxLength={60}
                value={tBirth}
                onChange={(e) => setTBirth(e.target.value)}
                placeholder="သက္ကရာဇ် (ဥပမာ ၁၈၉၉–၁၉၆၂)"
                className="h-10 px-3 rounded-xl bg-slate-900/[0.05] dark:bg-white/[0.07] text-xs focus:outline-none"
              />
            </div>
            <input
              type="text"
              maxLength={120}
              value={tLineage}
              onChange={(e) => setTLineage(e.target.value)}
              placeholder="ကမ္မဋ္ဌာန်းလမ်းစဉ် / သာသနာ့အစဉ်အလာ"
              className="w-full h-10 px-3.5 rounded-xl bg-slate-900/[0.05] dark:bg-white/[0.07] text-xs focus:outline-none"
            />
            <textarea
              rows={4}
              maxLength={3000}
              value={tBio}
              onChange={(e) => setTBio(e.target.value)}
              placeholder="ခွင့်ပြုချက်ရှိသော ကိုယ်ရေးအကျဉ်း (အတ္ထုပ္ပတ္တိ)"
              className="w-full p-3.5 rounded-xl bg-slate-900/[0.05] dark:bg-white/[0.07] text-xs leading-relaxed focus:outline-none focus:ring-2 focus:ring-[#D9A14A]/60"
            />

            <div className="space-y-2">
              <label className="text-xs text-slate-500 dark:text-[#9E9A90] block">
                ဆရာတော်ဓာတ်ပုံ (Auto-compressed Upload သို့မဟုတ် HTTPS URL)
              </label>
              <div className="flex gap-2">
                <input
                  type="url"
                  maxLength={1024}
                  value={tPhotoUrl}
                  onChange={(e) => setTPhotoUrl(e.target.value)}
                  placeholder="https://..."
                  className="flex-1 h-10 px-3 rounded-xl bg-slate-900/[0.05] dark:bg-white/[0.07] text-xs font-mono-tabular focus:outline-none"
                />
                <label className="cursor-pointer inline-flex items-center gap-1.5 px-3 h-10 rounded-xl bg-slate-900/[0.08] dark:bg-white/[0.1] text-xs font-medium shrink-0">
                  <Upload className="w-3.5 h-3.5" />
                  Upload
                  <input
                    type="file"
                    accept="image/*"
                    className="hidden"
                    onChange={(e) => {
                      const f = e.target.files?.[0];
                      if (f) void handleTeacherPhotoUpload(f);
                    }}
                  />
                </label>
              </div>
            </div>

            <label className="inline-flex items-center gap-2 text-xs cursor-pointer">
              <input
                type="checkbox"
                checked={tFeatured}
                onChange={(e) => setTFeatured(e.target.checked)}
                className="accent-[#D9A14A]"
              />
              Home Screen တွင် ဦးစားပေးပြသမည်
            </label>

            <div className="flex items-center gap-2 pt-1">
              <button
                type="submit"
                disabled={busy}
                className="flex-1 h-11 rounded-xl bg-[#D9A14A] text-[#0B0E12] text-xs font-semibold hover:bg-[#E5B363] disabled:opacity-50"
              >
                {editingTeacher ? 'ပြင်ဆင်သိမ်းဆည်းမည်' : 'ဆရာတော် ထည့်သွင်းမည်'}
              </button>
              {editingTeacher && (
                <button
                  type="button"
                  onClick={resetTeacherForm}
                  className="px-4 h-11 rounded-xl bg-slate-900/[0.06] dark:bg-white/[0.08] text-xs"
                >
                  ပယ်ဖျက်
                </button>
              )}
            </div>
          </form>

          <div className="lg:col-span-7 glass-panel rounded-2xl divide-y divide-slate-900/[0.06] dark:divide-white/[0.07]">
            {teachers.length === 0 ? (
              <p className="p-8 text-center text-xs text-slate-500">
                ဆရာတော် Profile မရှိသေးပါ။ ဘယ်ဘက် Form မှ ထည့်သွင်းနိုင်ပါသည်။
              </p>
            ) : (
              teachers.map((t) => (
                <div key={t.id} className="p-4 flex items-center gap-3.5">
                  <TeacherAvatar name={t.name} photoUrl={t.photoUrl} size="sm" />
                  <div className="min-w-0 flex-1">
                    <p className="text-sm font-semibold truncate">{t.name}</p>
                    <p className="text-xs text-slate-500 dark:text-[#8E8980] truncate">
                      {t.monastery || t.titleHonorific || 'Profile'} ·{' '}
                      {audios.filter((a) => a.teacherId === t.id).length} ပုဒ်
                    </p>
                  </div>
                  <button
                    type="button"
                    onClick={() => {
                      setEditingTeacher(t);
                      setTName(t.name);
                      setTHonorific(t.titleHonorific);
                      setTMonastery(t.monastery);
                      setTLineage(t.lineage);
                      setTBirth(t.birthYear);
                      setTBio(t.bio);
                      setTPhotoUrl(t.photoUrl);
                      setTFeatured(t.featured);
                    }}
                    aria-label="Edit"
                    className="w-9 h-9 rounded-lg flex items-center justify-center text-slate-500 hover:text-[#D9A14A]"
                  >
                    <Pencil className="w-4 h-4" />
                  </button>
                  <button
                    type="button"
                    onClick={async () => {
                      setBusy(true);
                      try {
                        await removeTeacher(t.id);
                        await onRefreshCatalog();
                        flashSuccess('ဆရာတော် Profile ဖျက်ပြီးပါပြီ။');
                      } catch (err: unknown) {
                        setErrorMsg(err instanceof Error ? err.message : 'ဖျက်၍ မရပါ။');
                      } finally {
                        setBusy(false);
                      }
                    }}
                    aria-label="Delete"
                    className="w-9 h-9 rounded-lg flex items-center justify-center text-slate-400 hover:text-red-500"
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                </div>
              ))
            )}
          </div>
        </div>
      )}

      {/* B. DHAMMA AUDIO MANAGEMENT */}
      {section === 'audios' && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
          <form onSubmit={handleSaveAudio} className="lg:col-span-5 glass-panel rounded-2xl p-5 space-y-3.5">
            <h2 className="text-base font-semibold">
              {editingAudio ? 'တရားတော် ပြင်ဆင်ရန်' : 'တရားတော်အသစ် ထည့်သွင်းရန်'}
            </h2>
            <input
              type="text"
              required
              maxLength={240}
              value={aTitle}
              onChange={(e) => setATitle(e.target.value)}
              placeholder="တရားတော်အမည် *"
              className="w-full h-11 px-3.5 rounded-xl bg-slate-900/[0.05] dark:bg-white/[0.07] text-sm focus:outline-none focus:ring-2 focus:ring-[#D9A14A]/60"
            />
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
              <select
                required
                value={aTeacherId || teachers[0]?.id || ''}
                onChange={(e) => setATeacherId(e.target.value)}
                className="h-10 px-3 rounded-xl bg-slate-900/[0.05] dark:bg-[#171C24] text-xs"
              >
                {teachers.length === 0 && <option value="">ဆရာတော် အရင်ထည့်ပါ</option>}
                {teachers.map((t) => (
                  <option key={t.id} value={t.id}>
                    {t.name}
                  </option>
                ))}
              </select>
              <select
                required
                value={aCategoryId || categories[0]?.id || ''}
                onChange={(e) => setACategoryId(e.target.value)}
                className="h-10 px-3 rounded-xl bg-slate-900/[0.05] dark:bg-[#171C24] text-xs"
              >
                {categories.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.name}
                  </option>
                ))}
              </select>
            </div>

            <div className="space-y-1.5">
              <label className="text-xs text-slate-500 dark:text-[#9E9A90] block">
                Audio ဖိုင် (Upload သို့မဟုတ် ခွင့်ပြုချက်ရ Storage HTTPS URL) *
              </label>
              <div className="flex gap-2">
                <input
                  type="url"
                  required
                  maxLength={1024}
                  value={aAudioUrl}
                  onChange={(e) => setAAudioUrl(e.target.value)}
                  placeholder="https://..."
                  className="flex-1 h-10 px-3 rounded-xl bg-slate-900/[0.05] dark:bg-white/[0.07] text-xs font-mono-tabular focus:outline-none"
                />
                <label className="cursor-pointer inline-flex items-center gap-1.5 px-3 h-10 rounded-xl bg-slate-900/[0.08] dark:bg-white/[0.1] text-xs font-medium shrink-0">
                  <Upload className="w-3.5 h-3.5" />
                  Audio
                  <input
                    type="file"
                    accept="audio/*"
                    className="hidden"
                    onChange={(e) => {
                      const f = e.target.files?.[0];
                      if (f) void handleAudioFileUpload(f);
                    }}
                  />
                </label>
              </div>
            </div>

            <div className="space-y-1.5">
              <label className="text-xs text-slate-500 dark:text-[#9E9A90] block">
                Cover Image (Preset သို့မဟုတ် Upload)
              </label>
              <div className="flex gap-2">
                <select
                  value={COVER_PRESETS.some((p) => p.url === aCoverUrl) ? aCoverUrl : 'custom'}
                  onChange={(e) => {
                    if (e.target.value !== 'custom') setACoverUrl(e.target.value);
                  }}
                  className="flex-1 h-10 px-3 rounded-xl bg-slate-900/[0.05] dark:bg-[#171C24] text-xs"
                >
                  {COVER_PRESETS.map((p) => (
                    <option key={p.url} value={p.url}>
                      {p.label}
                    </option>
                  ))}
                  {!COVER_PRESETS.some((p) => p.url === aCoverUrl) && (
                    <option value="custom">Custom Uploaded Image</option>
                  )}
                </select>
                <label className="cursor-pointer inline-flex items-center gap-1.5 px-3 h-10 rounded-xl bg-slate-900/[0.08] dark:bg-white/[0.1] text-xs font-medium shrink-0">
                  <Upload className="w-3.5 h-3.5" />
                  Cover
                  <input
                    type="file"
                    accept="image/*"
                    className="hidden"
                    onChange={(e) => {
                      const f = e.target.files?.[0];
                      if (f) void handleAudioCoverUpload(f);
                    }}
                  />
                </label>
              </div>
            </div>

            <div className="grid grid-cols-2 gap-2.5">
              <input
                type="number"
                min={0}
                max={86400}
                value={aDurationSec}
                onChange={(e) => setADurationSec(e.target.value)}
                placeholder="ကြာချိန် (စက္ကန့်)"
                className="h-10 px-3 rounded-xl bg-slate-900/[0.05] dark:bg-white/[0.07] text-xs font-mono-tabular"
              />
              <select
                value={aFormat}
                onChange={(e) => setAFormat(e.target.value as AudioFormat)}
                className="h-10 px-3 rounded-xl bg-slate-900/[0.05] dark:bg-[#171C24] text-xs font-mono-tabular"
              >
                {(['MP3', 'M4A', 'WAV', 'OGG'] as const).map((fmt) => (
                  <option key={fmt} value={fmt}>
                    {fmt}
                  </option>
                ))}
              </select>
            </div>

            <textarea
              rows={3}
              maxLength={2000}
              value={aDesc}
              onChange={(e) => setADesc(e.target.value)}
              placeholder="တရားတော် ဖော်ပြချက် (မထည့်လည်းရပါသည်)"
              className="w-full p-3 rounded-xl bg-slate-900/[0.05] dark:bg-white/[0.07] text-xs focus:outline-none"
            />

            <div className="flex flex-wrap gap-4 text-xs">
              <label className="inline-flex items-center gap-1.5 cursor-pointer">
                <input
                  type="checkbox"
                  checked={aPublished}
                  onChange={(e) => setAPublished(e.target.checked)}
                  className="accent-[#D9A14A]"
                />
                Published
              </label>
              <label className="inline-flex items-center gap-1.5 cursor-pointer">
                <input
                  type="checkbox"
                  checked={aFeatured}
                  onChange={(e) => setAFeatured(e.target.checked)}
                  className="accent-[#D9A14A]"
                />
                Featured Banner
              </label>
              <label className="inline-flex items-center gap-1.5 cursor-pointer">
                <input
                  type="checkbox"
                  checked={aDownloadable}
                  onChange={(e) => setADownloadable(e.target.checked)}
                  className="accent-[#D9A14A]"
                />
                Offline Download ခွင့်ပြု
              </label>
            </div>

            <div className="flex gap-2 pt-1">
              <button
                type="submit"
                disabled={busy}
                className="flex-1 h-11 rounded-xl bg-[#D9A14A] text-[#0B0E12] text-xs font-semibold hover:bg-[#E5B363] disabled:opacity-50"
              >
                {editingAudio ? 'ပြင်ဆင်သိမ်းဆည်းမည်' : 'တရားတော် ထည့်သွင်းမည်'}
              </button>
              {editingAudio && (
                <button
                  type="button"
                  onClick={resetAudioForm}
                  className="px-4 h-11 rounded-xl bg-slate-900/[0.06] dark:bg-white/[0.08] text-xs"
                >
                  ပယ်ဖျက်
                </button>
              )}
            </div>
          </form>

          <div className="lg:col-span-7 glass-panel rounded-2xl divide-y divide-slate-900/[0.06] dark:divide-white/[0.07]">
            {audios.length === 0 ? (
              <p className="p-8 text-center text-xs text-slate-500">
                တရားတော်အသံဖိုင် မရှိသေးပါ။ ဘယ်ဘက် Form မှ ထည့်သွင်းနိုင်ပါသည်။
              </p>
            ) : (
              audios.map((a) => (
                <div key={a.id} className="p-4 flex items-center gap-3">
                  <div className="min-w-0 flex-1">
                    <p className="text-sm font-semibold truncate">{a.title}</p>
                    <p className="text-xs text-slate-500 dark:text-[#8E8980] truncate mt-0.5">
                      {a.teacherName} · {a.categoryName} · {a.format}
                      {a.durationSec > 0 ? ` · ${formatTime(a.durationSec)}` : ''} ·{' '}
                      {a.published ? 'Published' : 'Draft'}
                    </p>
                  </div>
                  <button
                    type="button"
                    title={a.published ? 'Unpublish' : 'Publish'}
                    onClick={async () => {
                      setBusy(true);
                      try {
                        await saveAudio({ ...a, published: !a.published });
                        await onRefreshCatalog();
                      } finally {
                        setBusy(false);
                      }
                    }}
                    className="w-9 h-9 rounded-lg flex items-center justify-center text-slate-500 hover:text-[#D9A14A]"
                  >
                    {a.published ? <Eye className="w-4 h-4" /> : <EyeOff className="w-4 h-4" />}
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      setEditingAudio(a);
                      setATitle(a.title);
                      setATeacherId(a.teacherId);
                      setACategoryId(a.categoryId);
                      setAAudioUrl(a.audioUrl);
                      setACoverUrl(a.coverUrl || COVER_PRESETS[0].url);
                      setADurationSec(String(a.durationSec));
                      setAFormat(a.format);
                      setADesc(a.description);
                      setAFeatured(a.featured);
                      setAPublished(a.published);
                      setADownloadable(a.downloadable);
                    }}
                    className="w-9 h-9 rounded-lg flex items-center justify-center text-slate-500 hover:text-[#D9A14A]"
                  >
                    <Pencil className="w-4 h-4" />
                  </button>
                  <button
                    type="button"
                    onClick={async () => {
                      setBusy(true);
                      try {
                        await removeAudio(a.id);
                        await onRefreshCatalog();
                        flashSuccess('တရားတော် ဖျက်ပြီးပါပြီ။');
                      } finally {
                        setBusy(false);
                      }
                    }}
                    className="w-9 h-9 rounded-lg flex items-center justify-center text-slate-400 hover:text-red-500"
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                </div>
              ))
            )}
          </div>
        </div>
      )}

      {/* C. CATEGORY MANAGEMENT */}
      {section === 'categories' && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
          <div className="lg:col-span-5 space-y-4">
            <form onSubmit={handleSaveCategory} className="glass-panel rounded-2xl p-5 space-y-3.5">
              <h2 className="text-base font-semibold">
                {editingCategory ? 'အမျိုးအစား ပြင်ဆင်ရန်' : 'အမျိုးအစားအသစ် ထည့်သွင်းရန်'}
              </h2>
              <input
                type="text"
                required
                maxLength={120}
                value={cName}
                onChange={(e) => setCName(e.target.value)}
                placeholder="အမျိုးအစား အမည် (မြန်မာ Unicode) *"
                className="w-full h-11 px-3.5 rounded-xl bg-slate-900/[0.05] dark:bg-white/[0.07] text-sm"
              />
              <input
                type="text"
                maxLength={80}
                value={cSlug}
                onChange={(e) => setCSlug(e.target.value)}
                placeholder="slug (ဥပမာ - vipassana)"
                className="w-full h-10 px-3.5 rounded-xl bg-slate-900/[0.05] dark:bg-white/[0.07] text-xs font-mono-tabular"
              />
              <input
                type="text"
                maxLength={400}
                value={cDesc}
                onChange={(e) => setCDesc(e.target.value)}
                placeholder="အကျဉ်းချုပ် ဖော်ပြချက်"
                className="w-full h-10 px-3.5 rounded-xl bg-slate-900/[0.05] dark:bg-white/[0.07] text-xs"
              />
              <div className="flex gap-2">
                <button
                  type="submit"
                  disabled={busy}
                  className="flex-1 h-11 rounded-xl bg-[#D9A14A] text-[#0B0E12] text-xs font-semibold"
                >
                  {editingCategory ? 'ပြင်ဆင်မည်' : 'ထည့်သွင်းမည်'}
                </button>
                {editingCategory && (
                  <button
                    type="button"
                    onClick={resetCategoryForm}
                    className="px-4 h-11 rounded-xl bg-slate-900/[0.06] dark:bg-white/[0.08] text-xs"
                  >
                    ပယ်ဖျက်
                  </button>
                )}
              </div>
            </form>

            <button
              type="button"
              disabled={busy}
              onClick={() => void handleInitCategories()}
              className="w-full h-11 rounded-xl glass-panel text-xs font-semibold text-[#A06D1F] dark:text-[#ECC278] hover:border-[#D9A14A]/50 inline-flex items-center justify-center gap-2"
            >
              <Plus className="w-4 h-4" />
              မူလ အမျိုးအစား ၈ ခု Firestore ထဲ ထည့်သွင်းရန်
            </button>
          </div>

          <div className="lg:col-span-7 glass-panel rounded-2xl divide-y divide-slate-900/[0.06] dark:divide-white/[0.07]">
            {categories.map((cat, idx) => (
              <div key={cat.id} className="p-4 flex items-center gap-3">
                <span className="font-mono-tabular text-xs text-slate-400 w-6">
                  {String(idx + 1).padStart(2, '0')}
                </span>
                <div className="min-w-0 flex-1">
                  <p className="text-sm font-semibold truncate">{cat.name}</p>
                  <p className="text-xs text-slate-500 dark:text-[#8E8980] truncate">
                    {cat.slug} · {audios.filter((a) => a.categoryId === cat.id).length} ပုဒ်
                  </p>
                </div>
                <button
                  type="button"
                  disabled={idx === 0 || busy}
                  onClick={() => void handleMoveCategory(idx, -1)}
                  aria-label="Move up"
                  className="w-8 h-8 rounded-lg flex items-center justify-center text-slate-400 disabled:opacity-25"
                >
                  <ArrowUp className="w-4 h-4" />
                </button>
                <button
                  type="button"
                  disabled={idx === categories.length - 1 || busy}
                  onClick={() => void handleMoveCategory(idx, 1)}
                  aria-label="Move down"
                  className="w-8 h-8 rounded-lg flex items-center justify-center text-slate-400 disabled:opacity-25"
                >
                  <ArrowDown className="w-4 h-4" />
                </button>
                <button
                  type="button"
                  onClick={() => {
                    setEditingCategory(cat);
                    setCName(cat.name);
                    setCSlug(cat.slug);
                    setCDesc(cat.description);
                  }}
                  aria-label="Edit"
                  className="w-8 h-8 rounded-lg flex items-center justify-center text-slate-500 hover:text-[#D9A14A]"
                >
                  <Pencil className="w-4 h-4" />
                </button>
                <button
                  type="button"
                  onClick={async () => {
                    setBusy(true);
                    try {
                      await removeCategory(cat.id);
                      await onRefreshCatalog();
                      flashSuccess('အမျိုးအစား ဖျက်ပြီးပါပြီ။');
                    } finally {
                      setBusy(false);
                    }
                  }}
                  aria-label="Delete"
                  className="w-8 h-8 rounded-lg flex items-center justify-center text-slate-400 hover:text-red-500"
                >
                  <Trash2 className="w-4 h-4" />
                </button>
              </div>
            ))}
          </div>
        </div>
      )}
    </section>
  );
}
