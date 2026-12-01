package com.example

import android.content.Context
import com.example.data.local.MyStreamDatabase
import com.example.data.local.SettingsStore
import com.example.data.repository.DownloadRepository
import com.example.data.repository.LibraryRepository
import com.example.data.repository.MediaCatalogRepository
import com.example.data.repository.RepoManagerRepository
import com.example.network.RepositoryManifestParser
import com.example.provider.ProviderRegistry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

/**
 * Lightweight constructor-injected dependency container for My Stream.
 */
class AppContainer(context: Context) {

  private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  val database: MyStreamDatabase = MyStreamDatabase.getInstance(context)
  val settingsStore: SettingsStore = SettingsStore(context)
  val providerRegistry: ProviderRegistry = ProviderRegistry()
  val manifestParser: RepositoryManifestParser = RepositoryManifestParser()

  val repoManagerRepository: RepoManagerRepository = RepoManagerRepository(
    repositoryDao = database.repositoryDao(),
    providerDao = database.providerDao(),
    manifestParser = manifestParser,
    providerRegistry = providerRegistry,
  )

  val mediaCatalogRepository: MediaCatalogRepository = MediaCatalogRepository(
    providerRegistry = providerRegistry,
  )

  val libraryRepository: LibraryRepository = LibraryRepository(
    favoriteDao = database.favoriteDao(),
    watchHistoryDao = database.watchHistoryDao(),
    searchHistoryDao = database.searchHistoryDao(),
    recentProviderDao = database.recentProviderDao(),
  )

  val downloadRepository: DownloadRepository = DownloadRepository(
    context = context.applicationContext,
    downloadDao = database.downloadDao(),
  )

  init {
    appScope.launch {
      repoManagerRepository.seedDefaultRepositoriesIfEmpty()
    }
    appScope.launch {
      repoManagerRepository.allProvidersFlow.collect()
    }
  }
}
