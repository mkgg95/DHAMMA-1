package com.dhammaaudiopro.data.model

enum class AppTab {
    HOME,
    DHAMMA,
    TEACHERS,
    SAVED,
    SETTINGS
}

enum class SavedSection(val label: String) {
    FAVORITES("အကြိုက်ဆုံး"),
    PLAYLISTS("Playlist"),
    DOWNLOADS("Offline")
}

enum class RepeatMode {
    OFF,
    ONE,
    ALL
}

enum class SleepMode {
    OFF,
    MIN_15,
    MIN_30,
    MIN_45,
    MIN_60,
    CUSTOM,
    END_OF_TRACK
}

enum class AudioSortOption(val label: String) {
    LATEST("နောက်ဆုံးထည့်သွင်းမှု"),
    TITLE("တရားအမည်အလိုက်"),
    SAYADAW("ဆရာတော်အမည်အလိုက်"),
    OFFLINE("Offline ဖိုင်များသာ")
}

enum class SayadawSortOption(val label: String) {
    POPULAR("တရားအများဆုံး"),
    PHOTOS("ပုံပါသော ဆရာတော်"),
    NAME("အမည်အလိုက်")
}

data class Teacher(
    val id: String,
    val name: String,
    val englishSlug: String = "",
    val pageUrl: String = "",
    val photoUrl: String = "",
    val bio: String = "",
    val audioCount: Int = 0,
    val featured: Boolean = false,
    val indexed: Boolean = false,
    val verified: Boolean = true,
    val sourceId: String = "dhammadownload-mm",
    val sourceName: String = "Dhamma Download (Myanmar)",
    val language: String = "my",
    val lastSyncedAt: Long = 0L
)

data class DhammaCategory(
    val id: String,
    val name: String,
    val slug: String,
    val description: String,
    val sortOrder: Int,
    val audioCount: Int = 0
)

data class DhammaAudio(
    val id: String,
    val title: String,
    val teacherId: String,
    val teacherName: String,
    val section: String? = null,
    val categoryId: String,
    val categoryName: String,
    val audioUrl: String,
    val coverUrl: String = "",
    val durationSec: Int = 0,
    val format: String = "MP3",
    val downloadable: Boolean = true,
    val sourceId: String = "dhammadownload-mm",
    val sourceName: String = "Dhamma Download (Myanmar)",
    val publishedAt: Long = 0L
)

