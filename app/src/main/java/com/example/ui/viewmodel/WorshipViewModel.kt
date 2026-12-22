package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.VakitApplication
import com.example.data.local.WorshipTrackerState
import com.example.domain.DuaZikirCatalog
import com.example.domain.IslamicContentCatalog
import com.example.model.DhikrPreset
import com.example.model.DuaItem
import com.example.model.KazaPrayerType
import com.example.model.PrayerName
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class WorshipUiState(
    val presets: List<DhikrPreset> = DuaZikirCatalog.dhikrPresets,
    val selectedPreset: DhikrPreset = DuaZikirCatalog.dhikrPresets.first(),
    val currentCount: Int = 0,
    val targetCount: Int = 33,
    val lifetimeCount: Long = 0L,
    val duas: List<DuaItem> = DuaZikirCatalog.dailyDuas,
    val trackerState: WorshipTrackerState = WorshipTrackerState()
)

class WorshipViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as VakitApplication
    private val settingsStore = app.container.settingsDataStore
    private val worshipStore = app.container.worshipRepository
    private val zikirRepo = app.container.zikirRepository

    private val uiSourceFlow = combine(
        settingsStore.preferencesFlow.map { it.selectedDhikrId }.distinctUntilChanged(),
        zikirRepo.sessionsFlow,
        worshipStore.stateFlow
    ) { selectedDhikrId, sessions, tracker ->
        val allPresets = DuaZikirCatalog.dhikrPresets + tracker.customDhikrs
        val sortedPresets = allPresets.sortedByDescending { tracker.favoriteDhikrIds.contains(it.id) }
        val preset = sortedPresets.firstOrNull { it.id == selectedDhikrId }
            ?: sortedPresets.first()
        val session = sessions.firstOrNull { it.dhikrId == preset.id }
        WorshipUiState(
            presets = sortedPresets,
            selectedPreset = preset,
            currentCount = session?.currentCount ?: 0,
            targetCount = session?.targetCount ?: preset.defaultTarget,
            lifetimeCount = session?.lifetimeCount ?: 0L,
            duas = DuaZikirCatalog.dailyDuas,
            trackerState = tracker
        )
    }

    val uiState: StateFlow<WorshipUiState> = uiSourceFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WorshipUiState())

    private suspend fun latestSnapshot(): WorshipUiState = uiSourceFlow.first()

    fun selectPreset(dhikrId: String) {
        viewModelScope.launch {
            settingsStore.updateSelectedDhikrId(dhikrId)
        }
    }

    fun selectPresetFromEsma(esmaId: String, title: String) {
        viewModelScope.launch {
            val number = esmaId.removePrefix("esma_").toIntOrNull()
            val esma = number?.let { n -> IslamicContentCatalog.esma99.firstOrNull { it.number == n } }
            val snapshot = latestSnapshot()
            val existing = snapshot.presets.firstOrNull {
                it.id == esmaId || it.titleTr == title || it.titleEn == title ||
                    (esma != null && (it.titleTr == esma.nameTr || it.titleEn == esma.nameEn))
            }
            if (existing != null && (esma == null || existing.arabicText == esma.arabic)) {
                settingsStore.updateSelectedDhikrId(existing.id)
            } else if (esma != null) {
                val createdId = worshipStore.addCustomDhikr(
                    title = esma.nameTr,
                    target = 33,
                    titleEn = esma.nameEn,
                    arabicText = esma.arabic,
                    transliteration = "Yâ ${esma.nameTr}",
                    meaningTr = esma.meaningTr,
                    meaningEn = esma.meaningEn,
                    preferredId = esmaId
                )
                if (createdId != null) {
                    settingsStore.updateSelectedDhikrId(createdId)
                }
            } else {
                val createdId = worshipStore.addCustomDhikr(title, 33, preferredId = esmaId)
                if (createdId != null) {
                    settingsStore.updateSelectedDhikrId(createdId)
                }
            }
        }
    }

    fun addCustomDhikrAndSelect(title: String, target: Int) {
        viewModelScope.launch {
            val createdId = worshipStore.addCustomDhikr(title, target)
            if (createdId != null) {
                settingsStore.updateSelectedDhikrId(createdId)
            }
        }
    }

    fun deleteCustomDhikr(dhikrId: String) {
        viewModelScope.launch {
            if (latestSnapshot().selectedPreset.id == dhikrId) {
                settingsStore.updateSelectedDhikrId(DuaZikirCatalog.dhikrPresets.first().id)
            }
            worshipStore.deleteCustomDhikr(dhikrId)
        }
    }

    fun toggleFavoriteDhikr(dhikrId: String) {
        viewModelScope.launch { worshipStore.toggleFavoriteDhikr(dhikrId) }
    }

    fun toggleFavoriteDua(duaId: String) {
        viewModelScope.launch { worshipStore.toggleFavoriteDua(duaId) }
    }

    fun toggleDailyPrayer(dateKey: String, prayer: PrayerName) {
        viewModelScope.launch { worshipStore.toggleDailyPrayer(dateKey, prayer) }
    }

    fun markAllDailyPrayers(dateKey: String, prayers: List<PrayerName>) {
        viewModelScope.launch { worshipStore.markAllDailyPrayers(dateKey, prayers) }
    }

    fun adjustKaza(prayer: KazaPrayerType, delta: Int) {
        viewModelScope.launch { worshipStore.adjustKaza(prayer, delta) }
    }

    fun adjustFastingDebt(deltaDebt: Int, deltaCompleted: Int = 0) {
        viewModelScope.launch { worshipStore.adjustFastingDebt(deltaDebt, deltaCompleted) }
    }

    fun addSadaqah(note: String, amount: Double) {
        viewModelScope.launch { worshipStore.addSadaqah(note, amount) }
    }

    fun deleteSadaqah(id: String) {
        viewModelScope.launch { worshipStore.deleteSadaqah(id) }
    }

    fun toggleFridayTask(todayKey: String, taskId: String) {
        viewModelScope.launch { worshipStore.toggleFridayTask(todayKey, taskId) }
    }

    fun setHadithFontScale(scale: Float) {
        viewModelScope.launch { worshipStore.setHadithFontScale(scale) }
    }

    fun increment(onTargetReached: () -> Unit) {
        viewModelScope.launch {
            val state = latestSnapshot()
            val reached = zikirRepo.increment(state.selectedPreset.id, state.targetCount)
            if (reached) onTargetReached()
        }
    }

    fun decrement() {
        viewModelScope.launch {
            zikirRepo.decrement(latestSnapshot().selectedPreset.id)
        }
    }

    fun reset() {
        viewModelScope.launch {
            val state = latestSnapshot()
            zikirRepo.resetCurrent(state.selectedPreset.id, state.targetCount)
        }
    }

    fun setTarget(target: Int) {
        viewModelScope.launch {
            zikirRepo.updateTarget(latestSnapshot().selectedPreset.id, target)
        }
    }
}
