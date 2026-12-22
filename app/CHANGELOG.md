# Değişiklik Günlüğü

## 17.0 (versionCode 17)

### Küçültme, Güvenlik ve Yedekleme
- `logging-interceptor` bağımlılığı `debugImplementation` kapsamına taşındı; `src/debug` ve `src/release` için ayrı `HttpLoggingHelper` eklendi.
- Release derlemelerinde R8 küçültme (`isMinifyEnabled = true`) etkinleştirildi; Moshi adaptörleri, ağ DTO'ları, bildirim ve widget sınıfları için ProGuard kuralları güncellendi.
- `DhikrPreset` ve `SadaqahEntry` modellerine `@JsonClass(generateAdapter = true)` eklendi.
- `vakit_icon_fg_clean.png` simge varlığı 783 KB (1024×1024) boyutundan 216 KB (512×512) boyutuna optimize edildi.
- `backup_rules.xml` ve `data_extraction_rules.xml` yapılandırılarak DataStore tercihleri ve Room veritabanı (`vakit_database` + WAL/SHM) bulut yedekleme ve cihaz aktarımına dâhil edildi.

### Mimari ve Bakım Kolaylığı
- Büyük ekran dosyaları modüler dosyalara bölündü: `ExploreToolsScreens.kt` (5 dosya: dini, takip, finans, içerik, medya), `TodayScreen.kt` (+ `HeroCountdownCard.kt`, `TodayPrayerListComponents.kt`), `WorshipScreen.kt` (+ `ZikirmatikPane.kt`, `DailyDuasPane.kt`) ve `QiblaMosquesScreen.kt` (+ `QiblaCompassPane.kt`, `NearbyMosquesPane.kt`).
- `desugar_jdk_libs:2.1.5` ile `java.time` (`LocalDate`, `LocalDateTime`, `LocalTime`, `YearMonth`, `ZoneId`, `Instant`) geçişi tamamlandı (mevcut test uyumluluğu için `isoWeekdayFromCalendarDay` korundu).
- `HeroCountdownCard`, `ZikirmatikPane` ve `QiblaCompassPane` çizimlerinde `drawWithCache` fırça önbelleklemesi uygulandı; `ExploreScreen` ve `ExploreToolsTrackersScreens` gece yarısı tarih kayması giderildi.

