package com.example.domain

import com.example.model.CityOption

object CityCatalog {
    val defaultCity = CityOption(
        name = "İstanbul",
        region = "İstanbul",
        country = "Türkiye",
        latitude = 41.0082,
        longitude = 28.9784,
        isTurkishProvince = true,
        timeZoneId = "Europe/Istanbul"
    )

    val turkishProvinces: List<CityOption> = listOf(
        CityOption("Adana", "Adana", "Türkiye", 37.0000, 35.3213),
        CityOption("Adıyaman", "Adıyaman", "Türkiye", 37.7648, 38.2786),
        CityOption("Afyonkarahisar", "Afyonkarahisar", "Türkiye", 38.7507, 30.5567),
        CityOption("Ağrı", "Ağrı", "Türkiye", 39.7191, 43.0503),
        CityOption("Amasya", "Amasya", "Türkiye", 40.6499, 35.8353),
        CityOption("Ankara", "Ankara", "Türkiye", 39.9334, 32.8597),
        CityOption("Antalya", "Antalya", "Türkiye", 36.8969, 30.7133),
        CityOption("Artvin", "Artvin", "Türkiye", 41.1828, 41.8183),
        CityOption("Aydın", "Aydın", "Türkiye", 37.8560, 27.8416),
        CityOption("Balıkesir", "Balıkesir", "Türkiye", 39.6484, 27.8826),
        CityOption("Bilecik", "Bilecik", "Türkiye", 40.1451, 29.9799),
        CityOption("Bingöl", "Bingöl", "Türkiye", 38.8855, 40.4966),
        CityOption("Bitlis", "Bitlis", "Türkiye", 38.4006, 42.1095),
        CityOption("Bolu", "Bolu", "Türkiye", 40.7350, 31.6061),
        CityOption("Burdur", "Burdur", "Türkiye", 37.7203, 30.2908),
        CityOption("Bursa", "Bursa", "Türkiye", 40.1885, 29.0610),
        CityOption("Çanakkale", "Çanakkale", "Türkiye", 40.1553, 26.4142),
        CityOption("Çankırı", "Çankırı", "Türkiye", 40.6013, 33.6134),
        CityOption("Çorum", "Çorum", "Türkiye", 40.5506, 34.9556),
        CityOption("Denizli", "Denizli", "Türkiye", 37.7765, 29.0864),
        CityOption("Diyarbakır", "Diyarbakır", "Türkiye", 37.9144, 40.2306),
        CityOption("Edirne", "Edirne", "Türkiye", 41.6771, 26.5557),
        CityOption("Elazığ", "Elazığ", "Türkiye", 38.6810, 39.2264),
        CityOption("Erzincan", "Erzincan", "Türkiye", 39.7500, 39.5000),
        CityOption("Erzurum", "Erzurum", "Türkiye", 39.9000, 41.2700),
        CityOption("Eskişehir", "Eskişehir", "Türkiye", 39.7767, 30.5206),
        CityOption("Gaziantep", "Gaziantep", "Türkiye", 37.0662, 37.3833),
        CityOption("Giresun", "Giresun", "Türkiye", 40.9128, 38.3895),
        CityOption("Gümüşhane", "Gümüşhane", "Türkiye", 40.4603, 39.4814),
        CityOption("Hakkâri", "Hakkâri", "Türkiye", 37.5833, 43.7333),
        CityOption("Hatay", "Antakya", "Türkiye", 36.2023, 36.1613),
        CityOption("Isparta", "Isparta", "Türkiye", 37.7648, 30.5566),
        CityOption("Mersin", "Mersin", "Türkiye", 36.8121, 34.6415),
        CityOption("İstanbul", "İstanbul", "Türkiye", 41.0082, 28.9784),
        CityOption("İzmir", "İzmir", "Türkiye", 38.4237, 27.1428),
        CityOption("Kars", "Kars", "Türkiye", 40.6167, 43.1000),
        CityOption("Kastamonu", "Kastamonu", "Türkiye", 41.3887, 33.7827),
        CityOption("Kayseri", "Kayseri", "Türkiye", 38.7312, 35.4787),
        CityOption("Kırklareli", "Kırklareli", "Türkiye", 41.7333, 27.2167),
        CityOption("Kırşehir", "Kırşehir", "Türkiye", 39.1425, 34.1709),
        CityOption("Kocaeli", "İzmit", "Türkiye", 40.7654, 29.9408),
        CityOption("Konya", "Konya", "Türkiye", 37.8746, 32.4932),
        CityOption("Kütahya", "Kütahya", "Türkiye", 39.4167, 29.9833),
        CityOption("Malatya", "Malatya", "Türkiye", 38.3552, 38.3095),
        CityOption("Manisa", "Manisa", "Türkiye", 38.6191, 27.4289),
        CityOption("Kahramanmaraş", "Kahramanmaraş", "Türkiye", 37.5858, 36.9371),
        CityOption("Mardin", "Mardin", "Türkiye", 37.3212, 40.7245),
        CityOption("Muğla", "Muğla", "Türkiye", 37.2153, 28.3636),
        CityOption("Muş", "Muş", "Türkiye", 38.9462, 41.7539),
        CityOption("Nevşehir", "Nevşehir", "Türkiye", 38.6244, 34.7239),
        CityOption("Niğde", "Niğde", "Türkiye", 37.9667, 34.6833),
        CityOption("Ordu", "Ordu", "Türkiye", 40.9839, 37.8764),
        CityOption("Rize", "Rize", "Türkiye", 41.0201, 40.5234),
        CityOption("Sakarya", "Adapazarı", "Türkiye", 40.7569, 30.3783),
        CityOption("Samsun", "Samsun", "Türkiye", 41.2867, 36.3300),
        CityOption("Siirt", "Siirt", "Türkiye", 37.9333, 41.9500),
        CityOption("Sinop", "Sinop", "Türkiye", 42.0231, 35.1531),
        CityOption("Sivas", "Sivas", "Türkiye", 39.7477, 37.0179),
        CityOption("Tekirdağ", "Tekirdağ", "Türkiye", 40.9833, 27.5167),
        CityOption("Tokat", "Tokat", "Türkiye", 40.3167, 36.5500),
        CityOption("Trabzon", "Trabzon", "Türkiye", 41.0027, 39.7168),
        CityOption("Tunceli", "Tunceli", "Türkiye", 39.1079, 39.5401),
        CityOption("Şanlıurfa", "Şanlıurfa", "Türkiye", 37.1591, 38.7969),
        CityOption("Uşak", "Uşak", "Türkiye", 38.6823, 29.4082),
        CityOption("Van", "Van", "Türkiye", 38.4891, 43.4089),
        CityOption("Yozgat", "Yozgat", "Türkiye", 39.8181, 34.8147),
        CityOption("Zonguldak", "Zonguldak", "Türkiye", 41.4564, 31.7987),
        CityOption("Aksaray", "Aksaray", "Türkiye", 38.3687, 34.0370),
        CityOption("Bayburt", "Bayburt", "Türkiye", 40.2552, 40.2249),
        CityOption("Karaman", "Karaman", "Türkiye", 37.1759, 33.2287),
        CityOption("Kırıkkale", "Kırıkkale", "Türkiye", 39.8468, 33.5153),
        CityOption("Batman", "Batman", "Türkiye", 37.8812, 41.1351),
        CityOption("Şırnak", "Şırnak", "Türkiye", 37.4187, 42.4918),
        CityOption("Bartın", "Bartın", "Türkiye", 41.6344, 32.3375),
        CityOption("Ardahan", "Ardahan", "Türkiye", 41.1105, 42.7022),
        CityOption("Iğdır", "Iğdır", "Türkiye", 39.9167, 44.0333),
        CityOption("Yalova", "Yalova", "Türkiye", 40.6500, 29.2667),
        CityOption("Karabük", "Karabük", "Türkiye", 41.2061, 32.6204),
        CityOption("Kilis", "Kilis", "Türkiye", 36.7184, 37.1212),
        CityOption("Osmaniye", "Osmaniye", "Türkiye", 37.0742, 36.2478),
        CityOption("Düzce", "Düzce", "Türkiye", 40.8438, 31.1565)
    ).map { it.copy(timeZoneId = "Europe/Istanbul") }

