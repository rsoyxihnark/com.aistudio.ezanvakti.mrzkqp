package com.example.domain

import java.time.LocalDate

data class EsmaName(
    val number: Int,
    val arabic: String,
    val nameTr: String,
    val meaningTr: String,
    val nameEn: String,
    val meaningEn: String
)

data class HadithItem(
    val id: String,
    val collection: String,
    val arabic: String,
    val textTr: String,
    val textEn: String,
    val narrator: String,
    val reference: String
)

data class SurahItem(
    val id: String,
    val titleTr: String,
    val titleEn: String,
    val revelationOrder: Int,
    val surahNumber: Int,
    val verseCount: Int,
    val arabic: String,
    val transliteration: String,
    val meaningTr: String,
    val meaningEn: String,
    val excerptRangeLabelTr: String? = null,
    val excerptRangeLabelEn: String? = null,
    val fullReadUrl: String? = null
)

data class FarzGroup(
    val titleTr: String,
    val titleEn: String,
    val itemsTr: List<String>,
    val itemsEn: List<String>
)

data class PrayerRakatInfo(
    val nameTr: String,
    val nameEn: String,
    val breakdownTr: String,
    val breakdownEn: String,
    val totalRakats: Int
)

data class ReligiousDayEvent(
    val id: String,
    val titleTr: String,
    val titleEn: String,
    val hijriLabel: String,
    val gregorianDateText: String,
    val daysRemaining: Int
)

data class SeerahMilestone(
    val titleTr: String,
    val titleEn: String,
    val periodLabel: String,
    val summaryTr: String,
    val summaryEn: String
)

object IslamicContentCatalog {

    val hadiths: List<HadithItem> = listOf(
        HadithItem(
            id = "h1",
            collection = "Tirmizi",
            arabic = "أَكْمَلُ الْمُؤْمِنِينَ إِيمَانًا أَحْسَنُهُمْ خُلُقًا",
            textTr = "Müminlerin iman bakımından en mükemmeli, ahlakça en güzel olanıdır.",
            textEn = "The most complete of the believers in faith are those with the best character.",
            narrator = "Hz. Ebu Hureyre (r.a.)",
            reference = "Tirmizi, Rada 11 · Ebu Davud, Sünnet 15"
        ),
        HadithItem(
            id = "h2",
            collection = "Buhari",
            arabic = "إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ",
            textTr = "Ameller niyetlere göredir. Herkes için ancak niyet ettiği şey vardır.",
            textEn = "Actions are judged by intentions, and every person will have what they intended.",
            narrator = "Hz. Ömer (r.a.)",
            reference = "Buhari, Bed'ül-Vahy 1 · Müslim, İmâre 155"
        ),
        HadithItem(
            id = "h3",
            collection = "Müslim",
            arabic = "الطُّهُورُ شَطْرُ الإِيمَانِ",
            textTr = "Temizlik imanın yarısıdır. Elhamdülillah mizanı doldurur.",
            textEn = "Cleanliness is half of faith, and Alhamdulillah fills the scale.",
            narrator = "Hz. Ebu Malik el-Eş'ari (r.a.)",
            reference = "Müslim, Tahâret 1"
        ),
        HadithItem(
            id = "h4",
            collection = "Buhari",
            arabic = "خَيْرُكُمْ مَنْ تَعَلَّمَ الْقُرْآنَ وَعَلَّمَهُ",
            textTr = "Sizin en hayırlınız Kur'an'ı öğrenen ve öğretendir.",
            textEn = "The best among you are those who learn the Quran and teach it.",
            narrator = "Hz. Osman (r.a.)",
            reference = "Buhari, Fedâilü'l-Kur'an 21"
        ),
        HadithItem(
            id = "h5",
            collection = "Tirmizi",
            arabic = "تَبَسُّمُكَ فِي وَجْهِ أَخِيكَ لَكَ صَدَقَةٌ",
            textTr = "Kardeşinin yüzüne gülümsemen senin için bir sadakadır.",
            textEn = "Smiling in the face of your brother is charity for you.",
            narrator = "Hz. Ebu Zer (r.a.)",
            reference = "Tirmizi, Birr 36"
        ),
        HadithItem(
            id = "h6",
            collection = "Müslim",
            arabic = "أَحَبُّ الأَعْمَالِ إِلَى اللَّهِ أَدْوَمُهَا وَإِنْ قَلَّ",
            textTr = "Allah'a en sevimli olan amel, az da olsa devamlı olanıdır.",
            textEn = "The most beloved deeds to Allah are those done consistently, even if small.",
            narrator = "Hz. Aişe (r.anha)",
            reference = "Buhari, Rikak 18 · Müslim, Salâtü'l-Müsâfirîn 218"
        ),
        HadithItem(
            id = "h7",
            collection = "Ebu Davud",
            arabic = "مَنْ سَلَكَ طَرِيقًا يَلْتَمِسُ فِيهِ عِلْمًا سَهَّلَ اللَّهُ لَهُ طَرِيقًا إِلَى الْجَنَّةِ",
            textTr = "Kim ilim öğrenmek için bir yola koyulursa Allah ona cennete giden yolu kolaylaştırır.",
            textEn = "Whoever walks a path in pursuit of knowledge, Allah makes easy for them a path to Paradise.",
            narrator = "Hz. Ebu Hureyre (r.a.)",
            reference = "Ebu Davud, İlim 1 · Müslim, Zikir 39"
        ),
        HadithItem(
            id = "h8",
            collection = "Buhari",
            arabic = "لَا يُؤْمِنُ أَحَدُكُمْ حَتَّى يُحِبَّ لأَخِيهِ مَا يُحِبُّ لِنَفْسِهِ",
            textTr = "Sizden biriniz kendisi için istediğini mümin kardeşi için de istemedikçe kamil iman etmiş olmaz.",
            textEn = "None of you truly believes until he loves for his brother what he loves for himself.",
            narrator = "Hz. Enes b. Malik (r.a.)",
            reference = "Buhari, İman 7 · Müslim, İman 71"
        ),
        HadithItem(
            id = "h9",
            collection = "Müslim",
            arabic = "عَجَبًا لِأَمْرِ الْمُؤْمِنِ إِنَّ أَمْرَهُ كُلَّهُ خَيْرٌ",
            textTr = "Sabır ve şükür müminin her halini hayra çevirir.",
            textEn = "Every affair of the believer is good: in ease they give thanks, in hardship they are patient.",
            narrator = "Hz. Suheyb (r.a.)",
            reference = "Müslim, Zühd 64"
        ),
        HadithItem(
            id = "h10",
            collection = "Tirmizi",
            arabic = "اِتَّقِ اللَّهَ حَيْثُمَا كُنْتَ وَأَتْبِعِ السَّيِّئَةَ الْحَسَنَةَ تَمْحُهَا",
            textTr = "Nerede olursan ol Allah'tan sakın. Kötülüğün ardından hemen bir iyilik yap ki onu silsin.",
            textEn = "Fear Allah wherever you are, and follow a bad deed with a good deed to erase it.",
            narrator = "Hz. Muaz b. Cebel (r.a.)",
            reference = "Tirmizi, Birr 55"
        )
    )

    fun dailyHadith(dayOfYear: Int): HadithItem =
        hadiths[dayOfYear.coerceAtLeast(0) % hadiths.size]

