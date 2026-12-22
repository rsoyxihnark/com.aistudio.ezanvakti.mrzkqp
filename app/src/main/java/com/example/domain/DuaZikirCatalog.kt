package com.example.domain

import com.example.model.DhikrPreset
import com.example.model.DuaItem

object DuaZikirCatalog {
    val dhikrPresets: List<DhikrPreset> = listOf(
        DhikrPreset(
            id = "subhanallah",
            titleTr = "Sübhanallah",
            titleEn = "SubhanAllah",
            arabicText = "سُبْحَانَ اللَّهِ",
            transliteration = "Sübhânallâh",
            meaningTr = "Allah bütün eksikliklerden münezzehtir.",
            meaningEn = "Glory be to Allah, free from all imperfection.",
            defaultTarget = 33
        ),
        DhikrPreset(
            id = "elhamdulillah",
            titleTr = "Elhamdülillah",
            titleEn = "Alhamdulillah",
            arabicText = "الْحَمْدُ لِلَّهِ",
            transliteration = "Elhamdülillâh",
            meaningTr = "Hamd yalnızca Allah'a mahsustur.",
            meaningEn = "All praise and thanks belong to Allah.",
            defaultTarget = 33
        ),
        DhikrPreset(
            id = "allahuekber",
            titleTr = "Allahu Ekber",
            titleEn = "Allahu Akbar",
            arabicText = "اللَّهُ أَكْبَرُ",
            transliteration = "Allâhu Ekber",
            meaningTr = "Allah en büyüktür.",
            meaningEn = "Allah is the Greatest.",
            defaultTarget = 33
        ),
        DhikrPreset(
            id = "lailaheillallah",
            titleTr = "Kelime-i Tevhid",
            titleEn = "Tahlil",
            arabicText = "لَا إِلَٰهَ إِلَّا اللَّهُ",
            transliteration = "Lâ ilâhe illallâh",
            meaningTr = "Allah'tan başka ilah yoktur.",
            meaningEn = "There is no deity worthy of worship except Allah.",
            defaultTarget = 100
        ),
        DhikrPreset(
            id = "estagfirullah",
            titleTr = "İstiğfar",
            titleEn = "Istighfar",
            arabicText = "أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ",
            transliteration = "Estağfirullâhe'l-Azîm",
            meaningTr = "Yüce Allah'tan bağışlanma dilerim.",
            meaningEn = "I seek forgiveness from Allah, the Almighty.",
            defaultTarget = 99
        ),
        DhikrPreset(
            id = "salavat",
            titleTr = "Salavat-ı Şerife",
            titleEn = "Salawat",
            arabicText = "اللَّهُمَّ صَلِّ عَلَىٰ مُحَمَّدٍ",
            transliteration = "Allâhümme salli alâ Muhammed",
            meaningTr = "Allah'ım, Efendimiz Muhammed'e salat ve selam eyle.",
            meaningEn = "O Allah, send peace and blessings upon Prophet Muhammad.",
            defaultTarget = 100
        )
    )

