# DHAMMA AUDIO — မြန်မာဗုဒ္ဓဘာသာ တရားတော် အသံစုစည်းမှု App လမ်းညွှန်

**DHAMMA AUDIO** သည် မြန်မာဆရာတော်ကြီးများနှင့် ထေရဝါဒဗုဒ္ဓဘာသာ ဆရာတော်ကြီးများ ဟောကြားတော်မူခဲ့သော တရားတော်များ၊ ပရိတ်ကြီး (၁၁) သုတ်၊ ပဋ္ဌာန်းနှင့် အဘိဓမ္မာတရားတော်များကို Website နှင့် Android ဖုန်းတို့တွင် Login မလိုဘဲ အေးချမ်းစွာ နာယူနိုင်ရန် တည်ဆောက်ထားသော ဓမ္မဒါန App ဖြစ်ပါသည်။

---

## ၁။ App အကြောင်း အကျဉ်းချုပ်

- **Website (PWA):** `https://dhamma-audio-pro.ai.studio/`
- **Android Native App:** Kotlin နှင့် Jetpack Compose ဖြင့် တည်ဆောက်ထားပြီး Media3 ExoPlayer နောက်ခံအသံဖွင့်စနစ်၊ Offline Download စနစ်နှင့် မြန်မာဖောင့် (`PaOhMyanmarPyum.ttf`) အပြည့်အစုံ ပါဝင်ပါသည်။
- **Login / Register မလိုပါ:** ကိုယ်ရေးအချက်အလက် မတောင်းခံဘဲ အကြိုက်ဆုံးများ၊ Playlist များနှင့် Offline ဖိုင်များကို သင့်ဖုန်းအတွင်း၌သာ သိမ်းဆည်းပေးပါသည်။

---

## ၂။ အဓိက Features များ

- **ပင်မ (Home):** အချိန်အလိုက် မြန်မာနှုတ်ခွန်းဆက်စကား၊ ဆက်လက်နားထောင်ရန် (Continue Listening)၊ ထူးခြားဆရာတော်ကြီးများ၊ တရားအမျိုးအစား (၈) ခုနှင့် မဟာပရိတ်ကြီး (၁၁) သုတ်/သုတ္တန်တရားများ။
- **တရားတော်များ (Library):**
  - မြန်မာ (Unicode) နှင့် အင်္ဂလိပ် နှစ်ဘာသာဖြင့် တရားတော်နှင့် ဆရာတော် ရှာဖွေနိုင်ခြင်း။
  - မဟာပရိတ်ကြီး (၁၁) သုတ် ပါဠိတော်၊ မြန်မာပြန်နှင့် သက်ဆိုင်ရာ အသံဖိုင်များ။
  - အဘိဓမ္မာ (မြန်မာ / အင်္ဂလိပ်) တရားတော်များ ထပ်မံတိုးချဲ့ပါဝင်ခြင်း။
- **ဆရာတော်များ (Teachers):** ဆရာတော် ဓာတ်ပုံများ၊ တရားပုဒ်ရေ၊ ဆရာတော်တစ်ပါးချင်းစီ၏ စာမျက်နှာ၊ Play All နှင့် အစုလိုက် Offline Download ဆွဲနိုင်ခြင်း။
- **သိမ်းဆည်းမှု (Saved):** အကြိုက်ဆုံးတရား/ဆရာတော်များ၊ ကိုယ်ပိုင် Playlist ဖန်တီးခြင်းနှင့် Offline Download ဖိုင်များကို Pause / Resume / Retry / Delete စီမံနိုင်ခြင်း။
- **Audio Player:** Screen ပိတ်ထားချိန်နှင့် Lock Screen တွင် ဆက်ဖွင့်နိုင်ခြင်း၊ 10s ကျော်/နောက်ပြန်၊ Sleep Timer (15/30/45/60m / Track အဆုံး)၊ အမြန်နှုန်း (0.5x–2.0x)၊ Shuffle နှင့် Repeat။

---

## ၃။ Website နှင့် Android App ချိတ်ဆက် Sync လုပ်ပုံ

