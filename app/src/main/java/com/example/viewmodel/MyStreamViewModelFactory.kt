package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.AppContainer

class MyStreamViewModelFactory(
  private val container: AppContainer,
  private val providerId: String = "",
  private val mediaId: String = "",
  private val episodeId: String? = null,
  private val sourceIndex: Int = 0,
  private val localFilePath: String? = null,
  private val localTitle: String? = null,
) : ViewModelProvider.Factory {

  @Suppress("UNCHECKED_CAST")
  override fun <T : ViewModel> create(modelClass: Class<T>): T {
    return when {
      modelClass.isAssignableFrom(HomeViewModel::class.java) -> HomeViewModel(
        repoManagerRepository = container.repoManagerRepository,
        catalogRepository = container.mediaCatalogRepository,
        libraryRepository = container.libraryRepository,
        settingsStore = container.settingsStore,
      ) as T

      modelClass.isAssignableFrom(RepositoryViewModel::class.java) -> RepositoryViewModel(
        repoManagerRepository = container.repoManagerRepository,
      ) as T

      modelClass.isAssignableFrom(SearchViewModel::class.java) -> SearchViewModel(
        catalogRepository = container.mediaCatalogRepository,
        repoManagerRepository = container.repoManagerRepository,
        libraryRepository = container.libraryRepository,
      ) as T

      modelClass.isAssignableFrom(DetailsViewModel::class.java) -> DetailsViewModel(
        providerId = providerId,
        mediaId = mediaId,
        catalogRepository = container.mediaCatalogRepository,
        libraryRepository = container.libraryRepository,
        downloadRepository = container.downloadRepository,
      ) as T

      modelClass.isAssignableFrom(PlayerViewModel::class.java) -> PlayerViewModel(
        providerId = providerId,
        mediaId = mediaId,
        initialEpisodeId = episodeId,
        initialSourceIndex = sourceIndex,
        localFilePath = localFilePath,
        localTitle = localTitle,
        catalogRepository = container.mediaCatalogRepository,
        libraryRepository = container.libraryRepository,
      ) as T

      modelClass.isAssignableFrom(LibraryViewModel::class.java) -> LibraryViewModel(
        libraryRepository = container.libraryRepository,
      ) as T

      modelClass.isAssignableFrom(DownloadsViewModel::class.java) -> DownloadsViewModel(
        downloadRepository = container.downloadRepository,
      ) as T

      modelClass.isAssignableFrom(SettingsViewModel::class.java) -> SettingsViewModel(
        settingsStore = container.settingsStore,
        libraryRepository = container.libraryRepository,
      ) as T

      else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
  }
}
