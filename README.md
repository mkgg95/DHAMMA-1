# DHAMMA AUDIO (Native Android)

Native Kotlin & Jetpack Compose rewrite of **DHAMMA AUDIO**, a peaceful Myanmar Buddhist Dhamma audio library application.

## Features
- **Home**: Time-of-day Myanmar greeting, featured hero banner, Continue Listening card, Featured & Popular Sayadaws, Sutta & canonical category grid, Latest & Popular Dhamma talks, Sayadaw preview list, and Recently Played.
- **Dhamma Library**: Live directory & page indexing from `dhammadownload.com` (Myanmar & English directories) with Myanmar Unicode ↔ English bilingual search alias expansion, search history, quick topic filters, category chips, sort options (Latest, Title, Sayadaw, Offline only), list/grid toggle, and the **11 Maha Paritta Suttas (ပရိတ်ကြီး ၁၁ သုတ်)** with expandable Pali excerpts, Myanmar meanings, and live matched audio.
- **Sayadaws**: Searchable & sortable directory with portrait extraction and dedicated Sayadaw profile screens featuring on-demand indexing, in-Sayadaw search/category filters, favorite, share, play all, and batch offline downloads.
- **Saved (100% Local & Private)**: Room-backed Favorites (Sayadaws & talks), custom Playlists (create, delete, add/remove tracks, play), and Offline Downloads with storage summary, pause/resume/retry, and delete confirmations. No login required.
- **Audio Player & Background Playback**: Media3 ExoPlayer & `MediaSessionService` foreground notification/lock-screen/Bluetooth controls, mini player dock, and full-screen player with scrubber, 10s skip, shuffle, repeat (off/all/one), speed (0.5x–2.0x), sleep timer (15/30/45/60m, custom, end of track), offline indicator, and queue sheet.
- **Offline Downloads**: WorkManager-backed persistent downloads to `filesDir/dhamma_offline` with atomic `.part` HTTP Range resume, audio header verification, and Wi-Fi-only option.
- **Settings**: Audio quality, default playback speed, Light (Monastic Ivory) / Dark mode toggle, Android 13+ notification permission toggle, Wi-Fi-only downloads, manual catalog sync, cache/history clearing, About dialog, native Share, and Contact Developer link.
