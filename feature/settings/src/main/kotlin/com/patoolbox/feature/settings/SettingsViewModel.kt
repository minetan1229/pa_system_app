package com.patoolbox.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.patoolbox.core.data.UserPreferencesRepository
import com.patoolbox.core.model.ConsoleType
import com.patoolbox.core.model.ExperienceLevel
import com.patoolbox.core.model.FieldProfile
import com.patoolbox.core.model.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val profile: FieldProfile = FieldProfile.Default,
    val keepScreenOnWhileMeasuring: Boolean = true,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val userPreferencesRepository: UserPreferencesRepository,
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = userPreferencesRepository.preferences
        .map { preferences ->
            SettingsUiState(
                themeMode = preferences.themeMode,
                profile = preferences.profile,
                keepScreenOnWhileMeasuring = preferences.keepScreenOnWhileMeasuring,
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = SettingsUiState(),
        )

    fun onThemeModeChange(mode: ThemeMode) {
        viewModelScope.launch { userPreferencesRepository.setThemeMode(mode) }
    }

    fun onExperienceLevelChange(level: ExperienceLevel) {
        viewModelScope.launch { userPreferencesRepository.setExperienceLevel(level) }
    }

    fun onConsoleTypeChange(console: ConsoleType) {
        viewModelScope.launch { userPreferencesRepository.setConsoleType(console) }
    }

    fun onKeepScreenOnChange(enabled: Boolean) {
        viewModelScope.launch {
            userPreferencesRepository.setKeepScreenOnWhileMeasuring(enabled)
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