- Android App သည် `https://dhamma-audio-pro.ai.studio/api/library/...` မှ ဆရာတော်စာရင်းနှင့် တရားတော်အသစ်များကို အလိုအလျောက် ရယူပေါင်းစည်းပေးသည့်အပြင် `https://www.dhammadownload.com/` ၏ Myanmar, English, Abhidhamma Myanmar, Abhidhamma English စာမျက်နှာများမှလည်း တိုက်ရိုက် ဖတ်ရှု Sync လုပ်နိုင်ပါသည်။
- ထို့ကြောင့် APK အသစ် ထပ်မံ Build မလုပ်ရဘဲ တရားတော်အသစ်များကို Website နှင့်အတူ ဆက်လက်ရရှိနိုင်ပါသည်။
- Offline သိမ်းဆည်းပြီးသား ဖိုင်များကို App ဖွင့်တိုင်း Disk နှင့် ပြန်စစ်ဆေးပေးသောကြောင့် အင်တာနက်မရှိချိန်တွင် Offline ဖိုင်များသာမက App တွင်းရှိ ဖွင့်မရသော Error များကို လျှော့ချထားပါသည်။

---

## ၄။ မူရင်း UI နှင့် Features များ မပျက်စီးအောင် ထိန်းသိမ်းထားပုံ

- မူရင်း UI Design၊ အရောင်စနစ် (Monastic Ivory & Dark Mode)၊ `PaOhMyanmarPyum.ttf` မြန်မာဖောင့်၊ App Icon များ၊ Bottom Navigation (၅) ခုနှင့် အလုပ်လုပ်နေသော Features များအားလုံးကို မဖျက်ဘဲ မူရင်းအတိုင်း ထိန်းသိမ်းထားပါသည်။
- အတုအယောင် (Demo/Mock) ခလုတ်များ၊ မရှိသော တရားတော်/ဆရာတော်/URL များ လုံးဝ မထည့်သွင်းထားပါ။

---

## ၅။ ပြင်ဆင်ထားသော အဓိက Bug များ

1. **Category ရွေးချယ်မှု Fix:** Home (သို့) Library မှ တရားအမျိုးအစားတစ်ခုမှ နောက်တစ်ခုသို့ ပြောင်းလဲချိန်တွင် ယခင်စာရင်းဟောင်းများ ကပ်မကျန်စေရန် ရှင်းလင်းပေးခြင်းနှင့် "ပင်မသို့ ပြန်သွားရန်" ခလုတ် + Back ခလုတ် ချိတ်ဆက်ပေးခြင်း။
2. **About Section Fix:** Website နှင့် Android နှစ်ခုလုံး၏ About မျက်နှာပြင်တွင် Fake ဂဏန်းများ မသုံးဘဲ App ထဲတွင် လက်ရှိရှိနေသော ဆရာတော်၊ တရားတော်၊ ကဏ္ဍနှင့် Offline ဖိုင်အရေအတွက် အစစ်ကိုသာ ဖော်ပြပေးခြင်းနှင့် Developer ဆိုင်ရာ ခက်ခဲသောစကားလုံးများကို ဖတ်ရလွယ်ကူသော မြန်မာစကားဖြင့် ပြောင်းလဲခြင်း။
3. **App Exit Flow Fix:** Back ခလုတ်နှိပ်ချိန် (သို့) ဆက်တင် → **"App မှ ထွက်ရန်"** ကို နှိပ်ချိန်တွင် "DHAMMA AUDIO မှ ထွက်ခွာတော့မှာလား?" အတည်ပြု Dialog ပြသပြီး App မှ စနစ်တကျ ထွက်ခွာနိုင်ခြင်း။

---

## ၆။ GitHub Actions မှ APK Download လုပ်နည်း

1. GitHub Repository (`mkgg95/DHAMMA-1`) ၏ **Actions** Tab သို့ ဝင်ပါ။
2. **DHAMMA AUDIO PRO - Verify and Build APK** workflow ၏ နောက်ဆုံး Run (အစိမ်းရောင် Checkmark) ကို နှိပ်ပါ။
3. စာမျက်နှာအောက်ဆုံးရှိ **Artifacts** အပိုင်းမှ **`DHAMMA-AUDIO-PRO-APK`** ကို နှိပ်၍ ZIP ဖိုင်အဖြစ် Download ဆွဲပါ။
4. Download ရလာသော ZIP ဖိုင်ကို Extract (ဖြည်) ပြီး အထဲရှိ `app-debug.apk` ကို ရယူပါ။ (Release Tag `v*` နှင့် Keystore Secrets ထည့်ထားပါက `DHAMMA-AUDIO-PRO-RELEASE-APK` ကိုလည်း ရရှိနိုင်ပါသည်။)