### Veritabanı, Hesaplama Yöntemleri ve Dayanıklılık
- `VakitDatabase` `version = 2` seviyesine yükseltildi ve yıkıcı olmayan `MIGRATION_1_2` eklendi. Büyüyen ibadet kayıtları (`completed_prayers`, `kaza_counts`, `sadaqah_entries`, `custom_dhikrs`) `WorshipRepository` üzerinden Room tablolarına taşındı; eski DataStore JSON kayıtları ilk açılışta tek seferlik ve güvenli biçimde içe aktarılır.
- Yapılandırılabilir hesaplama yöntemleri (`CalculationMethod`: Diyanet, MWL, ISNA, Mısır, Ümmü'l-Kura, Karaçi) hem çevrimiçi API sorgusuna hem çevrimdışı astronomik hesaplayıcıya eklendi; Ayarlar ekranına seçim çipleri konuldu ve metot önbellekleri izole edildi. Ümmü'l-Kura için akşamdan 90 dk sonra sabit yatsı kuralı desteklenir.
- `PrayerTimesRepository.offlineSyncFailedFlow` üzerinden API eşitleme hataları `HomeUiState.isOfflineSyncFailed` aracılığıyla ana kartta zarif bir çevrimdışı simgesiyle gösterilir.
- Doze gecikmeleri sonrasında widget `Chronometer` sayacının negatif saymaması için gecikme koruması (`00:00` ve 5 sn sonra yeniden deneme) eklendi.

## 16.0 (versionCode 16)

### Performans ve İyileştirmeler
- `QiblaMosquesScreen`: Pusula sensör akışına `0.25°` dahili ölü bölge (dead-band) eklendi; cihaz sabitken ~50 Hz gereksiz Compose yeniden çizimleri önlendi. Çizim döngüsündeki 160+ `cos`/`sin` çağrısı ve `dp.toPx()` dönüşümleri önceden hesaplanan birim tablolara taşındı.
- `PrayerViewModel`: 1 Hz geri sayım sayacı için `CountdownWindow` önbelleği eklendi; `Calendar`, kıble açısı, günün duası ve sıradaki bildirim taraması yalnızca vakit penceresi, ayar, tarih veya cihaz saat dilimi değiştiğinde yeniden hesaplanır. `localDayKey` hesabı `TimeZone.getDefault().getOffset(nowMillis)` ve `Math.floorDiv` ile DST güvenli hâle getirildi.
- `IslamicStarOrnament` (`VakitComponents.kt`): Her çizimde yeni `Path` ayrılması ve 16 trigonometrik çağrı kaldırıldı; birim `cos`/`sin` tabloları ve `remember` edilen `Path` kullanılıyor.
- `PrayerTimesRepository`: `monthMutexes` eşlemi 48 kaydı aştığında kilitsiz eski girdiler temizlenerek sınırsız bellek büyümesi engellendi.

### Dokümantasyon
- Proje kök dizinine mimari, özellikler, derleme/test komutları ve veri kaynaklarını özetleyen `README.md` eklendi.

## 15.0 (versionCode 15)

### Düzeltmeler
- Regaib Kandili tarihi Diyanet takvimine uygun olarak Recep ayının ilk Perşembesi olacak şekilde düzeltildi (`IslamicContentCatalog.isRegaibDay`).
- Ezan Duası metni, okunuşu ve Türkçe/İngilizce anlamı Buhârî 614 sonuna göre tamamlandı.
- Çevrimdışı astronomik hesaplama şehirlerin IANA saat dilimini (`CityOption.timeZoneId`) kullanır.
- Yüksek enlemlerde (`|lat| > 66°` veya alacakaranlık olmayan yaz günleri) İmsak ve Yatsı için açı tabanlı yedek yöntem eklendi.
- `PrayerTimesRepository.observeMonth` kısmi önbellekte eksik günleri çevrimdışı hesapla tamamlar.
- `PrayerTimesDao.deleteBeforeDate` önbellek temizliğini güncelleme zamanı yerine `dateKey` tarihine göre yapar.
- API'den gelen bozuk saat dizgeleri (`cleanTimeOrNull`) önbelleğe yazılmaz; geçersiz saatler `00:00` olarak yorumlanmaz.
- Uygulama güncellemelerinden sonra (`ACTION_MY_PACKAGE_REPLACED`) namaz alarmları ve widget geçişleri otomatik yeniden planlanır.
- Arka plan bildirim ve widget `BroadcastReceiver` coroutine'leri beklenmedik I/O istisnalarında sürecin çökmesine karşı korundu.
- Android 12+ cihazlarda `SCHEDULE_EXACT_ALARM` izni bildirildi ve Ayarlar ekranına isteğe bağlı izin düğmesi eklendi.
- Yurt dışı GPS ters coğrafi kodlamasında eyalet/bölge yerine şehir adı (`locality`) önceliklendirildi; Türkiye'de il adı (`adminArea`) korundu.
- Yakın cami Overpass sorgusuna `relation` desteği eklendi, sonuç sınırı `120` yapıldı ve isim tekilleştirmesi Türkçe aramayla uyumlu hâle getirildi.
- `WorshipDataStore` bozuk JSON kaydını yeni yazmalarla kalıcı silmez, 60 kaydı aşan sadaka tutarlarını `sadaqahArchivedTotal` alanında korur ve `hadithFontScale` değerini okurken sınırlandırır.
- `WorshipViewModel` mutasyonları eski `uiState.value` yerine güncel akış anlık görüntüsünü okur.
- `PrayerViewModel.setCalendarMonth` yenileme göstergesi yarış durumu tek yönlü sayaçla giderildi.
- 4x2 widget önizleme yazım hatası (`İmsaka` → `İmsağa`) düzeltildi.
- İngilizce sistem dili için `res/values-en/strings.xml` eklendi ve bildirim vurgu rengi kaynak dosyasına taşındı.
- Zekât ve Sadaka ekranlarına Türkçe modda `TL` birimi eklendi.
- `QiblaMosqueState` varsayılan değerleri `CityCatalog.defaultCity` üzerinden hesaplanır.

### Temizlik
- Kullanılmayan `img_hero_arch.jpg` (949 KB), şablon renkler (`purple_*`, `teal_*`) ve `ExampleUnitTest.kt` kaldırıldı.
- `IslamicContentCatalog.esmaUlHusna` `private` yapıldı; `ReligiousDayEvent` `hijriLabel` tek alana indirgendi.
