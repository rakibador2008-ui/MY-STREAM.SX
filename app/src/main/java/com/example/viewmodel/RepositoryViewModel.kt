package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.RepoManagerRepository
import com.example.model.BuiltInRepoPreset
import com.example.model.ProviderManifest
import com.example.model.RepositoryRecord
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface RepoOperationState {
  data object Idle : RepoOperationState
  data class Loading(val message: String) : RepoOperationState
  data class Success(val message: String) : RepoOperationState
  data class Error(val message: String) : RepoOperationState
}

data class RepositoryManagerUiState(
  val repositories: List<RepositoryRecord> = emptyList(),
  val allProviders: List<ProviderManifest> = emptyList(),
  val searchQuery: String = "",
  val builtInPresets: List<BuiltInRepoPreset> = emptyList(),
  val operationState: RepoOperationState = RepoOperationState.Idle,
) {
  val filteredRepositories: List<RepositoryRecord>
    get() {
      val q = searchQuery.trim().lowercase()
      if (q.isEmpty()) return repositories
      return repositories.filter { repo ->
        repo.name.lowercase().contains(q) ||
          repo.description.lowercase().contains(q) ||
          repo.url.lowercase().contains(q) ||
          repo.author.lowercase().contains(q)
      }
    }

  val totalDownloadedCount: Int get() = allProviders.size
  val totalEnabledCount: Int get() = allProviders.count { it.isEnabled }
  val totalDisabledCount: Int get() = allProviders.count { it.isInstalled && !it.isEnabled }
}

class RepositoryViewModel(
  private val repoManagerRepository: RepoManagerRepository,
) : ViewModel() {

  private val searchQuery = MutableStateFlow("")
  private val operationState = MutableStateFlow<RepoOperationState>(RepoOperationState.Idle)

  val uiState: StateFlow<RepositoryManagerUiState> =
    combine(
      repoManagerRepository.repositoriesFlow,
      repoManagerRepository.allProvidersFlow,
      searchQuery,
      operationState,
    ) { repos, providers, query, opState ->
      RepositoryManagerUiState(
        repositories = repos,
        allProviders = providers,
        searchQuery = query,
        builtInPresets = repoManagerRepository.builtInPresets,
        operationState = opState,
      )
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = RepositoryManagerUiState(builtInPresets = repoManagerRepository.builtInPresets),
    )

  fun updateSearchQuery(query: String) {
    searchQuery.value = query
  }

  fun clearOperationState() {
    operationState.value = RepoOperationState.Idle
  }

  fun addRepository(input: String) {
    viewModelScope.launch {
      operationState.value = RepoOperationState.Loading("Fetching repository manifest...")
      val result = repoManagerRepository.addRepository(input)
      operationState.value = if (result.isSuccess) {
        val repo = result.getOrThrow()
        RepoOperationState.Success("Added '${repo.name}' (${repo.providers.size} extensions).")
      } else {
        RepoOperationState.Error(
          result.exceptionOrNull()?.message ?: "Failed to add repository."
        )
      }
    }
  }

  fun refreshRepository(repoUrl: String) {
    viewModelScope.launch {
      operationState.value = RepoOperationState.Loading("Refreshing repository...")
      val result = repoManagerRepository.refreshRepository(repoUrl)
      operationState.value = if (result.isSuccess) {
        RepoOperationState.Success("Refreshed '${result.getOrThrow().name}'.")
      } else {
        RepoOperationState.Error(
          result.exceptionOrNull()?.message ?: "Unable to refresh repository."
        )
      }
    }
  }

  fun refreshAllRepositories() {
    viewModelScope.launch {
      val repos = uiState.value.repositories
      if (repos.isEmpty()) return@launch
      operationState.value = RepoOperationState.Loading("Refreshing ${repos.size} repositories...")
      var failures = 0
      repos.forEach { repo ->
        if (repoManagerRepository.refreshRepository(repo.url).isFailure) failures++
      }
      operationState.value = if (failures == 0) {
        RepoOperationState.Success("All ${repos.size} repositories refreshed.")
      } else {
        RepoOperationState.Error("$failures of ${repos.size} repositories failed to refresh.")
      }
    }
  }

  fun removeRepository(repoUrl: String) {
    viewModelScope.launch {
      repoManagerRepository.removeRepository(repoUrl)
      operationState.value = RepoOperationState.Success("Repository removed.")
    }
  }

  fun installAndEnableProvider(providerId: String) {
    viewModelScope.launch {
      val res = repoManagerRepository.installAndEnableProvider(providerId)
      if (res.isFailure) {
        operationState.value = RepoOperationState.Error(
          res.exceptionOrNull()?.message ?: "Unable to enable extension."
        )
      } else {
        operationState.value = RepoOperationState.Success("Extension enabled and active.")
      }
    }
  }

  fun uninstallProvider(providerId: String) {
    viewModelScope.launch {
      repoManagerRepository.uninstallProvider(providerId)
      operationState.value = RepoOperationState.Success("Extension uninstalled.")
    }
  }

  fun toggleProviderEnabled(providerId: String, enabled: Boolean) {
    viewModelScope.launch {
      val res = repoManagerRepository.setProviderEnabled(providerId, enabled)
      if (res.isFailure) {
        operationState.value = RepoOperationState.Error(
          res.exceptionOrNull()?.message ?: "Cannot toggle extension."
        )
      }
    }
  }
}
