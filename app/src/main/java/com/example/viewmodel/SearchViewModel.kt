package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.LibraryRepository
import com.example.data.repository.MediaCatalogRepository
import com.example.data.repository.RepoManagerRepository
import com.example.model.MediaCategoryFilter
import com.example.model.MediaType
import com.example.model.ProviderManifest
import com.example.model.UiState
import com.example.provider.ProviderSearchGroup
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SearchUiState(
  val query: String = "",
  val filter: MediaCategoryFilter = MediaCategoryFilter.ALL,
  val enabledProviders: List<ProviderManifest> = emptyList(),
  val searchHistory: List<String> = emptyList(),
  val resultsState: UiState<List<ProviderSearchGroup>>? = null,
)

class SearchViewModel(
  private val catalogRepository: MediaCatalogRepository,
  private val repoManagerRepository: RepoManagerRepository,
  private val libraryRepository: LibraryRepository,
) : ViewModel() {

  private val query = MutableStateFlow("")
  private val filter = MutableStateFlow(MediaCategoryFilter.ALL)
  private val rawResultsState = MutableStateFlow<UiState<List<ProviderSearchGroup>>?>(null)
  private var activeSearchJob: Job? = null

  val uiState: StateFlow<SearchUiState> =
    combine(
      query,
      filter,
      repoManagerRepository.enabledProvidersFlow,
      libraryRepository.searchHistoryFlow,
      rawResultsState,
    ) { q, f, providers, history, results ->
      val filteredResults =
        if (results is UiState.Success) {
          val filteredGroups = results.data.map { group ->
            val items = when (f) {
              MediaCategoryFilter.ALL -> group.results
              MediaCategoryFilter.MOVIES -> group.results.filter { it.mediaType == MediaType.MOVIE }
              MediaCategoryFilter.SERIES -> group.results.filter { it.mediaType == MediaType.SERIES }
              MediaCategoryFilter.ANIME -> group.results.filter { item ->
                item.categoryTag == MediaCategoryFilter.ANIME.label ||
                  item.genres.any { it.id.equals("anime", true) || it.name.equals("anime", true) }
              }
              MediaCategoryFilter.ASIAN_DRAMA -> group.results.filter { item ->
                item.categoryTag == MediaCategoryFilter.ASIAN_DRAMA.label ||
                  item.genres.any { it.id.equals("asian_drama", true) || it.name.contains("drama", true) }
              }
            }
            group.copy(results = items)
          }.filter { it.results.isNotEmpty() || it.errorMessage != null }

          if (filteredGroups.isEmpty()) {
            UiState.Empty("No matching results found for '$q' in ${f.label}.")
          } else {
            UiState.Success(filteredGroups)
          }
        } else {
          results
        }

      SearchUiState(
        query = q,
        filter = f,
        enabledProviders = providers,
        searchHistory = history,
        resultsState = filteredResults,
      )
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = SearchUiState(),
    )

  fun updateQuery(newQuery: String) {
    query.value = newQuery
    activeSearchJob?.cancel()
    val trimmed = newQuery.trim()
    if (trimmed.isEmpty()) {
      rawResultsState.value = null
      return
    }
    if (uiState.value.enabledProviders.isEmpty()) {
      rawResultsState.value = UiState.Error("No enabled providers. Enable at least one provider in Extensions.")
      return
    }
    activeSearchJob = viewModelScope.launch {
      delay(220)
      runSearchInternal(trimmed, saveToHistory = false)
    }
  }

  fun selectFilter(newFilter: MediaCategoryFilter) {
    filter.value = newFilter
  }

  fun submitSearch(overrideQuery: String? = null) {
    val searchTerm = (overrideQuery ?: query.value).trim()
    if (overrideQuery != null) {
      query.value = searchTerm
    }
    if (searchTerm.isEmpty()) {
      rawResultsState.value = null
      return
    }
    if (uiState.value.enabledProviders.isEmpty()) {
      rawResultsState.value = UiState.Error("No enabled providers. Enable at least one provider in Extensions.")
      return
    }

    activeSearchJob?.cancel()
    activeSearchJob = viewModelScope.launch {
      runSearchInternal(searchTerm, saveToHistory = true)
    }
  }

  private suspend fun runSearchInternal(searchTerm: String, saveToHistory: Boolean) {
    rawResultsState.value = UiState.Loading
    if (saveToHistory) {
      libraryRepository.recordSearchQuery(searchTerm)
    }
    val groups = catalogRepository.searchGlobal(searchTerm)
    val hasAnyItemOrError = groups.any { it.results.isNotEmpty() || it.errorMessage != null }
    rawResultsState.value = if (!hasAnyItemOrError) {
      UiState.Empty("No matching titles found across ${groups.size} provider(s).")
    } else {
      UiState.Success(groups)
    }
  }

  fun deleteHistoryQuery(q: String) {
    viewModelScope.launch {
      libraryRepository.deleteSearchQuery(q)
    }
  }

  fun clearSearchHistory() {
    viewModelScope.launch {
      libraryRepository.clearSearchHistory()
    }
  }
}
