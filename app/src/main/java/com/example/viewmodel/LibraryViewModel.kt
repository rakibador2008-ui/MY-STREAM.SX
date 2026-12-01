package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.RecentProviderEntity
import com.example.data.repository.LibraryRepository
import com.example.data.repository.WatchProgressItem
import com.example.model.MediaSummary
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LibraryUiState(
  val favorites: List<MediaSummary> = emptyList(),
  val watchHistory: List<WatchProgressItem> = emptyList(),
  val recentProviders: List<RecentProviderEntity> = emptyList(),
)

class LibraryViewModel(
  private val libraryRepository: LibraryRepository,
) : ViewModel() {

  val uiState: StateFlow<LibraryUiState> =
    combine(
      libraryRepository.favoritesFlow,
      libraryRepository.watchHistoryFlow,
      libraryRepository.recentProvidersFlow,
    ) { favorites, history, recentProviders ->
      LibraryUiState(
        favorites = favorites,
        watchHistory = history,
        recentProviders = recentProviders,
      )
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = LibraryUiState(),
    )

  fun toggleFavorite(summary: MediaSummary) {
    viewModelScope.launch { libraryRepository.toggleFavorite(summary) }
  }

  fun removeWatchHistory(mediaKey: String) {
    viewModelScope.launch { libraryRepository.removeWatchHistory(mediaKey) }
  }

  fun clearHistory() {
    viewModelScope.launch { libraryRepository.clearWatchHistory() }
  }
}
