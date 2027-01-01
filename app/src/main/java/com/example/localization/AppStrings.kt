package com.example.localization

import androidx.compose.runtime.staticCompositionLocalOf
import com.example.model.AppLanguage
import com.example.model.CalculationMethod
import com.example.model.KazaPrayerType
import com.example.model.NotificationSoundMode
import com.example.model.PrayerDataSource
import com.example.model.PrayerName
import com.example.ui.theme.ThemeMode
import java.util.Locale

data class AppStrings(
    val language: AppLanguage,
    val appTitle: String,
    val navToday: String,
    val navCalendar: String,
    val navQibla: String,
    val navWorship: String,
    val navExplore: String,
    val nextPrayerLabel: String,
    val currentWindowLabel: String,
    val hoursShort: String,
    val minutesShort: String,
    val secondsShort: String,
    val selectLocationTitle: String,
    val useGpsLocation: String,
    val gpsLocating: String,
    val gpsLocationSuccess: (String) -> String,
    val gpsPermissionDenied: String,
    val gpsUnavailable: String,
    val gpsActiveBadge: String,
    val searchCityPlaceholder: String,
    val turkishProvincesHeader: String,
    val worldCitiesHeader: String,
    val noCityMatch: String,
    val sourceDiyanetApi: String,
    val sourceOfflineAstronomical: String,
    val dailyDuaHeader: String,
    val openWorshipHub: String,
    val shareDua: String,
    val imsakiyeTitle: String,
    val imsakiyeSubtitle: String,
    val jumpToToday: String,
    val dateHeader: String,
    val specialDayRamadan: String,
    val specialDayEid: String,
    val todayBadge: String,
    val qiblaTitle: String,
    val qiblaTabCompass: String,
    val qiblaTabMosques: String,
    val qiblaAngleLabel: String,
    val deviceHeadingLabel: String,
    val qiblaAligned: String,
    val turnRightToQibla: String,
    val turnLeftToQibla: String,
    val calibrateCompassHint: String,
    val compassAccuracyHigh: String,
    val compassAccuracyMedium: String,
    val compassAccuracyLow: String,
    val sensorUnavailableWarning: String,
    val nearbyMosquesTitle: String,
    val nearbyMosquesEmpty: String,
    val expandRadiusCta: String,
    val nearbyMosquesError: String,
    val refreshMosques: String,
    val getDirections: String,
    val distanceMetersFormat: (Int) -> String,
    val distanceKmFormat: (Double) -> String,
    val walkingMinutesFormat: (Int) -> String,
    val mosquesFoundCount: (Int, String) -> String,
    val worshipTitle: String,
    val zikirmatikTab: String,
    val duasTab: String,
    val tapToCount: String,
    val resetCounter: String,
    val undoCountLabel: String,
    val targetLabel: String,
    val roundLabel: String,
    val targetCompletedBadge: String,
    val totalCountLabel: String,
    val freeTarget: String,
    val allCategories: String,
    val searchDuaPlaceholder: String,
    val noDuaMatch: String,
    val clearSearch: String,
    val settingsTitle: String,
    val notificationsSection: String,
    val notificationsPermissionNeeded: String,
    val grantPermission: String,
    val soundModeLabel: String,
    val soundAdhanChime: String,
    val soundGentleTone: String,
    val soundSilent: String,
    val atPrayerTime: String,
    val minutesBefore: (Int) -> String,
    val nextAlertLabel: String,
    val noAlertsEnabled: String,
    val appearanceSection: String,
    val languageLabel: String,
    val themeLabel: String,
    val themeSystem: String,
    val themeLight: String,
    val themeDark: String,
    val calculationMethodLabel: String,
    val calculationMethodDiyanet: String,
    val retry: String,
    val close: String,
    val testNotification: String,
    val testNotificationSent: String,
    val fridayBlessingNote: String,
    val tomorrowLabel: String,
    val offlineFallbackLabel: String,
    val dailyPrayerTimesTitle: String,
    val daylightFormat: (Int, Int) -> String,
    val leftInRoundFormat: (Int) -> String,
    val deleteDhikrLabel: String,
    val favoriteLabel: String,
    val favoritesFilter: String,
    val addCustomDhikrLabel: String,
    val shareLabel: String,
    val shareHadithTitle: String,
    val backLabel: String,
    val deleteLabel: String,
    val previousMonthLabel: String,
    val nextMonthLabel: String,
    val totalMissedPrayersFormat: (Int) -> String,
    val remainingFastingDebtLabel: String,
    val daysUnit: String,
    val completedQadaFastsLabel: String,
    val addSadaqahLabel: String,
    val noteLabel: String,
    val amountLabel: String,
    val sadaqahDefaultNote: String,
    val totalRecordedSadaqahLabel: String,
    val emptySadaqahMessage: String,
    val shareGreetingLabel: String,
    val pinLabel: String,
    val hourlyAnnouncementTitle: String,
    val hourlyAnnouncementSubtitle: String,
    val hourlyAnnouncementTestButton: String,
    val hourlyAnnouncementTestFeedback: String,
    val clockModeSectionTitle: String,
    val clockModeTitle: String,
    val clockModeSubtitle: String,
    val clockModePreviewButton: String,
    val clockModeDisplayLabel: String,
    val clockModeOptionNormal: String,
    val clockModeOptionNextPrayer: String,
    val clockModeThemeLabel: String,
    val clockThemeForest: String,
    val clockThemeAmoled: String,
    val clockThemeDesert: String,
    val clockThemeEmerald: String,
    val clockModeSizeLabel: String,
    val clockSizeSmall: String,
    val clockSizeMedium: String,
    val clockSizeLarge: String,
    val multiSelectHint: String,
    val updatesSectionTitle: String,
    val updatesSubtitle: String,
    val updatesGithubRepoLabel: String,
    val updatesGithubRepoPlaceholder: String,
    val updatesCheckButton: String,
    val updatesChecking: String,
    val updatesUpToDate: String,
    val updatesNoRepoConfigured: String,
    val updatesCheckFailed: String,
    val updatesDialogTitle: String,
    val updatesDialogDownload: String,
    val updatesDialogOpenRelease: String,
    val updatesDialogLater: String,
    val updatesPlayDownloaded: String,
    val updatesPlayRestart: String,
    val updatesSavedRepo: String,
    val saveLabel: String
) {
    fun endingPrayerShort(nextPrayer: PrayerName): String? = when (language) {
        AppLanguage.TR -> when (nextPrayer) {
            PrayerName.GUNES -> "Sabah sonu"
            PrayerName.IKINDI -> "Öğle sonu"
            PrayerName.AKSAM -> "İkindi sonu"
            PrayerName.YATSI -> "Akşam sonu"
            PrayerName.IMSAK -> "Yatsı sonu"
            PrayerName.OGLE -> null
        }
        AppLanguage.EN -> when (nextPrayer) {
            PrayerName.GUNES -> "Fajr ending"
            PrayerName.IKINDI -> "Dhuhr ending"
            PrayerName.AKSAM -> "Asr ending"
            PrayerName.YATSI -> "Maghrib ending"
            PrayerName.IMSAK -> "Isha ending"
            PrayerName.OGLE -> null
        }
    }
    fun prayerName(prayer: PrayerName): String = when (language) {
        AppLanguage.TR -> when (prayer) {
            PrayerName.IMSAK -> "İmsak"
            PrayerName.GUNES -> "Güneş"
            PrayerName.OGLE -> "Öğle"
            PrayerName.IKINDI -> "İkindi"
            PrayerName.AKSAM -> "Akşam"
            PrayerName.YATSI -> "Yatsı"
        }
        AppLanguage.EN -> when (prayer) {
            PrayerName.IMSAK -> "Fajr"
            PrayerName.GUNES -> "Sunrise"
            PrayerName.OGLE -> "Dhuhr"
            PrayerName.IKINDI -> "Asr"
            PrayerName.AKSAM -> "Maghrib"
            PrayerName.YATSI -> "Isha"
        }
    }

    fun kazaPrayerName(prayer: KazaPrayerType): String = when (language) {
        AppLanguage.TR -> when (prayer) {
            KazaPrayerType.FAJR -> "Sabah"
            KazaPrayerType.DHUHR -> "Öğle"
            KazaPrayerType.ASR -> "İkindi"
            KazaPrayerType.MAGHRIB -> "Akşam"
            KazaPrayerType.ISHA -> "Yatsı"
            KazaPrayerType.WITR -> "Vitir"
        }
        AppLanguage.EN -> when (prayer) {
            KazaPrayerType.FAJR -> "Fajr"
            KazaPrayerType.DHUHR -> "Dhuhr"
            KazaPrayerType.ASR -> "Asr"
            KazaPrayerType.MAGHRIB -> "Maghrib"
            KazaPrayerType.ISHA -> "Isha"
            KazaPrayerType.WITR -> "Witr"
        }
    }

    fun shortPrayerHeader(prayer: PrayerName): String = when (language) {
        AppLanguage.TR -> when (prayer) {
            PrayerName.IMSAK -> "İmsak"
            PrayerName.GUNES -> "Güneş"
            PrayerName.OGLE -> "Öğle"
            PrayerName.IKINDI -> "İkindi"
            PrayerName.AKSAM -> "Akşam"
            PrayerName.YATSI -> "Yatsı"
        }
        AppLanguage.EN -> when (prayer) {
            PrayerName.IMSAK -> "Fajr"
            PrayerName.GUNES -> "Sunr."
            PrayerName.OGLE -> "Dhuhr"
            PrayerName.IKINDI -> "Asr"
            PrayerName.AKSAM -> "Magh."
            PrayerName.YATSI -> "Isha"
        }
    }

    fun hijriMonthName(month: Int): String {
        val tr = listOf(
            "Muharrem", "Safer", "Rebiülevvel", "Rebiülahir",
            "Cemaziyelevvel", "Cemaziyelahir", "Recep", "Şaban",
            "Ramazan", "Şevval", "Zilkade", "Zilhicce"
        )
        val en = listOf(
            "Muharram", "Safar", "Rabi' al-Awwal", "Rabi' al-Thani",
            "Jumada al-Ula", "Jumada al-Akhirah", "Rajab", "Sha'ban",
            "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah"
        )
        val idx = (month - 1).coerceIn(0, 11)
        return if (language == AppLanguage.TR) tr[idx] else en[idx]
    }

    fun shortHijriMonthName(month: Int): String {
        val tr = listOf(
            "Muh", "Saf", "R.Ev", "R.Ah",
            "C.Ev", "C.Ah", "Rec", "Şab",
            "Ram", "Şev", "Z.Ka", "Z.Hi"
        )
        val en = listOf(
            "Muh", "Saf", "Rab.I", "Rab.II",
            "Jum.I", "Jum.II", "Raj", "Sha",
            "Ram", "Shaw", "D.Qid", "D.Hij"
        )
        val idx = (month - 1).coerceIn(0, 11)
        return if (language == AppLanguage.TR) tr[idx] else en[idx]
    }

    fun gregorianMonthName(month: Int): String {
        val tr = listOf(
            "Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran",
            "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık"
        )
        val en = listOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
        )
        val idx = (month - 1).coerceIn(0, 11)
        return if (language == AppLanguage.TR) tr[idx] else en[idx]
    }

    fun weekdayShort(weekdayIndex: Int): String {
        val tr = listOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz")
        val en = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        val idx = (weekdayIndex - 1).coerceIn(0, 6)
        return if (language == AppLanguage.TR) tr[idx] else en[idx]
    }

    fun weekdayFull(weekdayIndex: Int): String {
        val tr = listOf("Pazartesi", "Salı", "Çarşamba", "Perşembe", "Cuma", "Cumartesi", "Pazar")
        val en = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
        val idx = (weekdayIndex - 1).coerceIn(0, 6)
        return if (language == AppLanguage.TR) tr[idx] else en[idx]
    }

    fun sourceLabel(source: PrayerDataSource): String = when (source) {
        PrayerDataSource.ALADHAN_API -> sourceDiyanetApi
        PrayerDataSource.ASTRONOMICAL_OFFLINE -> sourceOfflineAstronomical
    }

    fun sourceLabel(source: PrayerDataSource, method: CalculationMethod): String = when (source) {
        PrayerDataSource.ALADHAN_API -> calculationMethodShort(method)
        PrayerDataSource.ASTRONOMICAL_OFFLINE -> "$sourceOfflineAstronomical (${calculationMethodChip(method)})"
    }

    fun calculationMethodChip(method: CalculationMethod): String = when (method) {
        CalculationMethod.DIYANET -> "Diyanet"
        CalculationMethod.MWL -> "MWL"
        CalculationMethod.ISNA -> "ISNA"
        CalculationMethod.EGYPT -> if (language == AppLanguage.TR) "Mısır" else "Egypt"
        CalculationMethod.UMM_AL_QURA -> if (language == AppLanguage.TR) "Ümmü'l-Kura" else "Umm al-Qura"
        CalculationMethod.KARACHI -> if (language == AppLanguage.TR) "Karaçi" else "Karachi"
    }

    fun calculationMethodShort(method: CalculationMethod): String = when (method) {
        CalculationMethod.DIYANET -> sourceDiyanetApi
        CalculationMethod.MWL -> if (language == AppLanguage.TR) "MWL (Metot 3)" else "MWL (Method 3)"
        CalculationMethod.ISNA -> if (language == AppLanguage.TR) "ISNA (Metot 2)" else "ISNA (Method 2)"
        CalculationMethod.EGYPT -> if (language == AppLanguage.TR) "Mısır (Metot 5)" else "Egypt (Method 5)"
        CalculationMethod.UMM_AL_QURA -> if (language == AppLanguage.TR) "Ümmü'l-Kura (Metot 4)" else "Umm al-Qura (Method 4)"
        CalculationMethod.KARACHI -> if (language == AppLanguage.TR) "Karaçi (Metot 1)" else "Karachi (Method 1)"
    }

    fun calculationMethodFull(method: CalculationMethod): String = when (method) {
        CalculationMethod.DIYANET -> calculationMethodDiyanet
        CalculationMethod.MWL -> if (language == AppLanguage.TR) "Müslüman Dünya Birliği (MWL · 18° / 17°)" else "Muslim World League (MWL · 18° / 17°)"
        CalculationMethod.ISNA -> if (language == AppLanguage.TR) "Kuzey Amerika İslam Topluluğu (ISNA · 15° / 15°)" else "Islamic Society of North America (ISNA · 15° / 15°)"
        CalculationMethod.EGYPT -> if (language == AppLanguage.TR) "Mısır Genel Fetva Otoritesi (19.5° / 17.5°)" else "Egyptian General Authority of Survey (19.5° / 17.5°)"
        CalculationMethod.UMM_AL_QURA -> if (language == AppLanguage.TR) "Ümmü'l-Kura Üniversitesi, Mekke (18.5° / 90 dk)" else "Umm al-Qura University, Makkah (18.5° / 90 min)"
        CalculationMethod.KARACHI -> if (language == AppLanguage.TR) "Karaçi İslam Bilimleri Üniversitesi (18° / 18°)" else "University of Islamic Sciences, Karachi (18° / 18°)"
    }

    fun soundModeName(mode: NotificationSoundMode): String = when (mode) {
        NotificationSoundMode.ADHAN_CHIME -> soundAdhanChime
        NotificationSoundMode.GENTLE_TONE -> soundGentleTone
        NotificationSoundMode.SILENT -> soundSilent
    }

    fun themeName(mode: ThemeMode): String = when (mode) {
        ThemeMode.SYSTEM -> themeSystem
        ThemeMode.LIGHT -> themeLight
        ThemeMode.DARK -> themeDark
    }

    fun cardinalDirection(degrees: Double): String {
        val normalized = ((degrees % 360.0) + 360.0) % 360.0
        val tr = listOf("K", "KD", "D", "GD", "G", "GB", "B", "KB")
        val en = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        val idx = (((normalized + 22.5) / 45.0).toInt()) % 8
        return if (language == AppLanguage.TR) tr[idx] else en[idx]
    }
}