    val shortSurahs: List<SurahItem> = listOf(
        SurahItem(
            id = "fatiha",
            titleTr = "Fâtiha Suresi",
            titleEn = "Surah Al-Fatiha",
            revelationOrder = 5,
            surahNumber = 1,
            verseCount = 7,
            arabic = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ ۝ الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ ۝ الرَّحْمَٰنِ الرَّحِيمِ ۝ مَالِكِ يَوْمِ الدِّينِ ۝ إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ ۝ اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ ۝ صِرَاطَ الَّذِينَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ الْمَغْضُوبِ عَلَيْهِمْ وَلَا الضَّالِّينَ",
            transliteration = "Bismillâhi'r-rahmâni'r-rahîm. Elhamdü lillâhi rabbi'l-âlemîn. Er-rahmâni'r-rahîm. Mâliki yevmi'd-dîn. İyyâke na'büdü ve iyyâke nestaîn. İhdina's-sırâta'l-müstakîm. Sırâta'l-lezîne en'amte aleyhim ğayri'l-mağdûbi aleyhim ve le'd-dâllîn.",
            meaningTr = "Rahmân ve Rahîm olan Allah'ın adıyla. Hamd, âlemlerin Rabbi Allah'a mahsustur. O Rahmân ve Rahîm'dir. Din gününün sahibidir. Yalnız Sana kulluk eder, yalnız Senden yardım dileriz. Bizi doğru yola ilet; kendilerine nimet verdiklerinin yoluna, gazaba uğramışların ve sapmışların yoluna değil.",
            meaningEn = "In the name of Allah, the Entirely Merciful, the Especially Merciful. All praise is due to Allah, Lord of the worlds. The Entirely Merciful, the Especially Merciful, Sovereign of the Day of Recompense. You alone we worship and You alone we ask for help. Guide us to the straight path — the path of those upon whom You have bestowed favor, not of those who have evoked anger or of those who are astray."
        ),
        SurahItem(
            id = "insirah",
            titleTr = "İnşirâh Suresi",
            titleEn = "Surah Al-Inshirah",
            revelationOrder = 12,
            surahNumber = 94,
            verseCount = 8,
            arabic = "أَلَمْ نَشْرَحْ لَكَ صَدْرَكَ ۝ وَوَضَعْنَا عَنْكَ وِزْرَكَ ۝ الَّذِي أَنْقَضَ ظَهْرَكَ ۝ وَرَفَعْنَا لَكَ ذِكْرَكَ ۝ فَإِنَّ مَعَ الْعُسْرِ يُسْرًا ۝ إِنَّ مَعَ الْعُسْرِ يُسْرًا ۝ فَإِذَا فَرَغْتَ فَانْصَبْ ۝ وَإِلَىٰ رَبِّكَ فَارْغَبْ",
            transliteration = "Elem neşrah leke sadrak. Ve vada'nâ anke vizrak. Ellezî enkada zahrak. Ve rafa'nâ leke zikrak. Fe-inne mea'l-usri yüsrâ. İnne mea'l-usri yüsrâ. Fe-izâ ferağte fensab. Ve ilâ rabbike ferğab.",
            meaningTr = "Senin göğsünü açıp genişletmedik mi? Yükünü senden indirmedik mi? O yük ki belini bükmüştü. Senin şanını yüceltmedik mi? Şüphesiz zorlukla beraber bir kolaylık vardır. Gerçekten zorlukla beraber bir kolaylık vardır. Öyleyse bir işi bitirdiğinde diğerine koyul ve yalnız Rabbine yönel.",
            meaningEn = "Did We not expand for you your breast? And We removed from you your burden which had weighed upon your back, and raised high for you your repute. For indeed, with hardship will be ease. Indeed, with hardship will be ease. So when you have finished, then stand up for worship, and to your Lord direct your longing."
        ),
        SurahItem(
            id = "asr",
            titleTr = "Asr Suresi",
            titleEn = "Surah Al-Asr",
            revelationOrder = 13,
            surahNumber = 103,
            verseCount = 3,
            arabic = "وَالْعَصْرِ ۝ إِنَّ الْإِنْسَانَ لَفِي خُسْرٍ ۝ إِلَّا الَّذِينَ آمَنُوا وَعَمِلُوا الصَّالِحَاتِ وَتَوَاصَوْا بِالْحَقِّ وَتَوَاصَوْا بِالصَّبْرِ",
            transliteration = "Ve'l-asr. İnne'l-insâne le-fî husr. İlle'l-lezîne âmenû ve amilü's-sâlihâti ve tevâsav bi'l-hakkı ve tevâsav bi's-sabr.",
            meaningTr = "Asra yemin olsun ki insan mutlaka ziyandadır. Ancak iman edenler, salih amel işleyenler, birbirlerine hakkı ve sabrı tavsiye edenler müstesna.",
            meaningEn = "By time, indeed mankind is in loss, except for those who believe, do righteous deeds, and advise each other to truth and to patience."
        ),
        SurahItem(
            id = "kevser",
            titleTr = "Kevser Suresi",
            titleEn = "Surah Al-Kawthar",
            revelationOrder = 15,
            surahNumber = 108,
            verseCount = 3,
            arabic = "إِنَّا أَعْطَيْنَاكَ الْكَوْثَرَ ۝ فَصَلِّ لِرَبِّكَ وَانْحَرْ ۝ إِنَّ شَانِئَكَ هُوَ الْأَبْتَرُ",
            transliteration = "İnnâ a'taynâke'l-kevser. Fe-salli li-rabbike venhar. İnne şânieke hüve'l-ebter.",
            meaningTr = "Şüphesiz biz sana Kevser'i verdik. Öyleyse Rabbin için namaz kıl ve kurban kes. Doğrusu sana buğzeden, soyu kesik olanın ta kendisidir.",
            meaningEn = "Indeed, We have granted you Al-Kawthar. So pray to your Lord and sacrifice. Indeed, your enemy is the one cut off."
        ),
        SurahItem(
            id = "kafirun",
            titleTr = "Kâfirûn Suresi",
            titleEn = "Surah Al-Kafirun",
            revelationOrder = 18,
            surahNumber = 109,
            verseCount = 6,
            arabic = "قُلْ يَا أَيُّهَا الْكَافِرُونَ ۝ لَا أَعْبُدُ مَا تَعْبُدُونَ ۝ وَلَا أَنْتُمْ عَابِدُونَ مَا أَعْبُدُ ۝ وَلَا أَنَا عَابِدٌ مَا عَبَدْتُمْ ۝ وَلَا أَنْتُمْ عَابِدُونَ مَا أَعْبُدُ ۝ لَكُمْ دِينُكُمْ وَلِيَ دِينِ",
            transliteration = "Kul yâ eyyühe'l-kâfirûn. Lâ a'büdü mâ ta'büdûn. Ve lâ entüm âbidûne mâ a'büd. Ve lâ ene âbidün mâ abedtüm. Ve lâ entüm âbidûne mâ a'büd. Leküm dînüküm ve liye dîn.",
            meaningTr = "De ki: Ey inkârcılar! Ben sizin tapmakta olduğunuz şeylere tapmam. Siz de benim taptığıma tapıyor değilsiniz. Ben sizin taptıklarınıza tapacak değilim. Siz de benim taptığıma tapacak değilsiniz. Sizin dininiz size, benim dinim banadır.",
            meaningEn = "Say: O disbelievers, I do not worship what you worship. Nor are you worshippers of what I worship. Nor will I be a worshipper of what you worship. Nor will you be worshippers of what I worship. For you is your religion, and for me is my religion."
        ),
        SurahItem(
            id = "fil",
            titleTr = "Fîl Suresi",
            titleEn = "Surah Al-Fil",
            revelationOrder = 19,
            surahNumber = 105,
            verseCount = 5,
            arabic = "أَلَمْ تَرَ كَيْفَ فَعَلَ رَبُّكَ بِأَصْحَابِ الْفِيلِ ۝ أَلَمْ يَجْعَلْ كَيْدَهُمْ فِي تَضْلِيلٍ ۝ وَأَرْسَلَ عَلَيْهِمْ طَيْرًا أَبَابِيلَ ۝ تَرْمِيهِمْ بِحِجَارَةٍ مِنْ سِجِّيلٍ ۝ فَجَعَلَهُمْ كَعَصْفٍ مَأْكُولٍ",
            transliteration = "Elem tera keyfe feale rabbüke bi-ashâbi'l-fîl. Elem yec'al keydehüm fî tadlîl. Ve ersele aleyhim tayran ebâbîl. Termîhim bi-hicâratin min siccîl. Fe-cealehüm ke-asfin me'kûl.",
            meaningTr = "Rabbinin fil sahiplerine ne yaptığını görmedin mi? Onların tuzaklarını boşa çıkarmadı mı? Üzerlerine sürü sürü kuşlar gönderdi. Kuşlar onlara pişmiş çamurdan taşlar atıyordu. Sonunda onları yenmiş ekin yaprağı gibi yaptı.",
            meaningEn = "Have you not considered how your Lord dealt with the companions of the elephant? Did He not make their plan into misguidance? And He sent against them birds in flocks, striking them with stones of hard clay, and He made them like eaten straw."
        ),
        SurahItem(
            id = "felak",
            titleTr = "Felak Suresi",
            titleEn = "Surah Al-Falaq",
            revelationOrder = 20,
            surahNumber = 113,
            verseCount = 5,
            arabic = "قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ ۝ مِنْ شَرِّ مَا خَلَقَ ۝ وَمِنْ شَرِّ غَاسِقٍ إِذَا وَقَبَ ۝ وَمِنْ شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ ۝ وَمِنْ شَرِّ حَاسِدٍ إِذَا حَسَدَ",
            transliteration = "Kul eûzü bi-rabbi'l-felak. Min şerri mâ halak. Ve min şerri ğâsikın izâ vekab. Ve min şerri'n-neffâsâti fi'l-ukad. Ve min şerri hâsidin izâ hased.",
            meaningTr = "De ki: Yarattığı şeylerin şerrinden, karanlığı çöktüğü zaman gecenin şerrinden, düğümlere üfleyenlerin ve haset ettiği zaman hasetçinin şerrinden sabahın Rabbine sığınırım.",
            meaningEn = "Say: I seek refuge in the Lord of daybreak from the evil of that which He created, from the evil of darkness when it settles, from the evil of the blowers in knots, and from the evil of an envier when he envies."
        ),
        SurahItem(
            id = "nas",
            titleTr = "Nâs Suresi",
            titleEn = "Surah An-Nas",
            revelationOrder = 21,
            surahNumber = 114,
            verseCount = 6,
            arabic = "قُلْ أَعُوذُ بِرَبِّ النَّاسِ ۝ مَلِكِ النَّاسِ ۝ إِلَٰهِ النَّاسِ ۝ مِنْ شَرِّ الْوَسْوَاسِ الْخَنَّاسِ ۝ الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ ۝ مِنَ الْجِنَّةِ وَالنَّاسِ",
            transliteration = "Kul eûzü bi-rabbi'n-nâs. Meliki'n-nâs. İlâhi'n-nâs. Min şerri'l-vesvâsi'l-hannâs. Ellezî yüvesvisü fî sudûri'n-nâs. Mine'l-cinneti ve'n-nâs.",
            meaningTr = "De ki: Cinlerden ve insanlardan olup insanların kalplerine vesvese veren sinsi vesvesecinin şerrinden, insanların Rabbine, Melik'ine ve İlâh'ına sığınırım.",
            meaningEn = "Say: I seek refuge in the Lord of mankind, Sovereign of mankind, God of mankind, from the evil of the retreating whisperer who whispers into the hearts of mankind — from among the jinn and mankind."
        ),
        SurahItem(
            id = "ihlas",
            titleTr = "İhlâs Suresi",
            titleEn = "Surah Al-Ikhlas",
            revelationOrder = 22,
            surahNumber = 112,
            verseCount = 4,
            arabic = "قُلْ هُوَ اللَّهُ أَحَدٌ ۝ اللَّهُ الصَّمَدُ ۝ لَمْ يَلِدْ وَلَمْ يُولَدْ ۝ وَلَمْ يَكُنْ لَهُ كُفُوًا أَحَدٌ",
            transliteration = "Kul hüvellâhü ehad. Allâhü's-samed. Lem yelid ve lem yûled. Ve lem yekün lehû küfüven ehad.",
            meaningTr = "De ki: O Allah birdir. Allah Samed'dir (her şey O'na muhtaçtır). O doğurmamış ve doğrulmamıştır. Hiçbir şey O'na denk değildir.",
            meaningEn = "Say: He is Allah, One. Allah, the Eternal Refuge. He neither begets nor is born, nor is there to Him any equivalent."
        ),
        SurahItem(
            id = "yasin",
            titleTr = "Yâsîn Suresi",
            titleEn = "Surah Ya-Sin",
            revelationOrder = 41,
            surahNumber = 36,
            verseCount = 83,
            arabic = "يس ۝ وَالْقُرْآنِ الْحَكِيمِ ۝ إِنَّكَ لَمِنَ الْمُرْسَلِينَ ۝ عَلَىٰ صِرَاطٍ مُسْتَقِيمٍ ۝ تَنْزِيلَ الْعَزِيزِ الرَّحِيمِ",
            transliteration = "Yâ sîn. Ve'l-Kur'âni'l-hakîm. İnneke le-mine'l-mürselîn. Alâ sırâtın müstakîm. Tenzîle'l-azîzi'r-rahîm.",
            meaningTr = "Yâ Sîn. Hikmet dolu Kur'an'a andolsun ki sen elbette dosdoğru bir yol üzere gönderilenlerdensin. Bu Kur'an, mutlak güç sahibi ve çok merhametli Allah tarafından indirilmiştir.",
            meaningEn = "Ya-Sin. By the wise Quran, indeed you are among the messengers, on a straight path. This is a revelation of the Exalted in Might, the Merciful.",
            excerptRangeLabelTr = "1–5. Ayetler / 83",
            excerptRangeLabelEn = "Verses 1–5 of 83",
            fullReadUrl = "https://kuran.diyanet.gov.tr/mushaf/kuran-meal-1/yasin-suresi-36/ayet-1/diyanet-isleri-baskanligi-meali"
        ),
        SurahItem(
            id = "kehf",
            titleTr = "Kehf Suresi",
            titleEn = "Surah Al-Kahf",
            revelationOrder = 69,
            surahNumber = 18,
            verseCount = 110,
            arabic = "الْحَمْدُ لِلَّهِ الَّذِي أَنْزَلَ عَلَىٰ عَبْدِهِ الْكِتَابَ وَلَمْ يَجْعَلْ لَهُ عِوَجَا ۝ قَيِّمًا لِيُنْذِرَ بَأْسًا شَدِيدًا مِنْ لَدُنْهُ وَيُبَشِّرَ الْمُؤْمِنِينَ الَّذِينَ يَعْمَلُونَ الصَّالِحَاتِ أَنَّ لَهُمْ أَجْرًا حَسَنًا ۝ مَاكِثِينَ فِيهِ أَبَدًا ۝ وَيُنْذِرَ الَّذِينَ قَالُوا اتَّخَذَ اللَّهُ وَلَدًا ۝ مَا لَهُمْ بِهِ مِنْ عِلْمٍ وَلَا لِآبَائِهِمْ ۚ كَبُرَتْ كَلِمَةً تَخْرُجُ مِنْ أَفْوَاهِهِمْ ۚ إِنْ يَقُولُونَ إِلَّا كَذِبًا ۝ فَلَعَلَّكَ بَاخِعٌ نَفْسَكَ عَلَىٰ آثَارِهِمْ إِنْ لَمْ يُؤْمِنُوا بِهَٰذَا الْحَدِيثِ أَسَفًا ۝ إِنَّا جَعَلْنَا مَا عَلَى الْأَرْضِ زِينَةً لَهَا لِنَبْلُوَهُمْ أَيُّهُمْ أَحْسَنُ عَمَلًا ۝ وَإِنَّا لَجَاعِلُونَ مَا عَلَيْهَا صَعِيدًا جُرُزًا ۝ أَمْ حَسِبْتَ أَنَّ أَصْحَابَ الْكَهْفِ وَالرَّقِيمِ كَانُوا مِنْ آيَاتِنَا عَجَبًا ۝ إِذْ أَوَى الْفِتْيَةُ إِلَى الْكَهْفِ فَقَالُوا رَبَّنَا آتِنَا مِنْ لَدُنْكَ رَحْمَةً وَهَيِّئْ لَنَا مِنْ أَمْرِنَا رَشَدًا",
            transliteration = "Elhamdü lillâhi'l-lezî enzele alâ abdihi'l-kitâbe ve lem yec'al lehû ivecâ. Kayyimen li-yünzira be'sen şedîden min ledünhü ve yübeşşira'l-mü'minîne'l-lezîne ya'melûne's-sâlihâti enne lehüm ecran hasenâ. Mâkisîne fîhi ebedâ. Ve yünzira'l-lezîne kâlû'ttehazellâhü veledâ. Mâ lehüm bihî min ilmin ve lâ li-âbâihim, keburat kelimeten tahrucü min efvâhihim, in yekûlûne illâ kezibâ. Fe-lealleke bâhiun nefseke alâ âsârihim in lem yü'minû bi-hâze'l-hadîsi esefâ. İnnâ cealnâ mâ ale'l-ardı zîneten lehâ li-neblüvehüm eyyühüm ahsenü amelâ. Ve innâ le-câilûne mâ aleyhâ saîden cüruzâ. Em hasibte enne ashâbe'l-kehfi ve'r-rakîmi kânû min âyâtinâ acebâ. İz eve'l-fityetü ile'l-kehfi fe-kâlû rabbenâ âtinâ min ledünke rahmeten ve heyyi' lenâ min emrinâ raşedâ.",
            meaningTr = "Hamd, kuluna Kitab'ı indiren ve onda hiçbir eğrilik kılmayan Allah'a mahsustur. O Kitab'ı katından gelecek şiddetli bir azaba karşı uyarmak, salih ameller işleyen müminlere içinde ebedî kalacakları güzel bir mükâfat müjdelemek ve 'Allah evlat edindi' diyenleri uyarmak için dosdoğru indirdi. Bu hususta ne kendilerinin ne atalarının bilgisi vardır; ağızlarından çıkan söz ne büyüktür, ancak yalan söylerler. Bu söze inanmazlarsa arkalarından üzüntüden kendini helak edeceksin. Biz yeryüzündeki şeyleri hangisinin daha güzel amel edeceğini sınamak için ona süs yaptık ve sonunda oradakileri kupkuru toprak yapacağız. Yoksa Mağara ve Rakîm ashabını şaşılacak ayetlerimizden mi sandın? O gençler mağaraya sığınınca: 'Rabbimiz! Bize katından bir rahmet ver ve işimizde bize doğru yolu göster' demişlerdi.",
            meaningEn = "All praise is due to Allah, who has sent down upon His Servant the Book and has not made therein any deviance — straight, to warn of severe punishment from Him and to give good tidings to the believers who do righteous deeds that they will have a good reward in which they will remain forever, and to warn those who say Allah has taken a son. They have no knowledge of it, nor had their fathers; grave is the word that comes out of their mouths. Perhaps you would kill yourself through grief over them if they do not believe in this message. Indeed, We have made that which is on the earth adornment for it to test which of them is best in deed, and We will surely make what is upon it into a barren ground. Or have you thought that the companions of the cave and the inscription were, among Our signs, a wonder? When the youths retreated to the cave and said: Our Lord, grant us from Yourself mercy and prepare for us from our affair right guidance.",
            excerptRangeLabelTr = "1–10. Ayetler / 110",
            excerptRangeLabelEn = "Verses 1–10 of 110",
            fullReadUrl = "https://kuran.diyanet.gov.tr/mushaf/kuran-meal-1/kehf-suresi-18/ayet-1/diyanet-isleri-baskanligi-meali"
        ),
        SurahItem(
            id = "ayetel_kursi",
            titleTr = "Âyetü'l-Kürsî (2 - Bakara / 255)",
            titleEn = "Ayat al-Kursi (2 - Al-Baqarah / 255)",
            revelationOrder = 87,
            surahNumber = 2,
            verseCount = 1,
            arabic = "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَنْ ذَا الَّذِي يَشْفَعُ عِنْدَهُ إِلَّا بِإِذْنِهِ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِنْ عِلْمِهِ إِلَّا بِمَا شَاءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ",
            transliteration = "Allâhü lâ ilâhe illâ hüve'l-hayyü'l-kayyûm. Lâ te'huzühû sinetün ve lâ nevm. Lehû mâ fi's-semâvâti ve mâ fi'l-ard. Men ze'l-lezî yeşfeu indehû illâ bi-iznih. Ya'lemü mâ beyne eydîhim ve mâ halfehüm. Ve lâ yühîtûne bi-şey'in min ilmihî illâ bi-mâ şâe. Vesia kürsiyyühü's-semâvâti ve'l-ard. Ve lâ yeûdühû hıfzuhümâ ve hüve'l-aliyyü'l-azîm.",
            meaningTr = "Allah'tan başka ilah yoktur. O daima diri ve her şeyi ayakta tutandır. O'nu ne uyuklama ne de uyku tutar. Göklerde ve yerde ne varsa O'nundur. O'nun izni olmadan katında şefaat edecek kimdir? O, kullarının önlerinde ve arkalarında olanı bilir. Onlar O'nun ilminden, kendisinin dilediği kadarından başka bir şey kavrayamazlar. O'nun kürsüsü gökleri ve yeri kuşatmıştır; onları koruyup gözetmek O'na ağır gelmez. O çok yücedir, çok büyüktür.",
            meaningEn = "Allah — there is no deity except Him, the Ever-Living, the Sustainer of all existence. Neither drowsiness overtakes Him nor sleep. To Him belongs whatever is in the heavens and whatever is on the earth. Who is it that can intercede with Him except by His permission? He knows what is before them and what will be after them, and they encompass not a thing of His knowledge except for what He wills. His Kursi extends over the heavens and the earth, and their preservation tires Him not. And He is the Most High, the Most Great."
        ),
        SurahItem(
            id = "fetih",
            titleTr = "Fetih Suresi",
            titleEn = "Surah Al-Fath",
            revelationOrder = 111,
            surahNumber = 48,
            verseCount = 29,
            arabic = "إِنَّا فَتَحْنَا لَكَ فَتْحًا مُبِينًا ۝ لِيَغْفِرَ لَكَ اللَّهُ مَا تَقَدَّمَ مِنْ ذَنْبِكَ وَمَا تَأَخَّرَ وَيُتِمَّ نِعْمَتَهُ عَلَيْكَ وَيَهْدِيَكَ صِرَاطًا مُسْتَقِيمًا ۝ وَيَنْصُرَكَ اللَّهُ نَصْرًا عَزِيزًا ۝ هُوَ الَّذِي أَنْزَلَ السَّكِينَةَ فِي قُلُوبِ الْمُؤْمِنِينَ لِيَزْدَادُوا إِيمَانًا مَعَ إِيمَانِهِمْ ۗ وَلِلَّهِ جُنُودُ السَّمَاوَاتِ وَالْأَرْضِ ۚ وَكَانَ اللَّهُ عَلِيمًا حَكِيمًا",
            transliteration = "İnnâ fetahnâ leke fethan mübînâ. Li-yağfira lekellâhü mâ tekaddeme min zenbike ve mâ teahhara ve yütimme ni'metehû aleyke ve yehdiyeke sırâtan müstakîmâ. Ve yensurakellâhü nasran azîzâ. Hüvellezi enzele's-sekînete fî kulûbi'l-mü'minîne li-yezdâdû îmânen mea îmânihim, ve lillâhi cünûdü's-semâvâti ve'l-ard, ve kânellâhü alîmen hakîmâ.",
            meaningTr = "Şüphesiz biz sana apaçık bir fetih verdik. Ta ki Allah, geçmiş ve gelecek günahlarını bağışlasın, üzerindeki nimetini tamamlasın, seni doğru yola iletsin ve sana şanlı bir zaferle yardım etsin. İmanlarını bir kat daha artırsınlar diye müminlerin kalplerine huzur ve güven indiren O'dur. Göklerin ve yerin askerleri Allah'ındır. Allah hakkıyla bilendir, hüküm ve hikmet sahibidir.",
            meaningEn = "Indeed, We have given you a clear conquest that Allah may forgive for you what preceded of your sin and what will follow and complete His favor upon you and guide you to a straight path, and that Allah may aid you with a mighty victory. It is He who sent down tranquility into the hearts of the believers that they would increase in faith along with their faith. And to Allah belong the soldiers of the heavens and the earth, and ever is Allah Knowing and Wise.",
            excerptRangeLabelTr = "1–4. Ayetler / 29",
            excerptRangeLabelEn = "Verses 1–4 of 29",
            fullReadUrl = "https://kuran.diyanet.gov.tr/mushaf/kuran-meal-1/fetih-suresi-48/ayet-1/diyanet-isleri-baskanligi-meali"
        ),
        SurahItem(
            id = "nasr",
            titleTr = "Nasr Suresi",
            titleEn = "Surah An-Nasr",
            revelationOrder = 114,
            surahNumber = 110,
            verseCount = 3,
            arabic = "إِذَا جَاءَ نَصْرُ اللَّهِ وَالْفَتْحُ ۝ وَرَأَيْتَ النَّاسَ يَدْخُلُونَ فِي دِينِ اللَّهِ أَفْوَاجًا ۝ فَسَبِّحْ بِحَمْدِ رَبِّكَ وَاسْتَغْفِرْهُ ۚ إِنَّهُ كَانَ تَوَّابًا",
            transliteration = "İzâ câe nasrullâhi ve'l-feth. Ve raeyte'n-nâse yedhulûne fî dînillâhi efvâcâ. Fe-sebbih bi-hamdi rabbike vestağfirh, innehû kâne tevvâbâ.",
            meaningTr = "Allah'ın yardımı ve fetih geldiğinde, insanların bölük bölük Allah'ın dinine girdiğini gördüğünde, Rabbine hamdederek tespihte bulun ve O'ndan bağışlama dile. Çünkü O, tövbeleri çok kabul edendir.",
            meaningEn = "When the victory of Allah has come and the conquest, and you see the people entering into the religion of Allah in multitudes, then exalt Him with praise of your Lord and ask forgiveness of Him. Indeed, He is ever Accepting of repentance."
        )
    )