data class FavoriteItem(
    val id: String,
    val itemType: String, // "audio" | "teacher"
    val itemId: String,
    val title: String,
    val subtitle: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class Playlist(
    val id: String,
    val name: String,
    val description: String = "",
    val audioIds: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class DownloadRecord(
    val audioId: String,
    val sayadawId: String = "",
    val title: String,
    val teacherName: String,
    val coverUrl: String = "",
    val audioUrl: String,
    val localFilePath: String = "",
    val format: String = "MP3",
    val durationSec: Int = 0,
    val status: String, // "downloading" | "paused" | "completed" | "failed"
    val progress: Int = 0,
    val bytesDownloaded: Long = 0L,
    val totalBytes: Long = 0L,
    val errorMessage: String? = null,
    val downloadedAt: Long = System.currentTimeMillis()
)

data class PlaybackProgress(
    val audioId: String,
    val title: String,
    val teacherId: String = "",
    val teacherName: String,
    val categoryId: String = "cat-discourse",
    val categoryName: String = "",
    val audioUrl: String = "",
    val coverUrl: String = "",
    val format: String = "MP3",
    val positionSec: Int = 0,
    val durationSec: Int = 0,
    val completed: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

data class UserAppSettings(
    val darkTheme: Boolean = false,
    val audioQuality: String = "high", // "standard" | "high"
    val defaultSpeed: Float = 1.0f,
    val wifiOnlyDownload: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis()
)

data class LibraryStats(
    val totalSayadaws: Int = 0,
    val indexedSayadaws: Int = 0,
    val sayadawsWithPhotos: Int = 0,
    val totalAudios: Int = 0,
    val syncInProgress: Boolean = false,
    val syncError: String? = null
)

data class VirtualSuttaCategory(
    val id: String,
    val slug: String,
    val name: String,
    val subtitle: String,
    val keyword: String
)

data class ParittaSuttaDef(
    val number: Int,
    val id: String,
    val name: String,
    val paliName: String,
    val benefit: String,
    val query: String,
    val matchKeywords: List<String>,
    val paliExcerpt: String,
    val myanmarText: String
)

data class TopicFilter(
    val label: String,
    val query: String
)

object DhammaCatalogConstants {
    const val SUPPORT_EMAIL = "nainglin012@goatmail.uk"
    const val APP_VERSION_NAME = "1.0.0"
    const val DEVELOPER_FACEBOOK_URL = "https://www.facebook.com/share/1J4Y2i5YDc/link"

    val CANONICAL_CATEGORIES: List<DhammaCategory> = listOf(
        DhammaCategory(
            id = "cat-meditation",
            name = "တရားထိုင်ခြင်း",
            slug = "meditation",
            description = "အလုပ်ပေးတရား၊ အာနာပါနနှင့် သမထတရားထိုင်နည်းများ",
            sortOrder = 1
        ),
        DhammaCategory(
            id = "cat-vipassana",
            name = "ဝိပဿနာတရား",
            slug = "vipassana",
            description = "အနိစ္စ၊ ဒုက္ခ၊ အနတ္တ နှင့် ခန္ဓာဉာဏ်ရောက် ဝိပဿနာတရားတော်များ",
            sortOrder = 2
        ),
        DhammaCategory(
            id = "cat-magga-phala",
            name = "မဂ်ဖိုလ်တရား",
            slug = "magga-phala",
            description = "သစ္စာလေးပါး၊ ပဋိစ္စသမုပ္ပါဒ်နှင့် မဂ်ဖိုလ်နိဗ္ဗာန်ဆိုင်ရာ တရားတော်များ",
            sortOrder = 3
        ),
        DhammaCategory(
            id = "cat-satipatthana",
            name = "သတိပဋ္ဌာန်တရား",
            slug = "satipatthana",
            description = "ကာယ၊ ဝေဒနာ၊ စိတ္တ၊ ဓမ္မ သတိပဋ္ဌာန်တရားတော်များ",
            sortOrder = 4
        ),
        DhammaCategory(
            id = "cat-abhidhamma",
            name = "အဘိဓမ္မာတရား",
            slug = "abhidhamma",
            description = "စိတ်၊ စေတသိက်၊ ရုပ်၊ နိဗ္ဗာန်၊ ပဋ္ဌာန်းနှင့် စာဝါတရားတော်များ",
            sortOrder = 5
        ),
        DhammaCategory(
            id = "cat-daily-dhamma",
            name = "နေ့စဉ်တရားတော်များ",
            slug = "daily-dhamma",
            description = "မေတ္တာ၊ သီလ၊ ဒါန၊ ပရိတ်၊ ဝတ်ရွတ်စဉ်နှင့် နေ့စဉ်နာယူဖွယ်တရားများ",
            sortOrder = 6
        ),
        DhammaCategory(
            id = "cat-retreat",
            name = "တရားစခန်းတရားတော်များ",
            slug = "retreat",
            description = "ရက်တို၊ ရက်ရှည် တရားစခန်းနှင့် ဝါတွင်းတရားတော်များ",
            sortOrder = 7
        ),
        DhammaCategory(
            id = "cat-discourse",
            name = "တရားပွဲအသံဖိုင်များ",
            slug = "discourse",
            description = "ဓမ္မသဘင် တရားပွဲများနှင့် အထွေထွေ ဗုဒ္ဓဒေသနာတော်များ",
            sortOrder = 8
        )
    )

    val HOME_SUTTA_CARDS: List<VirtualSuttaCategory> = listOf(
        VirtualSuttaCategory("cat-paritta", "paritta", "ပရိတ်ကြီး ၁၁ သုတ်", "၁၁ သုတ်", "ပရိတ်"),
        VirtualSuttaCategory("cat-mangala", "mangala", "မင်္ဂလာသုတ်", "သုတ္တန်တရား", "မင်္ဂလ"),
        VirtualSuttaCategory("cat-ratana", "ratana", "ရတနသုတ်", "သုတ္တန်တရား", "ရတန"),
        VirtualSuttaCategory("cat-metta", "metta", "မေတ္တသုတ်", "သုတ္တန်တရား", "မေတ္တ"),
        VirtualSuttaCategory("cat-dhammacakka", "dhammacakka", "ဓမ္မစကြာသုတ်", "သုတ္တန်တရား", "ဓမ္မစကြာ")
    )

    val TOPIC_FILTERS: List<TopicFilter> = listOf(
        TopicFilter("ဝိပဿနာ", "ဝိပဿနာ"),
        TopicFilter("ပဋ္ဌာန်း", "ပဋ္ဌာန်း"),
        TopicFilter("ဓမ္မစကြာ", "ဓမ္မစကြာ"),
        TopicFilter("သတိပဋ္ဌာန်", "သတိပဋ္ဌာန်"),
        TopicFilter("မေတ္တာ", "မေတ္တာ"),
        TopicFilter("ကမ္မဋ္ဌာန်း", "ကမ္မဋ္ဌာန်း"),
        TopicFilter("ပဋိစ္စသမုပ္ပါဒ်", "ပဋိစ္စသမုပ္ပါဒ်"),
        TopicFilter("နိဗ္ဗာန်", "နိဗ္ဗာန်"),
        TopicFilter("မင်္ဂလသုတ်", "မင်္ဂလသုတ်"),
        TopicFilter("အဘိဓမ္မာ", "အဘိဓမ္မာ")
    )

    fun verifiedBioForSayadaw(name: String, englishSlug: String): String {
        val key = "$name $englishSlug".lowercase()
        return when {
            key.contains("mahasi") || key.contains("မဟာစည်") ->
                "မြန်မာနိုင်ငံနှင့် ကမ္ဘာတစ်ဝန်း ဝိပဿနာသတိပဋ္ဌာန် ရှုမှတ်နည်းကို ကျယ်ပြန့်စွာ ဟောကြားပြသတော်မူခဲ့သော ကျေးဇူးတော်ရှင် မဟာစည်ဆရာတော်ဘုရားကြီး၏ တရားတော်များ။"
            key.contains("mogok") || key.contains("မိုးကုတ်") ->
                "ပဋိစ္စသမုပ္ပါဒ်တရားတော်နှင့် ခန္ဓာဉာဏ်ရောက် ဝိပဿနာတရားတော်များကို ရှင်းလင်းပြတ်သားစွာ ဟောကြားတော်မူခဲ့သော ကျေးဇူးတော်ရှင် မိုးကုတ်ဆရာတော်ဘုရားကြီး။"
            key.contains("nyanissara") || key.contains("sitagu") || key.contains("သီတဂူ") ->
                "သီတဂူကမ္ဘာ့ဗုဒ္ဓတက္ကသိုလ် အဓိပတိ သီတဂူဆရာတော်ဘုရားကြီး ဒေါက်တာအရှင်ဉာဏိဿရ ဟောကြားတော်မူသော တရားတော်များ။"
            key.contains("paauk") || key.contains("pa-auk") || key.contains("ဖားအောက်") ->
                "သမထနှင့် ဝိပဿနာ ကမ္မဋ္ဌာန်းကျင့်စဉ်တရားတော်များကို နည်းစနစ်တကျ ဟောကြားပြသတော်မူသော ဖားအောက်တောရဆရာတော်ဘုရားကြီး။"
            key.contains("nandamala") || key.contains("ပါမောက္ခချုပ်") || key.contains("နန္ဒမာလာ") ->
                "အဘိဓမ္မာတရားတော်များ၊ ပဋိစ္စသမုပ္ပါဒ်နှင့် သုတ္တန်ဒေသနာတော်များကို ကျမ်းဂန်အထောက်အထားခိုင်မာစွာ ဟောကြားတော်မူသော ပါမောက္ခချုပ်ဆရာတော် ဒေါက်တာဘဒ္ဒန္တနန္ဒမာလာဘိဝံသ။"
            key.contains("sandadika") || key.contains("shweparami") || key.contains("ရွှေပါရမီ") || key.contains("ဆန္ဒာဓိက") ->
                "နေ့စဉ်ဘဝ ကျင့်သုံးဖွယ် ဓမ္မစာပေနှင့် တရားတော်များကို ဟောကြားတော်မူသော ရွှေပါရမီတောရဆရာတော် အရှင်ဆန္ဒာဓိက။"
            key.contains("chanmyay") || key.contains("janakabhivamsa") || key.contains("ချမ်းမြေ့") || key.contains("ဇနကာဘိဝံသ") ->
                "ချမ်းမြေ့ရိပ်သာ ကျောင်းတိုက်၏ အဓိပတိ ဆရာတော်ကြီး အရှင်ဇနကာဘိဝံသ ဟောကြားတော်မူသော သတိပဋ္ဌာန်နှင့် ဗုဒ္ဓစာပေတရားတော်များ။"
            key.contains("jotika") || key.contains("ဇောတိက") ->
                "မဟာမြိုင်တောရ ဆရာတော် ဦးဇောတိက ဟောကြားတော်မူသော စိတ်နှလုံးငြိမ်းချမ်းရေးနှင့် သတိပဋ္ဌာန်တရားတော်များ။"
            key.contains("tejaniya") || key.contains("တေဇနိယ") || key.contains("ရွှေဥမင်") ->
                "ရွှေဥမင်ဓမ္မသုခတောရ ဆရာတော် အရှင်တေဇနိယ ဟောကြားတော်မူသော နေ့စဉ်ဘဝ သတိပဋ္ဌာန် ရှုမှတ်နည်းတရားတော်များ။"
            key.contains("oxford") || key.contains("dhammasami") || key.contains("အောက်စဖို့ဒ်") || key.contains("ဓမ္မသာမိ") ->
                "ရှမ်းပြည်နယ် ဗုဒ္ဓတက္ကသိုလ် တည်ထောင်သူ အောက်စဖို့ဒ်ဆရာတော် ဒေါက်တာအရှင်ဓမ္မသာမိ ဟောကြားတော်မူသော တရားတော်များ။"
            key.contains("silananda") || key.contains("သီလာနန္ဒ") ->
                "သီတဂူနှင့် ထေရဝါဒဗုဒ္ဓသာသနာပြု ဆရာတော်ကြီး ဦးသီလာနန္ဒာဘိဝံသ ဟောကြားတော်မူသော အဘိဓမ္မာနှင့် ဝိပဿနာတရားတော်များ။"
            key.contains("pilot") || key.contains("jeyapandita") || key.contains("ပိုင်းလော့") || key.contains("ဇေယျပဏ္ဍိတ") ->
                "မိုးညှင်းသိင်္ဂီရိပ်သာ ပိုင်းလော့ဆရာတော် အရှင်ဇေယျပဏ္ဍိတ ဟောကြားတော်မူသော ခန္ဓာဉာဏ်ရောက် တရားတော်များ။"
            key.contains("mingun") || key.contains("မင်းကွန်း") ->
                "တိပိဋကဓရ ဓမ္မဘဏ္ဍာဂါရိက မင်းကွန်းဆရာတော်ဘုရားကြီး ဦးဝိစိတ္တသာရာဘိဝံသ ဟောကြားရွတ်ဖတ်တော်မူခဲ့သော ပရိတ်ကြီးနှင့် မဟာဗုဒ္ဓဝင် တရားတော်များ။"
            key.contains("webu") || key.contains("ဝေဘူ") ->
                "သီလ၊ သမာဓိ၊ ပညာနှင့် အာနာပါန ကျင့်စဉ်ကို အားထုတ်ကျင့်ကြံရန် ဟောကြားဆုံးမတော်မူခဲ့သော ကျေးဇူးတော်ရှင် ဝေဘူဆရာတော်ဘုရားကြီး။"
            key.contains("sunlun") || key.contains("စွန်းလွန်း") ->
                "စွန်းလွန်းဂူကျောင်း ဝိပဿနာ ရှုမှတ်နည်းကို ဟောကြားပြသတော်မူခဲ့သော ကျေးဇူးတော်ရှင် စွန်းလွန်းဆရာတော်ဘုရားကြီး။"
            key.contains("ledi") || key.contains("လယ်တီ") ->
                "မြန်မာဗုဒ္ဓစာပေနှင့် ဝိပဿနာတရားတော်များကို ကျမ်းဂန်များစွာဖြင့် ဟောကြားပြုစုတော်မူခဲ့သော လယ်တီဆရာတော်ဘုရားကြီး။"
            key.contains("mrauk") || key.contains("waryamainda") || key.contains("မြောက်ဦး") ->
                "မြောက်ဦးဆရာတော် အရှင်ဝါယာမိန္ဒ ဟောကြားတော်မူသော ဝိပဿနာနှင့် ဓမ္မဒေသနာတရားတော်များ။"
            else -> ""
        }
    }

    val PARITTA_11_SUTTAS: List<ParittaSuttaDef> = listOf(
        ParittaSuttaDef(
            number = 1,
            id = "paritta-01-mangala",
            name = "မင်္ဂလသုတ်",
            paliName = "Maṅgala Sutta",
            benefit = "ကြီးပွားချမ်းသာခြင်းနှင့် ၃၈ ဖြာ မင်္ဂလာတရား ပြည့်စုံစေရန်",
            query = "မင်္ဂလသုတ်",
            matchKeywords = listOf("မင်္ဂလသုတ်", "မင်္ဂလာသုတ်", "mangala sutta"),
            paliExcerpt = "အသေဝနာ စ ဗာလာနံ၊ ပဏ္ဍိတာနဉ္စ သေဝနာ။\nပူဇာ စ ပူဇနေယျာနံ၊ ဧတံ မင်္ဂလမုတ္တမံ။",
            myanmarText = "လူမိုက်ကို မမှီဝဲ မပေါင်းသင်းရခြင်း၊ ပညာရှိသူတော်ကောင်းကို မှီဝဲပေါင်းသင်းရခြင်း၊ ပူဇော်ထိုက်သူတို့ကို ပူဇော်ရခြင်း — ဤသုံးပါးသည် မြတ်သောမင်္ဂလာ မည်၏။\n\nမင်္ဂလသုတ်တွင် မြတ်စွာဘုရားရှင်သည် လောကီလောကုတ္တရာ နှစ်ဖြာချမ်းသာကြောင်းဖြစ်သော (၃၈) ဖြာ မင်္ဂလာတရားတော်များကို အစဉ်အတိုင်း ဟောကြားတော်မူခဲ့ပါသည်။"
        ),
        ParittaSuttaDef(
            number = 2,
            id = "paritta-02-ratana",
            name = "ရတနသုတ်",
            paliName = "Ratana Sutta",
            benefit = "ကပ်ဘေးအန္တရာယ်၊ ရောဂါဘယနှင့် ဘေးဆိုးအပေါင်းမှ ကင်းဝေးစေရန်",
            query = "ရတနသုတ်",
            matchKeywords = listOf("ရတနသုတ်", "ရတနာသုတ်", "ratana sutta", "ratanasuta"),
            paliExcerpt = "ယံ ကိဉ္စိ ဝိတ္တံ ဣဓ ဝါ ဟုရံ ဝါ၊ သဂ္ဂေသု ဝါ ယံ ရတနံ ပဏီတံ။\nန နော သမံ အတ္ထိ တထာဂတေန၊ ဣဒမ္ပိ ဗုဒ္ဓေ ရတနံ ပဏီတံ။",
            myanmarText = "ဤလူ့ပြည်၌လည်းကောင်း၊ နဂါးဂဠုန်ပြည်၌လည်းကောင်း၊ နတ်ပြည်တို့၌လည်းကောင်း အမြတ်ဆုံးဖြစ်သော ရတနာသည် ဘုရားရှင်နှင့် တူမျှသည်မရှိ။ ဤသစ္စာစကားကြောင့် သတ္တဝါအပေါင်း ချမ်းသာကြပါစေ။\n\nဝေသာလီပြည်၌ ကပ်သုံးပါး ကျရောက်စဉ် ရတနာသုံးပါး၏ ဂုဏ်တော်သစ္စာဖြင့် အန္တရာယ်ကင်းငြိမ်းစေရန် ဟောကြားတော်မူခဲ့သော သုတ်တော်ဖြစ်ပါသည်။"
        ),
        ParittaSuttaDef(
            number = 3,
            id = "paritta-03-metta",
            name = "မေတ္တသုတ်",
            paliName = "Karaṇīya Metta Sutta",
            benefit = "ချစ်ခင်နှစ်လိုဖွယ်ဖြစ်စေရန်၊ အိပ်မက်ဆိုးကင်း၍ ငြိမ်းချမ်းစေရန်",
            query = "မေတ္တသုတ်",
            matchKeywords = listOf("မေတ္တသုတ်", "မေတ္တာသုတ်", "metta sutta", "karaniya metta"),
            paliExcerpt = "သဗ္ဗေ သတ္တာ ဘဝန္တု သုခိတတ္တာ။\nမာတာ ယထာ နိယံ ပုတ္တမာယုသာ ဧကပုတ္တမနုရက္ခေ။",
            myanmarText = "အလုံးစုံသော သတ္တဝါအပေါင်းတို့သည် ကိုယ်စိတ်နှစ်ဖြာ ချမ်းသာကြပါစေ။ မိခင်သည် မိမိ၏ တစ်ဦးတည်းသော သားငယ်ကို အသက်ဖြင့် စောင့်ရှောက်သကဲ့သို့ သတ္တဝါအားလုံးအပေါ်၌ အတိုင်းအရှည်မရှိသော မေတ္တာစိတ်ကို ပွားများအပ်၏။"
        ),
        ParittaSuttaDef(
            number = 4,
            id = "paritta-04-khandha",
            name = "ခန္ဓသုတ်",
            paliName = "Khandha Sutta",
            benefit = "အဆိပ်ရှိသော သတ္တဝါများနှင့် ဘေးအန္တရာယ်များမှ ကင်းဝေးစေရန်",
            query = "ခန္ဓသုတ်",
            matchKeywords = listOf("ခန္ဓသုတ်", "ခန္ဓပရိတ်", "khandha sutta"),
            paliExcerpt = "ဝိရူပက္ခေဟိ မေ မေတ္တံ၊ မေတ္တံ ဧရာပထေဟိ မေ။\nသဗ္ဗေ သတ္တာ သဗ္ဗေ ပါဏာ၊ သဗ္ဗေ ဘူတာ စ ကေဝလာ။",
            myanmarText = "ဝိရူပက္ခနဂါးမင်းတို့နှင့် အကျွန်ုပ်၏ မေတ္တာသည် အတူဖြစ်ပါစေ။ ဧရာပထနဂါးမင်းတို့နှင့်လည်း မေတ္တာအတူဖြစ်ပါစေ။ အလုံးစုံသော သတ္တဝါတို့သည် ကောင်းမြတ်သော ချမ်းသာကို တွေ့မြင်ကြပါစေ၊ မည်သူ့ထံသို့မျှ ဆင်းရဲဒုက္ခ မကျရောက်ပါစေနှင့်။"
        ),
        ParittaSuttaDef(
            number = 5,
            id = "paritta-05-mora",
            name = "မောရသုတ်",
            paliName = "Mora Sutta",
            benefit = "နေ့ညမပြတ် အကာအကွယ်ရရှိစေရန်နှင့် အနှောင့်အယှက်ကင်းစေရန်",
            query = "မောရသုတ်",
            matchKeywords = listOf("မောရသုတ်", "မောရပရိတ်", "mora sutta"),
            paliExcerpt = "ဥဒေတယံ စက္ခုမာ ဧကရာဇာ၊ ဟရိဿဝဏ္ဏော ပထဝိပ္ပဘာသော။\nတံ တံ နမဿာမိ ဟရိဿဝဏ္ဏံ ပထဝိပ္ပဘာသံ။",
            myanmarText = "မြေပြင်အားလုံးကို ရွှေအဆင်းဖြင့် ထွန်းလင်းစေလျက် တက်လာသော နေမင်းကိုလည်းကောင်း၊ အလုံးစုံသော တရားတို့ကို သိမြင်တော်မူသော ရှေးဘုရားရှင်အပေါင်းကိုလည်းကောင်း ရှိခိုးဦးချပါ၏။ ယနေ့တစ်နေ့လုံး ချမ်းသာစွာ နေနိုင်ပါစေသတည်း။"
        ),
        ParittaSuttaDef(
            number = 6,
            id = "paritta-06-vatta",
            name = "ဝဋ္ဋသုတ်",
            paliName = "Vaṭṭa Sutta",
            benefit = "မီးဘေးအန္တရာယ်နှင့် ဘေးဆိုးများမှ ကာကွယ်ငြိမ်းအေးစေရန်",
            query = "ဝဋ္ဋသုတ်",
            matchKeywords = listOf("ဝဋ္ဋသုတ်", "ဝဋ္ဋပရိတ်", "vatta sutta"),
            paliExcerpt = "သန္တိ ပက္ခာ အပတနာ၊ သန္တိ ပါဒါ အဝဉ္စနာ။\nမာတာ ပိတာ စ နိက္ခန္တာ၊ ဇာတဝေဒ ပဋိက္ကမ။",
            myanmarText = "အတောင်တို့သည် ရှိကြသော်လည်း မပျံနိုင်သေး။ ခြေတို့သည် ရှိကြသော်လည်း မသွားနိုင်သေး။ မိဘတို့သည်လည်း ရှောင်ခွာသွားကြကုန်ပြီ။ အို-တောမီး၊ ငါ၏ သစ္စာစကားကြောင့် နောက်သို့ ဆုတ်ခွာဖဲကြဉ်ပါလော့။"
        ),
        ParittaSuttaDef(
            number = 7,
            id = "paritta-07-dhajagga",
            name = "ဓဇဂ္ဂသုတ်",
            paliName = "Dhajagga Sutta",
            benefit = "ကြောက်ရွံ့ထိတ်လန့်ခြင်း၊ ကြက်သီးမွေးညင်းထခြင်းတို့ ပျောက်ကင်းစေရန်",
            query = "ဓဇဂ္ဂသုတ်",
            matchKeywords = listOf("ဓဇဂ္ဂသုတ်", "ဓဇဂ္ဂသုတ္တန်", "dhajagga"),
            paliExcerpt = "ဣတိပိ သော ဘဂဝါ အရဟံ၊ သမ္မာသမ္ဗုဒ္ဓေါ၊ ဝိဇ္ဇာစရဏသမ္ပန္နော၊ သုဂတော၊ လောကဝိဒူ။",
            myanmarText = "တောအရပ်၊ သစ်ပင်ရင်း၊ ဆိတ်ငြိမ်ရာအရပ်တို့၌ ကြောက်ရွံ့ထိတ်လန့်မှု ဖြစ်ပေါ်လာသောအခါ ဘုရားဂုဏ်တော်၊ တရားဂုဏ်တော်၊ သံဃာဂုဏ်တော်တို့ကို အောက်မေ့ဆင်ခြင်ရာ၏။ ထိုသို့ အောက်မေ့သည်ရှိသော် ကြောက်ရွံ့မှုအလုံးစုံ ကွယ်ပျောက်ငြိမ်းအေး၏။"
        ),
        ParittaSuttaDef(
            number = 8,
            id = "paritta-08-atanatiya",
            name = "အာဋာနာဋိယသုတ်",
            paliName = "Āṭānāṭiya Sutta",
            benefit = "မကောင်းသော ပယောဂ၊ နတ်ဆိုးအနှောင့်အယှက်များမှ ကင်းဝေးစေရန်",
            query = "အာဋာနာဋိယ",
            matchKeywords = listOf("အာဋာနာဋိယသုတ်", "အာဋာနာဋိယ", "atanatiya"),
            paliExcerpt = "ဝိပဿိဿ စ နမတ္ထု၊ စက္ခုမန္တဿ သိရီမတော။\nသိခိဿပိ စ နမတ္ထု၊ သဗ္ဗဘူတာနုကမ္ပိနော။",
            myanmarText = "ဝိပဿီ၊ သိခီ၊ ဝေဿဘူ၊ ကကုသန်၊ ကောဏာဂုံ၊ ကဿပ၊ ဂေါတမ ဟူသော ဘုရားရှင် ခုနစ်ဆူတို့အား ရှိခိုးဦးချပါ၏။ ဤပရိတ်အရံအတားဖြင့် ကိုယ်စိတ်နှစ်ဖြာ ဘေးကင်းလုံခြုံ ချမ်းသာကြပါစေ။"
        ),
        ParittaSuttaDef(
            number = 9,
            id = "paritta-09-angulimala",
            name = "အင်္ဂုလိမာလသုတ်",
            paliName = "Aṅgulimāla Sutta",
            benefit = "ကိုယ်ဝန်ဆောင်မိခင်များ ချောမွေ့ဘေးကင်းစွာ မီးဖွားနိုင်စေရန်",
            query = "အင်္ဂုလိမာလ",
            matchKeywords = listOf("အင်္ဂုလိမာလသုတ်", "အင်္ဂုလိမာလ", "angulimala"),
            paliExcerpt = "ယတောဟံ ဘဂိနိ အရိယာယ ဇာတိယာ ဇာတော၊\nနာဘိဇာနာမိ သဉ္စိစ္စ ပါဏံ ဇီဝိတာ ဝေါရောပေတာ။",
            myanmarText = "နှမ၊ ငါသည် မြတ်သော အရိယာဇာတ်၌ ဖြစ်သည့်အချိန်မှစ၍ သတ္တဝါတစ်ဦးတစ်ယောက်ကိုမျှ စေတနာဖြင့် အသက်သတ်ဖူးသည်ဟု မသိ။ ဤသစ္စာစကားကြောင့် သင့်အားလည်းကောင်း၊ သင်၏ ဝမ်းတွင်းသားငယ်အားလည်းကောင်း ချမ်းသာခြင်း ဖြစ်ပါစေသတည်း။"
        ),
        ParittaSuttaDef(
            number = 10,
            id = "paritta-10-bojjhanga",
            name = "ဗောဇ္ဈင်္ဂသုတ်",
            paliName = "Bojjhaṅga Sutta",
            benefit = "ရောဂါဝေဒနာ သက်သာပျောက်ကင်း၍ ကျန်းမာချမ်းသာစေရန်",
            query = "ဗောဇ္ဈင်",
            matchKeywords = listOf("ဗောဇ္ဈင်္ဂသုတ်", "ဗောဇ္ဈင်သုတ်", "bojjhanga sutta", "bojjhanga"),
            paliExcerpt = "သတိ သမ္ဗောဇ္ဈင်္ဂေါ၊ ဓမ္မဝိစယ သမ္ဗောဇ္ဈင်္ဂေါ၊ ဝီရိယ၊ ပီတိ၊ ပဿဒ္ဓိ၊ သမာဓိ၊ ဥပေက္ခာ သမ္ဗောဇ္ဈင်္ဂေါ။",
            myanmarText = "သတိ၊ ဓမ္မဝိစယ၊ ဝီရိယ၊ ပီတိ၊ ပဿဒ္ဓိ၊ သမာဓိ၊ ဥပေက္ခာ ဟူသော ဗောဇ္ဈင် (၇) ပါးတရားတော်ကို ပွားများအောက်မေ့ခြင်းဖြင့် မဟာကဿပနှင့် မဟာမောဂ္ဂလာန် မထေရ်မြတ်တို့ အနာရောဂါမှ သက်သာပျောက်ကင်းတော်မူခဲ့ကြ၏။ ဤသစ္စာကြောင့် အခါခပ်သိမ်း ကျန်းမာချမ်းသာပါစေ။"
        ),
        ParittaSuttaDef(
            number = 11,
            id = "paritta-11-pubbanha",
            name = "ပုဗ္ဗဏှသုတ်",
            paliName = "Pubbaṇha Sutta",
            benefit = "နံနက်၊ နေ့လယ်၊ ညချမ်း အချိန်တိုင်း ကောင်းမြတ်သော မင်္ဂလာဖြစ်စေရန်",
            query = "ပုဗ္ဗဏှ",
            matchKeywords = listOf("ပုဗ္ဗဏှသုတ်", "ပုဗ္ဗဏှ", "pubbanha"),
            paliExcerpt = "သုနက္ခတ္တံ သုမင်္ဂလံ၊ သုပ္ပဘာတံ သုဟုဋ္ဌိတံ။\nသုခဏော သုမုဟုတ္တော စ၊ သုယိဋ္ဌံ ဗြဟ္မစာရိသု။",
            myanmarText = "ကောင်းသော ကိုယ်အမူအရာ၊ နှုတ်အမူအရာ၊ စိတ်အမူအရာတို့ကို ပြုကျင့်သော အချိန်သည်ပင် ကောင်းသော နက္ခတ်၊ ကောင်းသော မင်္ဂလာ၊ ကောင်းသော မိုးသောက်ချိန်၊ ကောင်းသော ခဏမုဟုတ် မည်၏။"
        )
    )

    val PLAYBACK_SPEEDS: List<Float> = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
}

enum class EventSourcePlatform(val label: String) {
    YOUTUBE("YouTube"),
    FACEBOOK("Facebook"),
    WEBSITE("Website")
}

enum class EventVerificationStatus {
    PENDING,
    VERIFIED,
    REJECTED,
    HIDDEN
}

enum class EventLifecycleStatus(val label: String) {
    LIVE_NOW("တိုက်ရိုက် LIVE"),
    TODAY("ယနေ့ အစီအစဉ်"),
    UPCOMING("မကြာမီ ကျင်းပမည်"),
    COMPLETED("ပြီးဆုံးပြီး"),
    POSTPONED("ရွှေ့ဆိုင်း"),
    CANCELLED("ပယ်ဖျက်")
}

enum class EventFilterTab(val label: String) {
    ALL("အားလုံး"),
    LIVE_NOW("Live နေသည်"),
    TODAY("ယနေ့"),
    UPCOMING("မကြာမီ"),
    COMPLETED("ပြီးဆုံးပြီး")
}

data class DhammaEvent(
    val id: String,
    val dedupKey: String,
    val title: String,
    val sayadawName: String,
    val sayadawPhotoUrl: String = "",
    val categoryName: String = "ဓမ္မသဘင်",
    val eventDateText: String = "",
    val startTimeEpochMs: Long = 0L,
    val endTimeEpochMs: Long = 0L,
    val timezoneId: String = "Asia/Yangon",
    val location: String = "",
    val organizer: String = "",
    val description: String = "",
    val posterUrl: String = "",
    val sourcePlatform: EventSourcePlatform = EventSourcePlatform.WEBSITE,
    val sourcePageName: String = "",
    val sourceUrl: String = "",
    val liveUrl: String = "",
    val verificationStatus: EventVerificationStatus = EventVerificationStatus.PENDING,
    val lifecycleStatus: EventLifecycleStatus = EventLifecycleStatus.UPCOMING,
    val pinned: Boolean = false,
    val discoveredAt: Long = 0L,
    val updatedAt: Long = 0L,
    val reminderEnabled: Boolean = false
)

enum class AdminTab(val label: String) {
    OVERVIEW("Overview"),
    ALL_EVENTS("တရားပွဲအားလုံး"),
    PENDING("စိစစ်ရန်"),
    VERIFIED("အတည်ပြုပြီး"),
    REJECTED("ပယ်ချထား"),
    HIDDEN("ဖျောက်ထား"),
    DISCOVER("Discover"),
    SAYADAWS("ဆရာတော်များ"),
    AUDIOS("တရားအသံများ"),
    CATEGORIES("အမျိုးအစား"),
    SOURCES("Sources"),
    HISTORY("မှတ်တမ်း"),
    BACKUP("Backup"),
    SETTINGS("Settings")
}

enum class DiscoveryDateFilter(val label: String) {
    ALL("အားလုံး"),
    TODAY("ယနေ့"),
    THIS_WEEK("၇ ရက်အတွင်း"),
    UPCOMING("လာမည့်ပွဲများ")
}

data class AdminSession(
    val username: String,
    val email: String = username,
    val role: String = "ADMIN",
    val expiresAtEpochMs: Long = 0L,
    val sessionTimeoutMinutes: Int = 30,
    val optionalSyncEndpointUrl: String = ""
)

data class AdminAccountSummary(
    val username: String,
    val role: String = "ADMIN",
    val sessionTimeoutMinutes: Int = 30,
    val optionalSyncEndpointUrl: String = "",
    val createdAt: Long = 0L,
    val lastLoginAt: Long = 0L
)

data class EventSourceConfig(
    val id: String,
    val name: String,
    val platform: EventSourcePlatform = EventSourcePlatform.YOUTUBE,
    val channelOrPageId: String = "",
    val feedOrPageUrl: String = "",
    val keywordsFilter: String = "",
    val active: Boolean = true,
    val lastPolledAt: Long = 0L,
    val lastStatus: String = "READY",
    val lastErrorMessage: String = "",
    val createdAt: Long = 0L
)

data class DiscoveryLogEntry(
    val id: String,
    val sourceId: String,
    val sourceName: String = "",
    val ranAt: Long = 0L,
    val fetchedCount: Int = 0,
    val insertedCount: Int = 0,
    val dedupedCount: Int = 0,
    val status: String = "SUCCESS",
    val errorMessage: String = ""
)

data class EventVerificationAuditEntry(
    val id: String,
    val eventId: String,
    val actionType: String,
    val adminActor: String,
    val previousStatus: String,
    val newStatus: String,
    val note: String = "",
    val verifiedAt: Long = 0L
)

data class AdminDiscoveryResult(
    val sourcesChecked: Int,
    val fetchedTotal: Int,
    val insertedTotal: Int,
    val dedupedTotal: Int,
    val failedSources: Int = 0,
    val logs: List<DiscoveryLogEntry>
)

data class AdminBackupSummary(
    val valid: Boolean,
    val schemaVersion: String = "",
    val exportedAt: Long = 0L,
    val eventCount: Int = 0,
    val sourceCount: Int = 0,
    val logCount: Int = 0,
    val auditCount: Int = 0,
    val errorMessage: String = ""
)

data class AdminEventDraft(
    val id: String? = null,
    val title: String = "",
    val sayadawName: String = "",
    val sayadawPhotoUrl: String = "",
    val categoryName: String = "ဓမ္မသဘင်",
    val eventDateText: String = "",
    val startTimeEpochMs: Long = 0L,
    val endTimeEpochMs: Long = 0L,
    val location: String = "",
    val organizer: String = "",
    val description: String = "",
    val posterUrl: String = "",
    val sourcePlatform: EventSourcePlatform = EventSourcePlatform.YOUTUBE,
    val sourcePageName: String = "",
    val sourceUrl: String = "",
    val liveUrl: String = "",
    val verificationStatus: EventVerificationStatus = EventVerificationStatus.PENDING,
    val lifecycleStatus: EventLifecycleStatus = EventLifecycleStatus.UPCOMING,
    val pinned: Boolean = false
)