---

## ၇။ Android ဖုန်းတွင် APK Install လုပ်နည်း

1. Download လုပ်ထားသော `.apk` ဖိုင်ကို Android ဖုန်း File Manager မှတစ်ဆင့် နှိပ်ပါ။
2. *"Install unknown apps"* ခွင့်ပြုချက်တောင်းပါက **Settings → Allow from this source** ကို ဖွင့်ပေးပါ။
3. **Install** ကို နှိပ်ပြီး ပြီးဆုံးပါက App ကို ဖွင့်၍ စတင်နာယူနိုင်ပါပြီ။

---

## ၈။ Project ဖိုင်ဖွဲ့စည်းပုံ (အဓိက ဖိုင်များ)

- `app/` — Native Android Jetpack Compose App (`MainActivity.kt`, `DhammaViewModel.kt`, `DhammaRepository.kt`, `DhammaWebsiteApi.kt`, `DhammaDownloadScraper.kt`, `DhammaDatabase.kt`, `DhammaPlaybackService.kt`, `AudioDownloadWorker.kt`)
- `src/` — Website / PWA Frontend (React + TypeScript + Tailwind CSS)
- `server/` — Backend Library Index, Live Website API နှင့် `dhammadownload.com` Parsers (`DhammaDownloadSource.ts`, `SourceRegistry.ts`, `libraryIndex.ts`)
- `.github/workflows/android-apk.yml` — Web Check နှင့် Android APK အလိုအလျောက် Build Workflow
- `android/` — (Optional) WebView Wrapper Module

---

## ၉။ Build နှင့် Test စစ်ဆေးမှု အခြေအနေ

- **Website / Backend:** TypeScript စစ်ဆေးမှု (`npm run lint`) နှင့် Production Web Build (`npm run build`) ဖြင့် စစ်ဆေးပါသည်။
- **Android Unit & Robolectric Tests:** HTML Scraper, Abhidhamma Category, Bilingual Search, Room Repository နှင့် Download Reconciliation Test များ (`./gradlew :app:testDebugUnitTest`) ပါဝင်ပါသည်။
- **Android APK Build:** `./gradlew :app:assembleDebug` ဖြင့် `app/build/outputs/apk/debug/app-debug.apk` ကို Build လုပ်စစ်ဆေးပါသည်။
- **မှတ်ချက်:** ဤ Cloud Environment တွင် Android Emulator / ADB မရှိသောကြောင့် ဖုန်းအစစ်ပေါ်တွင် Touch/Audio ဖွင့်စမ်းသပ်မှုကို သုံးစွဲသူ၏ ဖုန်း/GitHub APK Artifact မှတစ်ဆင့် ဆက်လက်စမ်းသပ်ရန် လိုအပ်ပါသည်။

---

## ၁၀။ GitHub Push အခြေအနေ

- ဤ Project Workspace သည် `.git` ချိတ်ဆက်မထားသော AI Studio container environment ဖြစ်ပြီး တောင်းဆိုထားသော Repository (`https://github.com/mkgg95/DHAMMA-1`) သို့ Token / Push ခွင့်ပြုချက် မရှိသဖြင့် အလိုအလျောက် `git push` မပြုလုပ်နိုင်ပါ။
- AI Studio မှ **Export ZIP / Push to GitHub** ဖြင့် `mkgg95/DHAMMA-1` (`main`) သို့ တင်ပေးလိုက်သည်နှင့် GitHub Actions မှ APK ကို အလိုအလျောက် Build ထုတ်ပေးပါလိမ့်မည်။

---

## ၁၁။ Developer ဆက်သွယ်ရန်

- App အတွင်းရှိ **ဆက်တင် (Settings) → Developer ကို ဆက်သွယ်ရန်** ခလုတ်မှတစ်ဆင့် အကြံပြုချက်နှင့် တရားတော်တောင်းဆိုမှုများ ပေးပို့နိုင်ပါသည်။
