package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AccentPreset
import com.example.data.local.SettingsStore
import com.example.data.local.ThemeMode
import com.example.data.local.UserSettings
import com.example.data.repository.LibraryRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
  private val settingsStore: SettingsStore,
  private val libraryRepository: LibraryRepository,
) : ViewModel() {

  val settingsState: StateFlow<UserSettings> =
    settingsStore.settingsFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = UserSettings(),
    )

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch { settingsStore.setThemeMode(mode) }
  }

  fun setAccentPreset(preset: AccentPreset) {
    viewModelScope.launch { settingsStore.setAccentPreset(preset) }
  }

  fun setAutoplayNextEpisode(enabled: Boolean) {
    viewModelScope.launch { settingsStore.setAutoplayNextEpisode(enabled) }
  }

  fun setPreferredQuality(quality: String) {
    viewModelScope.launch { settingsStore.setPreferredQuality(quality) }
  }

  fun clearWatchHistory() {
    viewModelScope.launch { libraryRepository.clearWatchHistory() }
  }

  fun clearFavorites() {
    viewModelScope.launch { libraryRepository.clearFavorites() }
  }
}