    val farzGroups: List<FarzGroup> = listOf(
        FarzGroup(
            titleTr = "İmanın Şartları (6)",
            titleEn = "Pillars of Faith (6)",
            itemsTr = listOf("Allah'a inanmak", "Meleklerine inanmak", "Kitaplarına inanmak", "Peygamberlerine inanmak", "Ahiret gününe inanmak", "Kader ve kazanın Allah'tan olduğuna inanmak"),
            itemsEn = listOf("Belief in Allah", "Belief in His Angels", "Belief in His Books", "Belief in His Messengers", "Belief in the Day of Judgment", "Belief in Divine Decree (Qadar)")
        ),
        FarzGroup(
            titleTr = "İslamın Şartları (5)",
            titleEn = "Pillars of Islam (5)",
            itemsTr = listOf("Kelime-i Şehadet getirmek", "Namaz kılmak", "Oruç tutmak", "Zekât vermek", "Hacca gitmek"),
            itemsEn = listOf("Declaration of Faith (Shahadah)", "Establishing Prayer (Salah)", "Fasting in Ramadan", "Giving Zakah", "Pilgrimage (Hajj)")
        ),
        FarzGroup(
            titleTr = "Abdestin Farzları (4)",
            titleEn = "Obligatory Acts of Wudu (4)",
            itemsTr = listOf("Yüzü yıkamak", "Elleri dirseklerle beraber yıkamak", "Başın dörtte birini meshetmek", "Ayakları topuklarla beraber yıkamak"),
            itemsEn = listOf("Washing the face", "Washing both arms up to the elbows", "Wiping a quarter of the head", "Washing both feet up to the ankles")
        ),
        FarzGroup(
            titleTr = "Guslün & Teyemmümün Farzları (5)",
            titleEn = "Ghusl & Tayammum (5)",
            itemsTr = listOf("Gusül: Ağza su vermek (Mazmaza)", "Gusül: Burna su vermek (İstinşak)", "Gusül: Bütün bedeni yıkamak", "Teyemmüm: Niyet etmek", "Teyemmüm: İki darp ile yüzü ve kolları meshetmek"),
            itemsEn = listOf("Ghusl: Rinsing the mouth", "Ghusl: Rinsing the nostrils", "Ghusl: Washing the entire body", "Tayammum: Making intention", "Tayammum: Two strikes wiping face and arms")
        ),
        FarzGroup(
            titleTr = "Namazın Dışındaki Şartları (6)",
            titleEn = "Preconditions of Prayer (6)",
            itemsTr = listOf("Hadesten taharet (Abdest/Gusül)", "Necasetten taharet (Temizlik)", "Setr-i avret (Örtünme)", "İstikbal-i kıble (Kıbleye yönelme)", "Vakit", "Niyet"),
            itemsEn = listOf("Ritual purity (Wudu/Ghusl)", "Physical cleanliness", "Proper attire (Awrah)", "Facing the Qibla", "Prayer time entry", "Intention (Niyyah)")
        ),
        FarzGroup(
            titleTr = "Namazın İçindeki Rükünleri (6)",
            titleEn = "Integrals Within Prayer (6)",
            itemsTr = listOf("İftitah tekbiri (Allahu Ekber)", "Kıyam (Ayakta durma)", "Kıraat (Kur'an okuma)", "Rükû (Eğilme)", "Secde (Alnı yere koyma)", "Ka'de-i ahîre (Son oturuş)"),
            itemsEn = listOf("Opening Takbir", "Standing (Qiyam)", "Quran recitation (Qira'ah)", "Bowing (Ruku)", "Prostration (Sujud)", "Final sitting (Tashahhud)")
        )
    )

