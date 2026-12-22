# Vakit

**Vakit** (v17.0 / `versionCode 17`), Android için Kotlin ve Jetpack Compose ile geliştirilmiş ezan vakti, kıble pusulası, aylık imsakiye, ibadet takibi ve yakın camiler uygulamasıdır.

## Özellikler

- **Ezan Vakitleri ve Geri Sayım**: Bulunduğunuz şehir veya GPS konumu için günlük 6 vakit (İmsak, Güneş, Öğle, İkindi, Akşam, Yatsı), canlı geri sayım, çevrimdışı eşitleme durumu göstergesi ve günün duası.
- **Çoklu Hesaplama Yöntemi**: Diyanet (13), MWL (3), ISNA (2), Mısır (5), Ümmü'l-Kura (4 · akşam+90 dk yatsı) ve Karaçi (1) metotları Ayarlar ekranından seçilebilir; her metot ayrı önbelleklenir.
- **Aylık İmsakiye**: Aylık vakit tablosu, önbellekli çevrimdışı erişim ve geçmişe kaymayı engelleyen tarih aralığı kontrolü.
- **Kıble Pusulası ve Yakın Camiler**: Sensör tabanlı kıble pusulası ve OpenStreetMap Overpass API üzerinden yakındaki camilerin listelenmesi.
- **İbadet ve Keşfet Araçları**: Zikirmatik, namaz ve kaza takibi, sadaka/zekât yardımcıları, hadis okuma, kısa sureler, Esmaül Hüsna ve dini günler/kandiller takvimi.
- **Bildirimler ve Alarmlar**: Vakit öncesi/anı bildirimleri, ses modu seçenekleri, Android 12+ için isteğe bağlı tam zamanlı alarm (`SCHEDULE_EXACT_ALARM`) desteği ve yeniden başlatma/güncelleme sonrası otomatik yeniden planlama (`BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`, saat/tarih/saat dilimi değişimleri).
- **Ana Ekran Widget'ları**: 2x1 kompakt, 2x2 kare ve 4x2 günlük vakit widget'ları (Doze gecikme korumalı geri sayım).
- **Çoklu Dil ve Tema**: Türkçe ve İngilizce dil desteği; açık/koyu/sistem tema seçenekleri.

## Mimari ve Paket Yapısı

`app/src/main/java/com/example/` altında MVVM katmanları:

- `data/` — Room veritabanı v2 (`VakitDatabase`, `MIGRATION_1_2`, `PrayerTimesDao`, `ZikirDao`, `WorshipDao`), DataStore tercihleri (`SettingsDataStore`, `WorshipDataStore`), Retrofit/OkHttp ağ istemcileri, `PrayerTimesRepository` ve `WorshipRepository`.
- `domain/` — `java.time` tabanlı çevrimdışı astronomik vakit hesaplayıcısı (`AstronomicalPrayerCalculator`), şehir kataloğu (`CityCatalog`) ve dua/zikir/dini gün katalogları.
- `location/` — GPS konum alma ve ters coğrafi kodlama yardımcıları.
- `localization/` — Uygulama içi Türkçe/İngilizce metin sağlayıcıları.
- `model/` — Veri modelleri (`CityOption`, `DailyPrayerTimes`, `CalculationMethod`, `PrayerName`, `AppLanguage`, vb.).
- `notifications/` — Bildirim oluşturucu, alarm zamanlayıcı ve `BroadcastReceiver` sınıfları.
- `widgets/` — 2x1, 2x2, 4x2 `AppWidgetProvider` sınıfları ve vakit geçiş alıcısı.
- `ui/` — Modüler Jetpack Compose ekranları (`ExploreTools*`, `HeroCountdownCard`, `ZikirmatikPane`, `QiblaCompassPane`, vb.), ortak bileşenler, tema ve `ViewModel` sınıfları.

## Veri Kaynakları

- **Namaz Vakitleri**: AlAdhan API (varsayılan `method = 13` Diyanet; MWL, ISNA, Mısır, Ümmü'l-Kura ve Karaçi destekli) ile çevrimiçi çekim ve Room önbelleği; ağ yoksa veya eksik gün varsa `CityOption.timeZoneId` destekli `AstronomicalPrayerCalculator` yedek hesaplaması (yüksek enlemler için açı tabanlı yedek dahil).
- **Yakın Camiler**: OpenStreetMap Overpass API (`node`, `way`, `relation`).

## Teknoloji Yığını

- Kotlin, Jetpack Compose, Material 3, Navigation Compose
- Coroutines & Flow, Lifecycle ViewModel (`collectAsStateWithLifecycle`)
- Room v2 (yıkıcı olmayan geçişler), Preferences DataStore
- Retrofit, OkHttp (yalnızca debug loglama), Moshi (codegen adaptörleri)
- `java.time` (`desugar_jdk_libs:2.1.5`), R8 release küçültme
- Google Play Services Location
- JUnit, Robolectric, Coroutines Test

## İzinler ve Gizlilik

- `INTERNET`, `ACCESS_NETWORK_STATE`: Vakit ve yakın cami verileri için.
- `ACCESS_COARSE_LOCATION`, `ACCESS_FINE_LOCATION`: İsteğe bağlı GPS şehir belirleme ve yakın camiler için.
- `POST_NOTIFICATIONS`: Vakit bildirimleri için.
- `VIBRATE`, `RECEIVE_BOOT_COMPLETED`, `SCHEDULE_EXACT_ALARM`: Alarm ve vakit hatırlatıcılarının güvenilir çalışması için.

Uygulama hesap veya bulut oturumu gerektirmez; ayarlar ve ibadet kayıtları cihazda yerel olarak saklanır.

## Derleme ve Test

- `minSdk`: 24 · `targetSdk`: 36 · `compileSdk`: 36 (minor 1)
- Birim ve Robolectric testlerini çalıştırmak için:

```bash
./gradlew :app:testDebugUnitTest
```

Değişiklik geçmişi için [app/CHANGELOG.md](app/CHANGELOG.md) dosyasına bakın.
