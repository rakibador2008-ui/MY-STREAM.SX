package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.SettingsStore
import com.example.data.repository.LibraryRepository
import com.example.data.repository.MediaCatalogRepository
import com.example.data.repository.RepoManagerRepository
import com.example.data.repository.WatchProgressItem
import com.example.model.HomeFeed
import com.example.model.MediaCategoryFilter
import com.example.model.MediaSummary
import com.example.model.ProviderManifest
import com.example.model.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
  val enabledProviders: List<ProviderManifest> = emptyList(),
  val selectedProviderId: String? = null,
  val selectedCategory: MediaCategoryFilter = MediaCategoryFilter.ALL,
  val feedState: UiState<HomeFeed> = UiState.Loading,
  val continueWatching: List<WatchProgressItem> = emptyList(),
  val favorites: List<MediaSummary> = emptyList(),
  val providerWarnings: List<String> = emptyList(),
  val isRefreshing: Boolean = false,
)

class HomeViewModel(
  private val repoManagerRepository: RepoManagerRepository,
  private val catalogRepository: MediaCatalogRepository,
  private val libraryRepository: LibraryRepository,
  private val settingsStore: SettingsStore,
) : ViewModel() {

  private val selectedCategory = MutableStateFlow(MediaCategoryFilter.ALL)
  private val feedState = MutableStateFlow<UiState<HomeFeed>>(UiState.Loading)
  private val providerWarnings = MutableStateFlow<List<String>>(emptyList())
  private val isRefreshing = MutableStateFlow(false)

  val uiState: StateFlow<HomeUiState> =
    combine(
      repoManagerRepository.enabledProvidersFlow,
      settingsStore.settingsFlow,
      selectedCategory,
      feedState,
      libraryRepository.watchHistoryFlow,
      libraryRepository.favoritesFlow,
      providerWarnings,
      isRefreshing,
    ) { values ->
      @Suppress("UNCHECKED_CAST")
      val enabled = values[0] as List<ProviderManifest>
      val settings = values[1] as com.example.data.local.UserSettings
      val category = values[2] as MediaCategoryFilter
      val feed = values[3] as UiState<HomeFeed>
      val history = values[4] as List<WatchProgressItem>
      val favorites = values[5] as List<MediaSummary>
      val warnings = values[6] as List<String>
      val refreshing = values[7] as Boolean

      HomeUiState(
        enabledProviders = enabled,
        selectedProviderId = settings.selectedHomeProviderId,
        selectedCategory = category,
        feedState = feed,
        continueWatching = history.take(10),
        favorites = favorites.take(12),
        providerWarnings = warnings,
        isRefreshing = refreshing,
      )
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = HomeUiState(),
    )

  init {
    viewModelScope.launch {
      combine(
        repoManagerRepository.enabledProvidersFlow,
        settingsStore.settingsFlow,
        selectedCategory,
      ) { enabled, settings, category ->
        Triple(
          enabled.map { "${it.id}:${it.version}" },
          settings.selectedHomeProviderId,
          category,
        )
      }
        .distinctUntilChanged()
        .collect { (enabledKeys, selectedId, category) ->
          if (enabledKeys.isEmpty()) {
            feedState.value = UiState.Empty("No active providers. Add a repository or enable a provider in Extensions.")
            providerWarnings.value = emptyList()
          } else {
            loadFeedInternal(selectedId, category)
          }
        }
    }
  }

  fun refresh() {
    viewModelScope.launch {
      val enabled = uiState.value.enabledProviders
      if (enabled.isEmpty()) {
        feedState.value = UiState.Empty("No active providers enabled.")
        return@launch
      }
      isRefreshing.value = true
      loadFeedInternal(uiState.value.selectedProviderId, uiState.value.selectedCategory)
      isRefreshing.value = false
    }
  }

  fun selectHomeProvider(providerId: String?) {
    viewModelScope.launch {
      settingsStore.setSelectedHomeProviderId(providerId)
    }
  }

  fun selectCategory(category: MediaCategoryFilter) {
    selectedCategory.value = category
  }

  fun toggleFavorite(summary: MediaSummary) {
    viewModelScope.launch {
      libraryRepository.toggleFavorite(summary)
    }
  }

  private suspend fun loadFeedInternal(
    selectedProviderId: String?,
    category: MediaCategoryFilter,
  ) {
    feedState.value = UiState.Loading
    val categoryArg = if (category == MediaCategoryFilter.ALL) null else category.id
    val res = catalogRepository.loadHomeFeed(
      selectedProviderId = selectedProviderId,
      category = categoryArg,
    )
    if (res.isSuccess) {
      val aggregated = res.getOrThrow()
      providerWarnings.value = aggregated.providerErrors
      val f = aggregated.feed
      val hasAny = f.featured.isNotEmpty() ||
        f.trending.isNotEmpty() ||
        f.recentlyAdded.isNotEmpty() ||
        f.movies.isNotEmpty() ||
        f.series.isNotEmpty() ||
        f.anime.isNotEmpty() ||
        f.asianDrama.isNotEmpty()
      feedState.value = if (hasAny) {
        UiState.Success(f)
      } else {
        UiState.Empty("No catalog items matched '${category.label}' in the selected source.")
      }
    } else {
      feedState.value = UiState.Error(
        res.exceptionOrNull()?.message ?: "Failed to load content from enabled providers."
      )
    }
  }
}
