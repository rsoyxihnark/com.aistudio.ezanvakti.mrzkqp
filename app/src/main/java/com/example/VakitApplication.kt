package com.example

import android.app.Application
import androidx.room.Room
import com.example.data.local.SettingsDataStore
import com.example.data.local.VakitDatabase
import com.example.data.local.WorshipDataStore
import com.example.data.network.AlAdhanApi
import com.example.data.network.OverpassApi
import com.example.data.repository.MosqueRepository
import com.example.data.repository.PrayerTimesRepository
import com.example.data.repository.WorshipRepository
import com.example.data.repository.ZikirRepository
import com.example.domain.debugWarn
import com.example.domain.vakitBackgroundScope
import com.example.location.LocationHelper
import com.example.notifications.PrayerAlarmScheduler
import com.example.notifications.PrayerNotificationHelper
import com.example.widgets.VakitWidgetUpdater
import com.squareup.moshi.Moshi
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

class AppContainer(application: Application) {

    private val moshi: Moshi = Moshi.Builder().build()

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .header("User-Agent", "Vakit/${BuildConfig.VERSION_NAME} (Android)")
                .build()
            chain.proceed(request)
        }
        .apply { HttpLoggingHelper.apply(this) }
        .build()

    private val alAdhanApi: AlAdhanApi = Retrofit.Builder()
        .baseUrl("https://api.aladhan.com/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(AlAdhanApi::class.java)

    private val overpassApi: OverpassApi = Retrofit.Builder()
        .baseUrl("https://overpass-api.de/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(OverpassApi::class.java)

    val database: VakitDatabase = Room.databaseBuilder(
        application,
        VakitDatabase::class.java,
        "vakit_database"
    )
        .addMigrations(VakitDatabase.MIGRATION_1_2, VakitDatabase.MIGRATION_2_3)
        .build()

    val settingsDataStore = SettingsDataStore(application)
    val worshipDataStore = WorshipDataStore(application, moshi)
    val worshipRepository = WorshipRepository(database.worshipDao(), worshipDataStore, database.zikirDao())
    val prayerTimesRepository = PrayerTimesRepository(alAdhanApi, database.prayerTimesDao())
    val mosqueRepository = MosqueRepository(overpassApi)
    val zikirRepository = ZikirRepository(database.zikirDao())
    val locationHelper = LocationHelper(application)
    val alarmScheduler = PrayerAlarmScheduler(application)
}

class VakitApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        PrayerNotificationHelper.ensureChannels(this)
        vakitBackgroundScope.launch {
            runCatching { container.worshipRepository.ensureMigrated() }
                .onFailure { err -> debugWarn("VakitApplication", "Legacy worship migration failed", err) }
            runCatching { VakitWidgetUpdater.publishWidgetPreviewsIfSupported(this@VakitApplication) }
                .onFailure { err -> debugWarn("VakitApplication", "Widget preview publishing failed", err) }
        }
    }
}