    val prayerRakats: List<PrayerRakatInfo> = listOf(
        PrayerRakatInfo("Sabah Namazı", "Fajr Prayer", "2 Sünnet + 2 Farz", "2 Sunnah + 2 Fard", 4),
        PrayerRakatInfo("Öğle Namazı", "Dhuhr Prayer", "4 İlk Sünnet + 4 Farz + 2 Son Sünnet", "4 Sunnah + 4 Fard + 2 Sunnah", 10),
        PrayerRakatInfo("İkindi Namazı", "Asr Prayer", "4 Sünnet + 4 Farz", "4 Sunnah + 4 Fard", 8),
        PrayerRakatInfo("Akşam Namazı", "Maghrib Prayer", "3 Farz + 2 Sünnet", "3 Fard + 2 Sunnah", 5),
        PrayerRakatInfo("Yatsı Namazı", "Isha & Witr", "4 İlk Sünnet + 4 Farz + 2 Son Sünnet + 3 Vitir", "4 Sunnah + 4 Fard + 2 Sunnah + 3 Witr", 13),
        PrayerRakatInfo("Cuma Namazı", "Jumu'ah Prayer", "4 İlk Sünnet + 2 Farz + 4 Son Sünnet", "4 Sunnah + 2 Fard + 4 Sunnah", 10)
    )

