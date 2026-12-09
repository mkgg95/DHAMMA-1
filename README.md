# Dhamma Audio — Native Android App (Kotlin & Jetpack Compose)

**Dhamma Audio** သည် မြန်မာဆရာတော်ကြီးများနှင့် ထေရဝါဒဗုဒ္ဓဘာသာ ဆရာတော်ကြီးများ ဟောကြားတော်မူခဲ့သော တရားတော်များ၊ ပရိတ်ကြီး (၁၁) သုတ်၊ ပဋ္ဌာန်းနှင့် အဘိဓမ္မာတရားတော်များကို Android ဖုန်းတွင် Login မလိုဘဲ အေးချမ်းစွာ နာယူနိုင်ရန် Kotlin နှင့် Jetpack Compose ဖြင့် တည်ဆောက်ထားသော Native Android Application ဖြစ်ပါသည်။

---

## ၁။ အဓိက Features များ

- **ပင်မ (Home):** အချိန်အလိုက် မြန်မာနှုတ်ခွန်းဆက်စကား၊ ဆက်လက်နားထောင်ရန် (Continue Listening)၊ ထူးခြားဆရာတော်ကြီးများ၊ တရားအမျိုးအစား (၈) ခုနှင့် မဟာပရိတ်ကြီး (၁၁) သုတ်/သုတ္တန်တရားများ။
- **တရားတော်များ (Library):**
  - မြန်မာ (Unicode) နှင့် အင်္ဂလိပ် နှစ်ဘာသာဖြင့် တရားတော်နှင့် ဆရာတော် ရှာဖွေနိုင်ခြင်း။
  - မဟာပရိတ်ကြီး (၁၁) သုတ် ပါဠိတော်၊ မြန်မာပြန်နှင့် သက်ဆိုင်ရာ အသံဖိုင်များ။
  - အဘိဓမ္မာ (မြန်မာ / အင်္ဂလိပ်) တရားတော်များနှင့် Pagination စနစ်။
- **ဆရာတော်များ (Teachers):** ဆရာတော် ဓာတ်ပုံများ၊ တရားပုဒ်ရေ၊ ဆရာတော်တစ်ပါးချင်းစီ၏ ကိုယ်ရေးအကျဉ်းနှင့် တရားစာမျက်နှာ၊ Play All နှင့် အစုလိုက် Offline Download ဆွဲနိုင်ခြင်း။
- **သိမ်းဆည်းမှု (Saved):** အကြိုက်ဆုံးတရား/ဆရာတော်များ (Favorites)၊ ကိုယ်ပိုင် Playlist ဖန်တီးခြင်းနှင့် Offline Download ဖိုင်များကို WorkManager ဖြင့် Pause / Resume / Retry / Delete စီမံနိုင်ခြင်း။
- **Audio Player (Media3 ExoPlayer):** Screen ပိတ်ထားချိန်နှင့် Lock Screen တွင် ဆက်ဖွင့်နိုင်ခြင်း၊ 10s ကျော်/နောက်ပြန်၊ Sleep Timer (15/30/45/60m / Track အဆုံး)၊ အမြန်နှုန်း (0.5x–2.0x)၊ Shuffle နှင့် Repeat။
- **Local-First & Privacy:** Account Sign-In မလိုအပ်ဘဲ Favorites, Playlists, Listening Progress, Search History နှင့် App Settings များကို Room Database ဖြင့် သင့်စက်အတွင်း၌သာ သီးသန့်သိမ်းဆည်းပေးပါသည်။

---

## ၂။ Project ဖွဲ့စည်းပုံ

- `app/src/main/java/com/dhammaaudiopro/`
  - `MainActivity.kt` — App Shell, Edge-to-Edge UI, Adaptive NavigationBar/NavigationRail, Share & Support Intent များ
  - `viewmodel/DhammaViewModel.kt` — Reactive StateFlow, MediaController, Sleep Timer နှင့် Offline Download စီမံမှု
  - `data/local/DhammaDatabase.kt` — Room Entities နှင့် DAOs
  - `data/remote/` — `DhammaWebsiteApi.kt`, `DhammaDownloadScraper.kt`, `BilingualSearchMap.kt`
  - `data/repository/DhammaRepository.kt` — Catalog Sync, Bilingual Query နှင့် Local CRUD
  - `service/DhammaPlaybackService.kt` — Media3 `MediaSessionService`
  - `worker/` — `AudioDownloadWorker.kt`, `DhammaDownloadManager.kt`
  - `ui/` — `HomeScreen.kt`, `LibraryScreen.kt`, `ParittaSection.kt`, `TeachersScreen.kt`, `SavedScreen.kt`, `SettingsScreen.kt`, `SupportAndAboutDialogs.kt`, `AudioPlayerSheet.kt`, `SharedComponents.kt`, `Theme.kt`
- `app/src/main/assets/fonts/PaOhMyanmarPyum.ttf` — Myanmar Unicode Typography Asset
- `app/src/test/java/com/dhammaaudiopro/` — Unit & Robolectric Tests (`DhammaDownloadScraperTest.kt`, `DhammaRepositoryAndRobolectricTest.kt`)

---

## ၃။ Build နှင့် Test စစ်ဆေးမှု

- **Debug APK Build:** `./gradlew :app:assembleDebug` (`app/build/outputs/apk/debug/app-debug.apk`)
- **Unit & Robolectric Tests:** `./gradlew :app:testDebugUnitTest`
- **GitHub Actions:** `.github/workflows/android-apk.yml` မှ APK ကို အလိုအလျောက် Build နှင့် Test စစ်ဆေးပေးပါသည်။
