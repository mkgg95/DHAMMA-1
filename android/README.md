# DHAMMA AUDIO — Standalone Build & Ownership Guide (GitHub မလိုအပ်ပါ)

> **အရေးကြီးသော မှတ်ချက်:** Primary Native Kotlin/Jetpack Compose Android Project သည် **Root Directory (`app/`)** တွင် ရှိပြီး GitHub Actions APK Build သည်လည်း Root (`app/`) ကို Build ထုတ်ပေးပါသည်။ ဤ `android/` ဖိုဒါသည် Optional WebView Wrapper module ဖြစ်ပါသည်။

ဤ Project ကို GitHub Actions သို့မဟုတ် Google AI Studio အပေါ် မှီခိုရန် မလိုအပ်ဘဲ သင့်ကိုယ်ပိုင်ကွန်ပျူတာနှင့် ကိုယ်ပိုင် Hosting တွင် အပြည့်အဝ Build နှင့် Deploy ပြုလုပ်နိုင်ပါသည်။

---

## ၁။ PWA Install နှင့် Native Android APK Install ကွာခြားချက်

| အချက် | PWA Standalone Install (Web) | Native Android App (APK / AAB) |
| :--- | :--- | :--- |
| **Install လုပ်နည်း** | Chrome မှ `App သွင်းရန်` ခလုတ်နှိပ်၍ Home Screen သို့ ထည့်သွင်းခြင်း | APK ဖိုင်တိုက်ရိုက် Install (သို့) Google Play Store (AAB) |
| **Chrome Address Bar** | `display: standalone` ကြောင့် ဖုန်းတွင် Fullscreen ပုံစံပွင့်ပါသည် | Android Native Window အစစ် (Browser လုံးဝမပါ) |
| **Offline Storage** | Browser IndexedDB Persistent Storage (Browser နှင့် ချိတ်ဆက်) | Android Private App Storage (`AudioDownloadWorker` + `Media3`) |
| **Background Audio** | HTML5 Audio + MediaSession API | Android Foreground Service (`DhammaPlaybackService`) |

> **မှတ်ချက်:** Web/PWA တွင် Download လုပ်ထားသော Offline Audio ဖိုင်များနှင့် Native Android APK ထဲတွင် Download လုပ်ထားသော ဖိုင်များသည် သိုလှောင်ရာနေရာ (Storage) သီးခြားစီ ဖြစ်ပါသည်။

---

## ၂။ Website / PWA ကို Local သို့မဟုတ် ကိုယ်ပိုင် Hosting တွင် Build လုပ်နည်း

လိုအပ်ချက်: **Node.js 20+**

```bash
# ၁။ Dependencies သွင်းရန်
npm install

# ၂။ Production Build ထုတ်ရန်
npm run build

# ၃။ Production Server ဖွင့်ရန် (Port 3000)
npm start
```

- Environment variables များကို `.env.example` အတိုင်း `.env` ဖိုင်တွင် ထည့်သွင်းပါ (API key များကို source code ထဲတွင် မထည့်ပါနှင့်)။
- HTTPS ရှိသော မည်သည့် Hosting / Domain (VPS, Cloud Run, Railway, Render စသည်) တွင်မဆို PWA Install နှင့် Service Worker အလိုအလျောက် အလုပ်လုပ်ပါသည်။

---

## ၃။ Native Android APK & Play Store AAB ကို GitHub မပါဘဲ Local Build လုပ်နည်း

လိုအပ်ချက်: **Android Studio (Ladybug+)**, **JDK 17**, **Android SDK 35**

1. Android Studio ကိုဖွင့်၍ ဤ Project ထဲရှိ **`android/`** ဖိုဒါကို တိုက်ရိုက် Open လုပ်ပါ။
2. `PaOhMyanmarPyum.ttf` ဖောင့်သည် `android/app/src/main/assets/fonts/PaOhMyanmarPyum.ttf` တွင် ထည့်သွင်းပြီးသား ဖြစ်ပါသည်။
3. Gradle Sync ပြီးဆုံးပါက Terminal (သို့မဟုတ် Android Studio Build Menu) မှ ထုတ်ယူပါ —

### Debug APK ထုတ်ရန်
```bash
./gradlew :app:assembleDebug
```
- ထွက်လာမည့်နေရာ: `android/app/build/outputs/apk/debug/`

### Signed Release APK ထုတ်ရန် (တိုက်ရိုက် Install လုပ်ရန်)
1. Android Studio → **Build → Generate Signed App Bundle / APK → APK** ကိုရွေးပါ။
2. Keystore အသစ် (သို့) ရှိပြီးသား `release.jks` ကိုရွေး၍ password ထည့်ပြီး **release** build ထုတ်ပါ။
- Command line ဖြင့်: `./gradlew :app:assembleRelease`

### Google Play Store AAB ထုတ်ရန်
1. Android Studio → **Build → Generate Signed App Bundle / APK → Android App Bundle** ကိုရွေးပါ။
- Command line ဖြင့်: `./gradlew :app:bundleRelease`
- ထွက်လာမည့်နေရာ: `android/app/build/outputs/bundle/release/`

---

## ၄။ Project Backup (ZIP / Archive) သိမ်းဆည်းနည်း

- **AI Studio မှ:** ညာဘက်အပေါ် Menu → **Download / Export project** ဖြင့် Source Code အားလုံးကို ZIP အဖြစ် ဒေါင်းလုဒ်လုပ်နိုင်ပါသည်။
- **Local Terminal မှ:**
```bash
# Website + Android အပြည့်အစုံ backup (node_modules နှင့် build cache မပါ)
tar -czf dhamma-audio-backup.tar.gz --exclude=node_modules --exclude=dist --exclude=android/app/build .

# Android Project သီးသန့် backup
tar -czf dhamma-audio-android.tar.gz --exclude=android/app/build android
```