    val dailyDuas: List<DuaItem> = listOf(
        DuaItem(
            id = "rabbena",
            categoryTr = "Kur'an'dan Dualar",
            categoryEn = "Quranic Duas",
            titleTr = "Rabbena Duası",
            titleEn = "Rabbana Dua",
            arabicText = "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ",
            transliteration = "Rabbenâ âtinâ fi'd-dünyâ haseneten ve fi'l-âhirati haseneten ve kınâ azâbe'n-nâr.",
            meaningTr = "Rabbimiz! Bize dünyada da iyilik ver, ahirette de iyilik ver ve bizi ateş azabından koru.",
            meaningEn = "Our Lord, grant us good in this world and good in the Hereafter, and protect us from the punishment of the Fire.",
            reference = "Bakara, 201"
        ),
        DuaItem(
            id = "namaz_sonrasi",
            categoryTr = "Namaz Sonrası",
            categoryEn = "After Prayer",
            titleTr = "Selam ve Esenlik Duası",
            titleEn = "Prayer for Peace",
            arabicText = "اللَّهُمَّ أَنْتَ السَّلَامُ وَمِنْكَ السَّلَامُ تَبَارَكْتَ يَا ذَا الْجَلَالِ وَالْإِكْرَامِ",
            transliteration = "Allâhümme ente's-selâmü ve minke's-selâm, tebârekte yâ ze'l-celâli ve'l-ikrâm.",
            meaningTr = "Allah'ım! Sen selamsın, esenlik ve huzur yalnızca Sendendir. Ey celal ve ikram sahibi, Sen ne yücesin.",
            meaningEn = "O Allah, You are Peace and from You comes peace. Blessed are You, O Possessor of Majesty and Honor.",
            reference = "Müslim, Mesâcid 135"
        ),
        DuaItem(
            id = "sabah_duasi",
            categoryTr = "Sabah - Akşam",
            categoryEn = "Morning & Evening",
            titleTr = "Faydalı İlim ve Rızık Duası",
            titleEn = "Beneficial Knowledge & Provision",
            arabicText = "اللَّهُمَّ إِنِّي أَسْأَلُكَ عِلْمًا نَافِعًا وَرِزْقًا طَيِّبًا وَعَمَلًا مُتَقَبَّلًا",
            transliteration = "Allâhümme innî es'elüke ilmen nâfian ve rızkan tayyiben ve amelen mütekabbelen.",
            meaningTr = "Allah'ım! Senden faydalı ilim, helal ve temiz rızık, kabul olunmuş salih amel dilerim.",
            meaningEn = "O Allah, I ask You for beneficial knowledge, goodly provision, and acceptable deeds.",
            reference = "İbn Mâce, İkâme 32"
        ),
        DuaItem(
            id = "insirah",
            categoryTr = "Huzur ve Ferahlık",
            categoryEn = "Serenity & Relief",
            titleTr = "Gönül Ferahlığı Duası",
            titleEn = "Prayer for Ease of Heart",
            arabicText = "رَبِّ اشْرَحْ لِي صَدْرِي وَيَسِّرْ لِي أَمْرِي",
            transliteration = "Rabbi'ş-rah lî sadrî ve yessir lî emrî.",
            meaningTr = "Rabbim! Gönlüme ferahlık ver, işimi bana kolaylaştır.",
            meaningEn = "My Lord, expand for me my chest and ease for me my task.",
            reference = "Tâhâ, 25-26"
        ),
        DuaItem(
            id = "ezan_duasi",
            categoryTr = "Ezan Sonrası",
            categoryEn = "After Adhan",
            titleTr = "Ezan Duası",
            titleEn = "Dua After Adhan",
            arabicText = "اللَّهُمَّ رَبَّ هَٰذِهِ الدَّعْوَةِ التَّامَّةِ وَالصَّلَاةِ الْقَائِمَةِ آتِ مُحَمَّدًا الْوَسِيلَةَ وَالْفَضِيلَةَ وَابْعَثْهُ مَقَامًا مَحْمُودًا الَّذِي وَعَدْتَهُ",
            transliteration = "Allâhümme rabbe hâzihi'd-da'veti't-tâmme ve's-salâti'l-kâime, âti Muhammedeni'l-vesîlete ve'l-fazîlete ve'b'ashü makâmen mahmûdeni'llezî veadteh.",
            meaningTr = "Ey bu eksiksiz davetin ve kılınacak namazın Rabbi olan Allah'ım! Muhammed'e vesileyi ve fazileti ihsan eyle; O'nu vadettiğin Makâm-ı Mahmûd'a ulaştır.",
            meaningEn = "O Allah, Lord of this perfect call and established prayer, grant Muhammad the intercession and favor, and raise him to the praised station You have promised him.",
            reference = "Buhârî, Ezân 8"
        ),
        DuaItem(
            id = "sukur_duasi",
            categoryTr = "Şükür ve Zikir",
            categoryEn = "Gratitude",
            titleTr = "Zikir ve Şükür Yardımı",
            titleEn = "Help in Remembrance",
            arabicText = "اللَّهُمَّ أَعِنِّي عَلَىٰ ذِكْرِكَ وَشُكْرِكَ وَحُسْنِ عِبَادَتِكَ",
            transliteration = "Allâhümme einnî alâ zikrike ve şükrike ve hüsni ibâdetik.",
            meaningTr = "Allah'ım! Seni anmak, Sana şükretmek ve Sana en güzel şekilde ibadet etmek için bana yardım eyle.",
            meaningEn = "O Allah, help me to remember You, to give thanks to You, and to worship You in the best manner.",
            reference = "Ebû Dâvûd, Vitr 26"
        )
    )
}