    val seerahMilestones: List<SeerahMilestone> = listOf(
        SeerahMilestone(
            "Doğumu ve Çocukluğu", "Birth & Early Childhood", "571",
            "Mekke'de Rebiülevvel ayının 12. gecesinde dünyaya geldi. Emin ve güvenilir kişiliğiyle tanındı.",
            "Born in Makkah on 12 Rabi' al-Awwal. Known throughout youth as Al-Amin, the Trustworthy."
        ),
        SeerahMilestone(
            "İlk Vahiy (Hira)", "First Revelation", "610",
            "Hira Nur Dağı'nda Cebrail (a.s.) aracılığıyla 'Oku!' emriyle nübüvvet görevi başladı.",
            "At Cave Hira, Angel Jibril brought the first verses of Surah Al-Alaq: 'Read in the name of your Lord.'"
        ),
        SeerahMilestone(
            "Hicret (Mekke'den Medine'ye)", "The Hijrah", "622",
            "Hz. Ebu Bekir ile Medine'ye hicret ederek İslam toplumunun temellerini attı ve Hicri takvim başladı.",
            "Migrated to Madinah with Abu Bakr (r.a.), establishing a community of brotherhood and marking the Hijri calendar."
        ),
        SeerahMilestone(
            "Veda Hutbesi", "The Farewell Sermon", "632",
            "Arafat'ta insan hakları, eşitlik, emanet ve Kur'an ile Sünnete sarılma mesajlarını ümmete miras bıraktı.",
            "Delivered at Arafat, affirming human dignity, equality, justice, and holding fast to the Quran and Sunnah."
        )
    )