val TurkishStrings = AppStrings(
    language = AppLanguage.TR,
    appTitle = "Vakit",
    navToday = "Bugün",
    navCalendar = "İmsakiye",
    navQibla = "Kıble",
    navWorship = "İbadet",
    navExplore = "Keşfet",
    nextPrayerLabel = "Sıradaki Vakit",
    currentWindowLabel = "Şu Anki Vakit",
    hoursShort = "sa",
    minutesShort = "dk",
    secondsShort = "sn",
    selectLocationTitle = "Konum Seçin",
    useGpsLocation = "GPS ile Konumumu Bul",
    gpsLocating = "Konum alınıyor...",
    gpsLocationSuccess = { city -> "Konum güncellendi: $city" },
    gpsPermissionDenied = "Konum izni verilmedi. Listeden il veya şehir seçebilirsiniz.",
    gpsUnavailable = "GPS sinyali alınamadı. Lütfen konum servislerini açın veya şehir seçin.",
    gpsActiveBadge = "GPS",
    searchCityPlaceholder = "İl veya şehir ara...",
    turkishProvincesHeader = "Türkiye İlleri",
    worldCitiesHeader = "Dünya Şehirleri",
    noCityMatch = "Aramanızla eşleşen şehir bulunamadı.",
    sourceDiyanetApi = "Diyanet (Metot 13)",
    sourceOfflineAstronomical = "Çevrimdışı Hesaplama",
    dailyDuaHeader = "Günün Duası",
    openWorshipHub = "Zikirmatik ve Dualara Git",
    shareDua = "Duayı Paylaş",
    imsakiyeTitle = "Aylık İmsakiye",
    imsakiyeSubtitle = "Hicri ve Miladi Vakit Çizelgesi",
    jumpToToday = "Bugüne Dön",
    dateHeader = "Tarih",
    specialDayRamadan = "Ramazan",
    specialDayEid = "Bayram",
    todayBadge = "Bugün",
    qiblaTitle = "Kıble & Camiler",
    qiblaTabCompass = "Kıble Pusulası",
    qiblaTabMosques = "Yakın Camiler",
    qiblaAngleLabel = "Kıble Açısı",
    deviceHeadingLabel = "Cihaz Yönü",
    qiblaAligned = "Kıbleye Hizalandınız",
    turnRightToQibla = "Sağa dönün",
    turnLeftToQibla = "Sola dönün",
    calibrateCompassHint = "Hassas ölçüm için telefonu yatay tutun ve 8 çizerek kalibre edin.",
    compassAccuracyHigh = "Yüksek Hassasiyet",
    compassAccuracyMedium = "Orta Hassasiyet",
    compassAccuracyLow = "Kalibrasyon Önerilir (8 Çizin)",
    sensorUnavailableWarning = "Bu cihazda manyetik pusula sensörü bulunamadı. Kabe açısını derece referansına göre kullanabilirsiniz.",
    nearbyMosquesTitle = "Çevredeki Camiler",
    nearbyMosquesEmpty = "Bu yarıçap içinde kayıtlı cami bulunamadı.",
    expandRadiusCta = "Arama Yarıçapını 7 km Yap",
    nearbyMosquesError = "Camiler yüklenirken bağlantı hatası oluştu.",
    refreshMosques = "Yenile",
    getDirections = "Yol Tarifi",
    distanceMetersFormat = { "$it m" },
    distanceKmFormat = { String.format(trSearchLocale, "%.1f km", it) },
    walkingMinutesFormat = { "~$it dk yürüyüş" },
    mosquesFoundCount = { count, radius -> "$count cami bulundu ($radius)" },
    worshipTitle = "İbadet Köşesi",
    zikirmatikTab = "Zikirmatik",
    duasTab = "Günlük Dualar",
    tapToCount = "Dokun ve Say",
    resetCounter = "Sıfırla",
    undoCountLabel = "-1 Geri",
    targetLabel = "Hedef",
    roundLabel = "Tur",
    targetCompletedBadge = "Hedef Tamamlandı",
    totalCountLabel = "Toplam",
    freeTarget = "Serbest",
    allCategories = "Tümü",
    searchDuaPlaceholder = "Dua veya konu ara...",
    noDuaMatch = "Aramanızla eşleşen dua bulunamadı.",
    clearSearch = "Aramayı Temizle",
    settingsTitle = "Ayarlar & Bildirimler",
    notificationsSection = "Vakit Bildirimleri",
    notificationsPermissionNeeded = "Vakit uyarılarını alabilmek için bildirim izni gereklidir.",
    grantPermission = "İzin Ver",
    soundModeLabel = "Uyarı Sesi",
    soundAdhanChime = "Ezan Tonu",
    soundGentleTone = "Nazik Uyarı",
    soundSilent = "Sessiz",
    atPrayerTime = "Tam vaktinde",
    minutesBefore = { "$it dk önce" },
    nextAlertLabel = "Sıradaki Uyarı",
    noAlertsEnabled = "Tüm vakit uyarıları kapalı",
    appearanceSection = "Görünüm ve Dil",
    languageLabel = "Uygulama Dili",
    themeLabel = "Tema",
    themeSystem = "Sistem",
    themeLight = "Açık",
    themeDark = "Koyu",
    calculationMethodLabel = "Hesaplama Yöntemi",
    calculationMethodDiyanet = "Diyanet İşleri Başkanlığı (Metot 13)",
    retry = "Yeniden Dene",
    close = "Kapat",
    testNotification = "Örnek Bildirim Gönder",
    testNotificationSent = "Örnek vakit bildirimi gönderildi.",
    fridayBlessingNote = "Hayırlı Cumalar",
    tomorrowLabel = "Yarın",
    offlineFallbackLabel = "Çevrimdışı yedek",
    dailyPrayerTimesTitle = "Günün Vakitleri",
    daylightFormat = { h, m -> "Gündüz: ${h}s ${m}dk" },
    leftInRoundFormat = { "Kalan: $it" },
    deleteDhikrLabel = "Zikri Sil",
    favoriteLabel = "Favori",
    favoritesFilter = "Favoriler",
    addCustomDhikrLabel = "Özel Zikir Ekle",
    shareLabel = "Paylaş",
    shareHadithTitle = "Hadisi Paylaş",
    backLabel = "Geri",
    deleteLabel = "Sil",
    previousMonthLabel = "Önceki ay",
    nextMonthLabel = "Sonraki ay",
    totalMissedPrayersFormat = { "Toplam Kaza Borcu: $it vakit" },
    remainingFastingDebtLabel = "Tutulacak Oruç Borcu",
    daysUnit = "gün",
    completedQadaFastsLabel = "Tamamlanan Kaza Oruçları",
    addSadaqahLabel = "Sadaka Ekle",
    noteLabel = "Açıklama",
    amountLabel = "Tutar",
    sadaqahDefaultNote = "Sadaka",
    totalRecordedSadaqahLabel = "Toplam Sadaka Kaydı",
    emptySadaqahMessage = "Henüz kayıtlı bir sadaka yok. Yukarıdaki alanlardan ilk kaydınızı ekleyebilirsiniz.",
    shareGreetingLabel = "Tebrik Mesajını Paylaş",
    pinLabel = "Ekle",
    hourlyAnnouncementTitle = "Saat Başı Sesli Saat",
    hourlyAnnouncementSubtitle = "09:00–00:00 arası her saat başında saati Türkçe sesli okur.",
    hourlyAnnouncementTestButton = "Şimdi Dinle",
    hourlyAnnouncementTestFeedback = "Şu anki saat seslendiriliyor.",
    clockModeSectionTitle = "Saat Modu",
    clockModeTitle = "Yatay Flip Clock (AOD)",
    clockModeSubtitle = "Ana ekrandayken telefon yan yatırıldığında ekranı açık tutup Flip Clock gösterir.",
    clockModePreviewButton = "Önizle",
    clockModeDisplayLabel = "Saat Görünümü",
    clockModeOptionNormal = "Normal Saat",
    clockModeOptionNextPrayer = "Sıradaki Vakit",
    clockModeThemeLabel = "Arka Plan Teması",
    clockThemeForest = "Mistik Orman",
    clockThemeAmoled = "AMOLED Siyah",
    clockThemeDesert = "Çöl Akşamı",
    clockThemeEmerald = "Zümrüt Gece",
    clockModeSizeLabel = "Saat Boyutu",
    clockSizeSmall = "Küçük",
    clockSizeMedium = "Orta",
    clockSizeLarge = "Büyük",
    multiSelectHint = "Birden fazla seçenek işaretleyebilirsiniz",
    updatesSectionTitle = "Uygulama Güncelleme",
    updatesSubtitle = "Açılışta önce Google Play Store, yoksa GitHub sürümü kontrol edilir.",
    updatesGithubRepoLabel = "GitHub deposu (kullanıcı/depo)",
    updatesGithubRepoPlaceholder = "ornek/vakit-android",
    updatesCheckButton = "Güncellemeleri Kontrol Et",
    updatesChecking = "Kontrol ediliyor…",
    updatesUpToDate = "Uygulama güncel.",
    updatesNoRepoConfigured = "Google Play'de güncelleme yok. GitHub kontrolü için depo adını girin.",
    updatesCheckFailed = "Güncelleme kontrol edilemedi.",
    updatesDialogTitle = "Yeni Sürüm Mevcut",
    updatesDialogDownload = "APK İndir",
    updatesDialogOpenRelease = "Sürümü Aç",
    updatesDialogLater = "Daha Sonra",
    updatesPlayDownloaded = "Google Play güncellemesi indirildi.",
    updatesPlayRestart = "Yeniden Başlat",
    updatesSavedRepo = "GitHub deposu kaydedildi.",
    saveLabel = "Kaydet"
)