    val worldCities: List<CityOption> = listOf(
        CityOption("Mekke", "Makkah", "Saudi Arabia", 21.4225, 39.8262, false, "Asia/Riyadh"),
        CityOption("Medine", "Madinah", "Saudi Arabia", 24.4672, 39.6111, false, "Asia/Riyadh"),
        CityOption("Kudüs", "Jerusalem", "Palestine", 31.7767, 35.2345, false, "Asia/Jerusalem"),
        CityOption("Lefkoşa", "Nicosia", "KKTC", 35.1856, 33.3823, false, "Asia/Nicosia"),
        CityOption("Bakü", "Baku", "Azerbaijan", 40.4093, 49.8671, false, "Asia/Baku"),
        CityOption("Saraybosna", "Sarajevo", "Bosnia", 43.8563, 18.4131, false, "Europe/Sarajevo"),
        CityOption("Berlin", "Berlin", "Germany", 52.5200, 13.4050, false, "Europe/Berlin"),
        CityOption("Köln", "Cologne", "Germany", 50.9375, 6.9603, false, "Europe/Berlin"),
        CityOption("Münih", "Munich", "Germany", 48.1351, 11.5820, false, "Europe/Berlin"),
        CityOption("Viyana", "Vienna", "Austria", 48.2082, 16.3738, false, "Europe/Vienna"),
        CityOption("Amsterdam", "Amsterdam", "Netherlands", 52.3676, 4.9041, false, "Europe/Amsterdam"),
        CityOption("Paris", "Paris", "France", 48.8566, 2.3522, false, "Europe/Paris"),
        CityOption("Londra", "London", "United Kingdom", 51.5072, -0.1276, false, "Europe/London"),
        CityOption("New York", "New York", "USA", 40.7128, -74.0060, false, "America/New_York")
    )

    val allCities: List<CityOption> = turkishProvinces + worldCities

    val popularCities: List<CityOption> by lazy {
        val names = listOf("İstanbul", "Ankara", "İzmir", "Bursa", "Konya", "Mekke", "Medine", "Kudüs")
        names.mapNotNull { target -> allCities.firstOrNull { it.name == target } }
    }
}