    private val esmaUlHusna: List<EsmaName> = listOf(
        EsmaName(1, "الله", "Allah", "Eşi ve benzeri olmayan tek ilah", "Allah", "The Greatest Name, One True God"),
        EsmaName(2, "الرَّحْمَنُ", "Er-Rahmân", "Dünyada tüm yaratılmışlara merhamet eden", "Ar-Rahman", "The Exceedingly Compassionate"),
        EsmaName(3, "الرَّحِيمُ", "Er-Rahîm", "Ahirette müminlere özel rahmet eden", "Ar-Rahim", "The Exceedingly Merciful"),
        EsmaName(4, "الْمَلِكُ", "El-Melik", "Mülkün ve kainatın gerçek sahibi", "Al-Malik", "The King and Owner of Dominion"),
        EsmaName(5, "الْقُدُّوسُ", "El-Kuddûs", "Her türlü eksiklikten münezzeh olan", "Al-Quddus", "The Absolutely Pure"),
        EsmaName(6, "السَّلَامُ", "Es-Selâm", "Esenlik ve barışın kaynağı", "As-Salam", "The Source of Peace"),
        EsmaName(7, "الْمُؤْمِنُ", "El-Mü'min", "Güven ve emniyet veren", "Al-Mu'min", "The Granter of Security"),
        EsmaName(8, "الْمُهَيْمِنُ", "El-Müheymin", "Her şeyi gözetip koruyan", "Al-Muhaymin", "The Guardian and Overseer"),
        EsmaName(9, "الْعَزِيزُ", "El-Azîz", "Mutlak güç ve izzet sahibi", "Al-Aziz", "The Almighty"),
        EsmaName(10, "الْجَبَّارُ", "El-Cebbâr", "Kırıkları onaran, iradesini yürüten", "Al-Jabbar", "The Compeller and Restorer"),
        EsmaName(11, "الْمُتَكَبِّرُ", "El-Mütekebbir", "Büyüklükte eşsiz olan", "Al-Mutakabbir", "The Supreme, Majestic"),
        EsmaName(12, "الْخَالِقُ", "El-Hâlık", "Yoktan var eden yaratıcı", "Al-Khaliq", "The Creator"),
        EsmaName(13, "الْبَارِئُ", "El-Bâri", "Kusursuz ve uyumlu yaratan", "Al-Bari", "The Evolver, Maker"),
        EsmaName(14, "الْمُصَوِّرُ", "El-Musavvir", "Varlıklara şekil ve suret veren", "Al-Musawwir", "The Fashioner"),
        EsmaName(15, "الْغَفَّارُ", "El-Gaffâr", "Günahları tekrar tekrar bağışlayan", "Al-Ghaffar", "The Repeatedly Forgiving"),
        EsmaName(16, "الْقَهَّارُ", "El-Kahhâr", "Her şeye mutlak galip gelen", "Al-Qahhar", "The Subduer"),
        EsmaName(17, "الْوَهَّابُ", "El-Vehhâb", "Karşılıksız bolca ihsan eden", "Al-Wahhab", "The Supreme Bestower"),
        EsmaName(18, "الرَّزَّاقُ", "Er-Rezzâk", "Tüm canlıların rızkını veren", "Ar-Razzaq", "The Provider"),
        EsmaName(19, "الْفَتَّاحُ", "El-Fettâh", "Hayır kapılarını açan", "Al-Fattah", "The Opener"),
        EsmaName(20, "الْعَلِيمُ", "El-Alîm", "Her şeyi eksiksiz bilen", "Al-Alim", "The All-Knowing"),
        EsmaName(21, "الْقَابِضُ", "El-Kâbıd", "Dilediğine daraltan, tutan", "Al-Qabid", "The Withholder"),
        EsmaName(22, "الْبَاسِطُ", "El-Bâsıt", "Dilediğine genişleten, yayan", "Al-Basit", "The Expander"),
        EsmaName(23, "الْخَافِضُ", "El-Hâfıd", "Dereceleri alçaltan", "Al-Khafid", "The Reducer"),
        EsmaName(24, "الرَّافِعُ", "Er-Râfi", "Şeref ve dereceleri yükselten", "Ar-Rafi", "The Exalter"),
        EsmaName(25, "الْمُعِزُّ", "El-Muizz", "İzzet ve şeref veren", "Al-Mu'izz", "The Honourer"),
        EsmaName(26, "الْمُذِلُّ", "El-Müzill", "Dilediğini zillete düşüren", "Al-Mudhill", "The Dishonourer"),
        EsmaName(27, "السَّمِيعُ", "Es-Semî", "Her sesi ve duayı işiten", "As-Sami", "The All-Hearing"),
        EsmaName(28, "الْبَصِيرُ", "El-Basîr", "Her şeyi eksiksiz gören", "Al-Basir", "The All-Seeing"),
        EsmaName(29, "الْحَكَمُ", "El-Hakem", "Adaletle hüküm veren", "Al-Hakam", "The Impartial Judge"),
        EsmaName(30, "الْعَدْلُ", "El-Adl", "Mutlak adalet sahibi", "Al-Adl", "The Utterly Just"),
        EsmaName(31, "اللَّطِيفُ", "El-Latîf", "Lütfu ve inceliği sonsuz olan", "Al-Latif", "The Subtle One"),
        EsmaName(32, "الْخَبِيرُ", "El-Habîr", "Her şeyden haberdar olan", "Al-Khabir", "The All-Aware"),
        EsmaName(33, "الْحَلِيمُ", "El-Halîm", "Cezada acele etmeyen, yumuşak davranan", "Al-Halim", "The Most Forbearing"),
        EsmaName(34, "الْعَظِيمُ", "El-Azîm", "Azameti sınırsız olan", "Al-Azim", "The Magnificent"),
        EsmaName(35, "الْغَفُورُ", "El-Gafûr", "Affı ve mağfireti bol olan", "Al-Ghafur", "The Great Forgiver"),
        EsmaName(36, "الشَّكُورُ", "Eş-Şekûr", "Az amele çok karşılık veren", "Ash-Shakur", "The Most Appreciative"),
        EsmaName(37, "الْعَلِيُّ", "El-Aliyy", "Yücelikte sınırı olmayan", "Al-Aliyy", "The Most High"),
        EsmaName(38, "الْكَبِيرُ", "El-Kebîr", "Büyüklüğü kavranamayan", "Al-Kabir", "The Most Great"),
        EsmaName(39, "الْحَفِيظُ", "El-Hafîz", "Her şeyi koruyup gözeten", "Al-Hafiz", "The Preserver"),
        EsmaName(40, "الْمُقِيتُ", "El-Mukît", "Her canlıya gıdasını ulaştıran", "Al-Muqit", "The Sustainer"),
        EsmaName(41, "الْحَسِيبُ", "El-Hasîb", "Kullarının hesabını en iyi gören", "Al-Hasib", "The Reckoner"),
        EsmaName(42, "الْجَلِيلُ", "El-Celîl", "Celal ve ululuk sahibi", "Al-Jalil", "The Majestic"),
        EsmaName(43, "الْكَرِيمُ", "El-Kerîm", "İkramı ve cömertliği sonsuz", "Al-Karim", "The Most Generous"),
        EsmaName(44, "الرَّقِيبُ", "Er-Rakîb", "Her an gözetleyen", "Ar-Raqib", "The Watchful"),
        EsmaName(45, "الْمُجِيبُ", "El-Mucîb", "Dualara icabet eden", "Al-Mujib", "The Responsive"),
        EsmaName(46, "الْوَاسِعُ", "El-Vâsi", "İlmi ve rahmeti her şeyi kuşatan", "Al-Wasi", "The All-Encompassing"),
        EsmaName(47, "الْحَكِيمُ", "El-Hakîm", "Her işi hikmetli olan", "Al-Hakim", "The All-Wise"),
        EsmaName(48, "الْوَدُودُ", "El-Vedûd", "Kullarını çok seven ve sevilmeye layık olan", "Al-Wadud", "The Most Loving"),
        EsmaName(49, "الْمَجِيدُ", "El-Mecîd", "Şanı çok yüce olan", "Al-Majid", "The Glorious"),
        EsmaName(50, "الْبَاعِثُ", "El-Bâis", "Ölüleri dirilten", "Al-Ba'ith", "The Infuser of New Life"),
        EsmaName(51, "الشَّهِيدُ", "Eş-Şehîd", "Her şeye şahit olan", "Ash-Shahid", "The All-Witnessing"),
        EsmaName(52, "الْحَقُّ", "El-Hakk", "Varlığı mutlak gerçek olan", "Al-Haqq", "The Absolute Truth"),
        EsmaName(53, "الْوَكِيلُ", "El-Vekîl", "Güvenilip dayanılan", "Al-Wakil", "The Trustee"),
        EsmaName(54, "الْقَوِيُّ", "El-Kaviyy", "Kudreti sınırsız olan", "Al-Qawiyy", "The All-Strong"),
        EsmaName(55, "الْمَتِينُ", "El-Metîn", "Sarsılmaz güç sahibi", "Al-Matin", "The Firm One"),
        EsmaName(56, "الْوَلِيُّ", "El-Veliyy", "Müminlerin dostu ve yardımcısı", "Al-Waliyy", "The Protecting Associate"),
        EsmaName(57, "الْحَمِيدُ", "El-Hamîd", "Övgüye en layık olan", "Al-Hamid", "The Praiseworthy"),
        EsmaName(58, "الْمُحْصِي", "El-Muhsî", "Her şeyin sayısını bilen", "Al-Muhsi", "The All-Enumerating"),
        EsmaName(59, "الْمُبْدِئُ", "El-Mübdi", "Örneksiz ilkten yaratan", "Al-Mubdi", "The Originator"),
        EsmaName(60, "الْمُعِيدُ", "El-Muîd", "Tekrar diriltip iade eden", "Al-Mu'id", "The Restorer"),
        EsmaName(61, "الْمُحْيِي", "El-Muhyî", "Can veren, dirilten", "Al-Muhyi", "The Giver of Life"),
        EsmaName(62, "الْمُمِيتُ", "El-Mümît", "Ölümü takdir eden", "Al-Mumit", "The Creator of Death"),
        EsmaName(63, "الْحَيُّ", "El-Hayy", "Ezeli ve ebedi diri", "Al-Hayy", "The Ever-Living"),
        EsmaName(64, "الْقَيُّومُ", "El-Kayyûm", "Her şeyi ayakta tutan", "Al-Qayyum", "The Sustainer"),
        EsmaName(65, "الْوَاجِدُ", "El-Vâcid", "Dilediğini anında bulan, zengin", "Al-Wajid", "The Perceiver"),
        EsmaName(66, "الْمَاجِدُ", "El-Mâcid", "Şerefi ve keremi yüce", "Al-Majid", "The Illustrious"),
        EsmaName(67, "الْوَاحِدُ", "El-Vâhid", "Tek ve benzersiz", "Al-Wahid", "The One"),
        EsmaName(68, "الْأَحَدُ", "El-Ehad", "Ortağı olmayan bir", "Al-Ahad", "The Unique"),
        EsmaName(69, "الصَّمَدُ", "Es-Samed", "Her şeyin muhtaç olduğu", "As-Samad", "The Eternal"),
        EsmaName(70, "الْقَادِرُ", "El-Kâdir", "Her şeye gücü yeten", "Al-Qadir", "The Capable"),
        EsmaName(71, "الْمُقْتَدِرُ", "El-Muktedir", "Kudretinde mutlak tasarruf sahibi", "Al-Muqtadir", "The Omnipotent"),
        EsmaName(72, "الْمُقَدِّمُ", "El-Mukaddim", "Dilediğini öne geçiren", "Al-Muqaddim", "The Expediter"),
        EsmaName(73, "الْمُؤَخِّرُ", "El-Muahhir", "Dilediğini geriye bırakan", "Al-Mu'akhkhir", "The Delayer"),
        EsmaName(74, "الْأَوَّلُ", "El-Evvel", "Başlangıcı olmayan", "Al-Awwal", "The First"),
        EsmaName(75, "الْآخِرُ", "El-Âhir", "Sonu olmayan", "Al-Akhir", "The Last"),
        EsmaName(76, "الظَّاهِرُ", "Ez-Zâhir", "Varlığı delillerle apaçık olan", "Az-Zahir", "The Manifest"),
        EsmaName(77, "الْبَاطِنُ", "El-Bâtın", "Mahiyeti akıllarca kavranamayan", "Al-Batin", "The Hidden One"),
        EsmaName(78, "الْوَالِي", "El-Vâlî", "Kainatı tek başına yöneten", "Al-Wali", "The Governor"),
        EsmaName(79, "الْمُتَعَالِي", "El-Müteâlî", "Her şeyden yüce olan", "Al-Muta'ali", "The Self Exalted"),
        EsmaName(80, "الْبَرُّ", "El-Berr", "İyiliği ve ihsanı sonsuz", "Al-Barr", "The Source of Goodness"),
        EsmaName(81, "التَّوَّابُ", "Et-Tevvâb", "Tövbeleri kabul eden", "At-Tawwab", "The Ever-Pardoning"),
        EsmaName(82, "الْمُنْتَقِمُ", "El-Müntakim", "Zalimleri adaletle cezalandıran", "Al-Muntaqim", "The Avenger"),
        EsmaName(83, "الْعَفُوُّ", "El-Afüvv", "Günahları tamamen silen", "Al-Afuww", "The Pardoner"),
        EsmaName(84, "الرَّؤُوفُ", "Er-Raûf", "Çok şefkatli ve merhametli", "Ar-Ra'uf", "The Most Kind"),
        EsmaName(85, "مَالِكُ الْمُلْكِ", "Mâlikü'l-Mülk", "Mülkün ebedi sahibi", "Malik-ul-Mulk", "Master of the Kingdom"),
        EsmaName(86, "ذُو الْجَلَالِ وَالْإِكْرَامِ", "Zü'l-Celâli ve'l-İkrâm", "Celal ve ikram sahibi", "Dhul-Jalali wal-Ikram", "Possessor of Glory and Honour"),
        EsmaName(87, "الْمُقْسِطُ", "El-Muksit", "Adaleti ayakta tutan", "Al-Muqsit", "The Equitable"),
        EsmaName(88, "الْجَامِعُ", "El-Câmi", "Kıyamette herkesi toplayan", "Al-Jami", "The Gatherer"),
        EsmaName(89, "الْغَنِيُّ", "El-Ganiyy", "Hiçbir şeye muhtaç olmayan", "Al-Ghaniyy", "The Self-Sufficient"),
        EsmaName(90, "الْمُغْنِي", "El-Muğnî", "Dilediğini zengin kılan", "Al-Mughni", "The Enricher"),
        EsmaName(91, "الْمَانِعُ", "El-Mâni", "Hikmetiyle engelleyen", "Al-Mani", "The Withholder"),
        EsmaName(92, "الضَّارُّ", "Ed-Dârr", "İmtihan için zarar veren", "Ad-Darr", "The Distresser"),
        EsmaName(93, "النَّافِعُ", "En-Nâfi", "Fayda ve hayır yaratan", "An-Nafi", "The Propitious"),
        EsmaName(94, "النُّورُ", "En-Nûr", "Alemleri aydınlatan nur", "An-Nur", "The Light"),
        EsmaName(95, "الْهَادِي", "El-Hâdî", "Hidayet ve doğru yol veren", "Al-Hadi", "The Guide"),
        EsmaName(96, "الْبَدِيعُ", "El-Bedî", "Eşsiz güzellikler yaratan", "Al-Badi", "The Incomparable Originator"),
        EsmaName(97, "الْبَاقِي", "El-Bâkî", "Varlığı sonsuza dek süren", "Al-Baqi", "The Ever-Surviving"),
        EsmaName(98, "الْوَارِثُ", "El-Vâris", "Her şeyin gerçek varisi", "Al-Warith", "The Inheritor"),
        EsmaName(99, "الرَّشِيدُ", "Er-Reşîd", "Doğru yola ileten", "Ar-Rashid", "The Guide to the Right Path"),
        EsmaName(100, "الصَّبُورُ", "Es-Sabûr", "Sonsuz sabır sahibi", "As-Sabur", "The Patient")
    )