val EnglishStrings = AppStrings(
    language = AppLanguage.EN,
    appTitle = "Vakit",
    navToday = "Today",
    navCalendar = "Calendar",
    navQibla = "Qibla",
    navWorship = "Worship",
    navExplore = "Explore",
    nextPrayerLabel = "Next Prayer",
    currentWindowLabel = "Current",
    hoursShort = "h",
    minutesShort = "m",
    secondsShort = "s",
    selectLocationTitle = "Select Location",
    useGpsLocation = "Use Current GPS Location",
    gpsLocating = "Locating...",
    gpsLocationSuccess = { city -> "Location updated: $city" },
    gpsPermissionDenied = "Location permission denied. You can choose a city manually.",
    gpsUnavailable = "Could not obtain GPS fix. Check location services or select a city.",
    gpsActiveBadge = "GPS",
    searchCityPlaceholder = "Search province or city...",
    turkishProvincesHeader = "Türkiye Provinces",
    worldCitiesHeader = "World Cities",
    noCityMatch = "No matching city found.",
    sourceDiyanetApi = "Diyanet (Method 13)",
    sourceOfflineAstronomical = "Offline Calculation",
    dailyDuaHeader = "Dua of the Day",
    openWorshipHub = "Open Tasbih & Duas",
    shareDua = "Share Dua",
    imsakiyeTitle = "Monthly Schedule",
    imsakiyeSubtitle = "Hijri & Gregorian Prayer Times",
    jumpToToday = "Today",
    dateHeader = "Date",
    specialDayRamadan = "Ramadan",
    specialDayEid = "Eid",
    todayBadge = "Today",
    qiblaTitle = "Qibla & Mosques",
    qiblaTabCompass = "Qibla Compass",
    qiblaTabMosques = "Nearby Mosques",
    qiblaAngleLabel = "Qibla Bearing",
    deviceHeadingLabel = "Device Heading",
    qiblaAligned = "Facing the Qibla",
    turnRightToQibla = "Turn right",
    turnLeftToQibla = "Turn left",
    calibrateCompassHint = "Hold your phone flat and move in a figure-8 to calibrate the compass.",
    compassAccuracyHigh = "High Accuracy",
    compassAccuracyMedium = "Medium Accuracy",
    compassAccuracyLow = "Calibration Recommended (Figure-8)",
    sensorUnavailableWarning = "No magnetic compass sensor detected on this device. Use the bearing angle reference above.",
    nearbyMosquesTitle = "Nearby Mosques",
    nearbyMosquesEmpty = "No mosques found within this radius.",
    expandRadiusCta = "Expand Search to 7 km",
    nearbyMosquesError = "Could not load nearby mosques. Check your connection.",
    refreshMosques = "Refresh",
    getDirections = "Directions",
    distanceMetersFormat = { "$it m" },
    distanceKmFormat = { String.format(Locale.US, "%.1f km", it) },
    walkingMinutesFormat = { "~$it min walk" },
    mosquesFoundCount = { count, radius -> "$count mosques ($radius)" },
    worshipTitle = "Worship Space",
    zikirmatikTab = "Tasbih",
    duasTab = "Daily Duas",
    tapToCount = "Tap to Count",
    resetCounter = "Reset",
    undoCountLabel = "-1 Undo",
    targetLabel = "Target",
    roundLabel = "Rounds",
    targetCompletedBadge = "Target Reached",
    totalCountLabel = "Total",
    freeTarget = "Free",
    allCategories = "All",
    searchDuaPlaceholder = "Search dua or topic...",
    noDuaMatch = "No matching dua found.",
    clearSearch = "Clear Search",
    settingsTitle = "Settings & Alerts",
    notificationsSection = "Prayer Notifications",
    notificationsPermissionNeeded = "Notification permission is required to receive prayer time alerts.",
    grantPermission = "Allow",
    soundModeLabel = "Alert Sound",
    soundAdhanChime = "Adhan Chime",
    soundGentleTone = "Gentle Tone",
    soundSilent = "Silent",
    atPrayerTime = "At prayer time",
    minutesBefore = { "$it min before" },
    nextAlertLabel = "Next Alert",
    noAlertsEnabled = "All prayer alerts disabled",
    appearanceSection = "Appearance & Language",
    languageLabel = "App Language",
    themeLabel = "Theme",
    themeSystem = "System",
    themeLight = "Light",
    themeDark = "Dark",
    calculationMethodLabel = "Calculation Method",
    calculationMethodDiyanet = "Diyanet İşleri Başkanlığı (Method 13)",
    retry = "Retry",
    close = "Close",
    testNotification = "Send Test Alert",
    testNotificationSent = "Test prayer notification sent.",
    fridayBlessingNote = "Blessed Friday",
    tomorrowLabel = "Tomorrow",
    offlineFallbackLabel = "Offline fallback",
    dailyPrayerTimesTitle = "Daily Prayer Times",
    daylightFormat = { h, m -> "Daylight: ${h}h ${m}m" },
    leftInRoundFormat = { "Left: $it" },
    deleteDhikrLabel = "Delete Dhikr",
    favoriteLabel = "Favorite",
    favoritesFilter = "Favorites",
    addCustomDhikrLabel = "Add Custom Dhikr",
    shareLabel = "Share",
    shareHadithTitle = "Share Hadith",
    backLabel = "Back",
    deleteLabel = "Delete",
    previousMonthLabel = "Previous month",
    nextMonthLabel = "Next month",
    totalMissedPrayersFormat = { "Total Missed Prayers: $it" },
    remainingFastingDebtLabel = "Remaining Fasting Debt",
    daysUnit = "days",
    completedQadaFastsLabel = "Completed Qada Fasts",
    addSadaqahLabel = "Add Sadaqah",
    noteLabel = "Note",
    amountLabel = "Amount",
    sadaqahDefaultNote = "Sadaqah",
    totalRecordedSadaqahLabel = "Total Recorded Sadaqah",
    emptySadaqahMessage = "No sadaqah entries yet. Record your first charity entry above.",
    shareGreetingLabel = "Share Greeting",
    pinLabel = "Pin",
    hourlyAnnouncementTitle = "Hourly Spoken Time",
    hourlyAnnouncementSubtitle = "Reads the time out loud in English every hour from 9:00 AM to midnight.",
    hourlyAnnouncementTestButton = "Test Voice",
    hourlyAnnouncementTestFeedback = "Speaking the current time.",
    clockModeSectionTitle = "Clock Mode",
    clockModeTitle = "Landscape Flip Clock (AOD)",
    clockModeSubtitle = "Shows a Flip Clock and keeps the screen awake when rotated sideways on the Today screen.",
    clockModePreviewButton = "Preview",
    clockModeDisplayLabel = "Clock Display",
    clockModeOptionNormal = "Normal Clock",
    clockModeOptionNextPrayer = "Next Prayer",
    clockModeThemeLabel = "Background Theme",
    clockThemeForest = "Mystic Forest",
    clockThemeAmoled = "AMOLED Black",
    clockThemeDesert = "Desert Dusk",
    clockThemeEmerald = "Emerald Night",
    clockModeSizeLabel = "Clock Size",
    clockSizeSmall = "Small",
    clockSizeMedium = "Medium",
    clockSizeLarge = "Large",
    multiSelectHint = "You can select multiple reminders",
    updatesSectionTitle = "App Updates",
    updatesSubtitle = "Checks Google Play Store first on launch, then falls back to GitHub releases.",
    updatesGithubRepoLabel = "GitHub repository (owner/repo)",
    updatesGithubRepoPlaceholder = "owner/vakit-android",
    updatesCheckButton = "Check for Updates",
    updatesChecking = "Checking…",
    updatesUpToDate = "Your app is up to date.",
    updatesNoRepoConfigured = "No Play Store update found. Add a GitHub repo to check releases.",
    updatesCheckFailed = "Could not check for updates.",
    updatesDialogTitle = "Update Available",
    updatesDialogDownload = "Download APK",
    updatesDialogOpenRelease = "Open Release",
    updatesDialogLater = "Later",
    updatesPlayDownloaded = "Google Play update downloaded.",
    updatesPlayRestart = "Restart",
    updatesSavedRepo = "GitHub repository saved.",
    saveLabel = "Save"
)

fun stringsFor(language: AppLanguage): AppStrings =
    if (language == AppLanguage.TR) TurkishStrings else EnglishStrings

private val trSearchLocale: Locale = Locale.forLanguageTag("tr-TR")

fun String.normalizeTurkishSearch(): String =
    this.trim()
        .lowercase(trSearchLocale)
        .replace('ı', 'i')
        .replace('ş', 's')
        .replace('ğ', 'g')
        .replace('ü', 'u')
        .replace('ö', 'o')
        .replace('ç', 'c')
        .replace('â', 'a')
        .replace('î', 'i')
        .replace('û', 'u')

val LocalAppStrings = staticCompositionLocalOf { TurkishStrings }
