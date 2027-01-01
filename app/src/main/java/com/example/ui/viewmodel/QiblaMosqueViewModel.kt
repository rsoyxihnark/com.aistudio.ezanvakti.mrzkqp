package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.VakitApplication
import com.example.domain.AstronomicalPrayerCalculator
import com.example.domain.CityCatalog
import com.example.model.CityOption
import com.example.model.NearbyMosque
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface MosquesUiState {
    data object Loading : MosquesUiState
    data class Success(val mosques: List<NearbyMosque>) : MosquesUiState
    data object Error : MosquesUiState
}

data class QiblaMosqueState(
    val city: CityOption = CityCatalog.defaultCity,
    val qiblaBearingDegrees: Double = AstronomicalPrayerCalculator.calculateQiblaBearing(
        CityCatalog.defaultCity.latitude,
        CityCatalog.defaultCity.longitude
    ),
    val searchRadiusMeters: Int = 3500,
    val mosquesState: MosquesUiState = MosquesUiState.Loading
)

class QiblaMosqueViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as VakitApplication
    private val settingsStore = app.container.settingsDataStore
    private val mosqueRepo = app.container.mosqueRepository
    private val locationHelper = app.container.locationHelper

    private val searchRadiusMeters = MutableStateFlow(3500)
    private val mosquesState = MutableStateFlow<MosquesUiState>(MosquesUiState.Loading)
    private val hasRequestedMosques = MutableStateFlow(false)
    private var fetchJob: Job? = null
    private var activeRequestKey: String? = null

    val uiState: StateFlow<QiblaMosqueState> = combine(
        settingsStore.preferencesFlow.map { it.selectedCity }.distinctUntilChanged(),
        searchRadiusMeters,
        mosquesState
    ) { city, radius, mState ->
        val bearing = AstronomicalPrayerCalculator.calculateQiblaBearing(
            city.latitude,
            city.longitude
        )
        QiblaMosqueState(
            city = city,
            qiblaBearingDegrees = bearing,
            searchRadiusMeters = radius,
            mosquesState = mState
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), QiblaMosqueState())

    private data class MosqueRequest(
        val city: CityOption,
        val languageCode: String,
        val radiusMeters: Int
    )

    private fun requestKey(lat: Double, lon: Double, radiusMeters: Int, languageCode: String): String =
        "${String.format(java.util.Locale.US, "%.4f_%.4f", lat, lon)}_${radiusMeters}_$languageCode"

    init {
        viewModelScope.launch {
            combine(
                settingsStore.preferencesFlow.distinctUntilChanged { a, b ->
                    a.selectedCity.latitude == b.selectedCity.latitude &&
                        a.selectedCity.longitude == b.selectedCity.longitude &&
                        a.language == b.language
                },
                searchRadiusMeters,
                hasRequestedMosques
            ) { prefs, radius, requested ->
                if (requested) MosqueRequest(prefs.selectedCity, prefs.language.code, radius) else null
            }.collect { request ->
                if (request != null) {
                    val key = requestKey(
                        request.city.latitude,
                        request.city.longitude,
                        request.radiusMeters,
                        request.languageCode
                    )
                    if (key == activeRequestKey) return@collect
                    activeRequestKey = key
                    triggerLoadNearbyMosques(
                        lat = request.city.latitude,
                        lon = request.city.longitude,
                        radiusMeters = request.radiusMeters,
                        forceRefresh = false,
                        languageCode = request.languageCode
                    )
                }
            }
        }
    }

    fun ensureMosquesLoaded() {
        hasRequestedMosques.value = true
    }

    fun setSearchRadius(radiusMeters: Int) {
        hasRequestedMosques.value = true
        searchRadiusMeters.value = radiusMeters
    }

    fun refreshMosques() {
        hasRequestedMosques.value = true
        val radius = searchRadiusMeters.value
        fetchJob?.cancel()
        fetchJob = viewModelScope.launch {
            mosquesState.value = MosquesUiState.Loading
            val prefs = settingsStore.preferencesFlow.first()
            val languageCode = prefs.language.code
            val targetCity = if (locationHelper.hasLocationPermission()) {
                locationHelper.fetchCurrentCity(languageCode = languageCode, forceFresh = true)
                    .getOrNull()
                    ?.also { freshCity ->
                        activeRequestKey = requestKey(
                            freshCity.latitude,
                            freshCity.longitude,
                            radius,
                            languageCode
                        )
                        settingsStore.updateLocation(freshCity, isGps = true)
                    } ?: prefs.selectedCity
            } else {
                prefs.selectedCity
            }
            activeRequestKey = requestKey(targetCity.latitude, targetCity.longitude, radius, languageCode)
            loadNearbyMosques(
                lat = targetCity.latitude,
                lon = targetCity.longitude,
                radiusMeters = radius,
                forceRefresh = true,
                languageCode = languageCode
            )
        }
    }

    private fun triggerLoadNearbyMosques(
        lat: Double,
        lon: Double,
        radiusMeters: Int,
        forceRefresh: Boolean = false,
        languageCode: String = "tr"
    ) {
        fetchJob?.cancel()
        fetchJob = viewModelScope.launch {
            loadNearbyMosques(lat, lon, radiusMeters, forceRefresh, languageCode)
        }
    }

    private suspend fun loadNearbyMosques(
        lat: Double,
        lon: Double,
        radiusMeters: Int,
        forceRefresh: Boolean,
        languageCode: String
    ) {
        if (!forceRefresh) {
            val cached = mosqueRepo.getCachedMosques(lat, lon, radiusMeters, languageCode)
            if (cached != null) {
                mosquesState.value = MosquesUiState.Success(cached)
                return
            }
        }
        mosquesState.value = MosquesUiState.Loading
        mosqueRepo.fetchNearbyMosques(lat, lon, radiusMeters, forceRefresh = forceRefresh, languageCode = languageCode)
            .onSuccess { list ->
                mosquesState.value = MosquesUiState.Success(list)
            }
            .onFailure {
                mosquesState.value = MosquesUiState.Error
            }
    }
}