    val esma99: List<EsmaName> by lazy {
        esmaUlHusna.drop(1).mapIndexed { index, item -> item.copy(number = index + 1) }
    }

    fun isRegaibDay(hijriMonth: Int, hijriDay: Int, isoWeekday: Int): Boolean =
        hijriMonth == 7 && hijriDay in 1..7 && isoWeekday == 4

    fun upcomingReligiousDays(
        strings: com.example.localization.AppStrings,
        timeZoneId: String? = null
    ): List<ReligiousDayEvent> {
        var scanDate = cityLocalDate(timeZoneId)
        val found = mutableListOf<ReligiousDayEvent>()
        val seenKeys = mutableSetOf<String>()

        for (dayOffset in 0..380) {
            val y = scanDate.year
            val m = scanDate.monthValue
            val d = scanDate.dayOfMonth
            val (_, hMonth, hDay) = AstronomicalPrayerCalculator.gregorianToHijri(y, m, d)
            val isoDow = scanDate.dayOfWeek.value

            val match: Pair<String, Pair<String, String>>? = when {
                hMonth == 1 && hDay == 1 -> "hijri_new_year" to ("Hicri Yılbaşı" to "Islamic New Year")
                hMonth == 1 && hDay == 10 -> "ashura" to ("Aşure Günü" to "Day of Ashura")
                hMonth == 3 && hDay == 12 -> "mawlid" to ("Mevlid Kandili" to "Mawlid al-Nabi")
                isRegaibDay(hMonth, hDay, isoDow) -> "regaib" to ("Regaib Kandili" to "Laylat al-Raghaib")
                hMonth == 7 && hDay == 27 -> "miraj" to ("Miraç Kandili" to "Isra & Mi'raj")
                hMonth == 8 && hDay == 15 -> "barat" to ("Berat Kandili" to "Laylat al-Bara'at")
                hMonth == 9 && hDay == 1 -> "ramadan_start" to ("Ramazan Başlangıcı" to "Start of Ramadan")
                hMonth == 9 && hDay == 27 -> "qadr" to ("Kadir Gecesi" to "Laylat al-Qadr")
                hMonth == 10 && hDay == 1 -> "eid_fitr" to ("Ramazan Bayramı (1. Gün)" to "Eid al-Fitr (Day 1)")
                hMonth == 12 && hDay == 9 -> "arafah" to ("Arefe Günü" to "Day of Arafah")
                hMonth == 12 && hDay == 10 -> "eid_adha" to ("Kurban Bayramı (1. Gün)" to "Eid al-Adha (Day 1)")
                else -> null
            }

            if (match != null && seenKeys.add(match.first)) {
                val dateText = "$d ${strings.gregorianMonthName(m)} $y"
                val hLabel = "$hDay ${strings.hijriMonthName(hMonth)}"
                found.add(
                    ReligiousDayEvent(
                        id = match.first,
                        titleTr = match.second.first,
                        titleEn = match.second.second,
                        hijriLabel = hLabel,
                        gregorianDateText = dateText,
                        daysRemaining = dayOffset
                    )
                )
            }
            scanDate = scanDate.plusDays(1)
        }
        return found
    }
}
