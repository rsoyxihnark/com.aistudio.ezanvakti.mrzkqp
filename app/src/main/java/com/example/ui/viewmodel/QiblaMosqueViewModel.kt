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

    private val searchRadiusMeters = MutableStateFlow(3500)
    private val mosquesState = MutableStateFlow<MosquesUiState>(MosquesUiState.Loading)
    private val hasRequestedMosques = MutableStateFlow(false)
    private val refreshNonce = MutableStateFlow(0)
    private var fetchJob: Job? = null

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
        val radiusMeters: Int,
        val nonce: Int
    )

    init {
        viewModelScope.launch {
            var lastHandledNonce = 0
            combine(
                settingsStore.preferencesFlow.distinctUntilChanged { a, b ->
                    a.selectedCity.latitude == b.selectedCity.latitude &&
                        a.selectedCity.longitude == b.selectedCity.longitude &&
                        a.language == b.language
                },
                searchRadiusMeters,
                hasRequestedMosques,
                refreshNonce
            ) { prefs, radius, requested, nonce ->
                if (requested) MosqueRequest(prefs.selectedCity, prefs.language.code, radius, nonce) else null
            }.collect { request ->
                if (request != null) {
                    val forceRefresh = request.nonce > lastHandledNonce
                    lastHandledNonce = request.nonce
                    triggerLoadNearbyMosques(
                        lat = request.city.latitude,
                        lon = request.city.longitude,
                        radiusMeters = request.radiusMeters,
                        forceRefresh = forceRefresh,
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
        refreshNonce.value += 1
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
            if (!forceRefresh) {
                val cached = mosqueRepo.getCachedMosques(lat, lon, radiusMeters, languageCode)
                if (cached != null) {
                    mosquesState.value = MosquesUiState.Success(cached)
                    return@launch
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
}
