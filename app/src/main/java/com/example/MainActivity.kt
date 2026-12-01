package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.data.local.UserSettings
import com.example.ui.navigation.DetailsRoute
import com.example.ui.navigation.DownloadsRoute
import com.example.ui.navigation.ExtensionsRoute
import com.example.ui.navigation.HomeRoute
import com.example.ui.navigation.LibraryRoute
import com.example.ui.navigation.PlayerRoute
import com.example.ui.navigation.RepositoriesRoute
import com.example.ui.navigation.SearchRoute
import com.example.ui.navigation.SettingsRoute
import com.example.ui.screens.DetailsScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.ExtensionListScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.RepositoryManagerScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MyStreamTheme
import com.example.viewmodel.DetailsViewModel
import com.example.viewmodel.DownloadsViewModel
import com.example.viewmodel.HomeViewModel
import com.example.viewmodel.LibraryViewModel
import com.example.viewmodel.MyStreamViewModelFactory
import com.example.viewmodel.PlayerViewModel
import com.example.viewmodel.RepositoryViewModel
import com.example.viewmodel.SearchViewModel
import com.example.viewmodel.SettingsViewModel

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    val container = (application as MyStreamApplication).container
    setContent {
      val settingsViewModel: SettingsViewModel = viewModel(
        factory = MyStreamViewModelFactory(container)
      )
      val settings by settingsViewModel.settingsState.collectAsStateWithLifecycle()

      MyStreamTheme(
        themeMode = settings.themeMode,
        accentPreset = settings.accentPreset,
      ) {
        MyStreamApp(
          container = container,
          settings = settings,
          settingsViewModel = settingsViewModel,
        )
      }
    }
  }
}

private data class BottomNavItem<T : Any>(
  val route: T,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

@Composable
private fun MyStreamApp(
  container: AppContainer,
  settings: UserSettings,
  settingsViewModel: SettingsViewModel,
) {
  val navController = rememberNavController()
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentDestination = backStackEntry?.destination

  val bottomItems = listOf(
    BottomNavItem(HomeRoute, "Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    BottomNavItem(SearchRoute, "Search", Icons.Filled.Search, Icons.Outlined.Search, "nav_search"),
    BottomNavItem(LibraryRoute, "Library", Icons.Filled.Folder, Icons.Outlined.Folder, "nav_library"),
    BottomNavItem(DownloadsRoute, "Downloads", Icons.Filled.Download, Icons.Outlined.Download, "nav_downloads"),
    BottomNavItem(SettingsRoute, "Settings", Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings"),
  )

  val showBottomBar = currentDestination?.let { dest ->
    dest.hasRoute<HomeRoute>() ||
      dest.hasRoute<SearchRoute>() ||
      dest.hasRoute<LibraryRoute>() ||
      dest.hasRoute<DownloadsRoute>() ||
      dest.hasRoute<SettingsRoute>()
  } ?: true

  val factory = MyStreamViewModelFactory(container)
  val homeViewModel: HomeViewModel = viewModel(factory = factory)
  val repoViewModel: RepositoryViewModel = viewModel(factory = factory)
  val searchViewModel: SearchViewModel = viewModel(factory = factory)
  val libraryViewModel: LibraryViewModel = viewModel(factory = factory)
  val downloadsViewModel: DownloadsViewModel = viewModel(factory = factory)

  Scaffold(
    modifier = Modifier.fillMaxSize(),
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    bottomBar = {
      if (showBottomBar) {
        NavigationBar {
          bottomItems.forEach { item ->
            val selected = currentDestination?.hasRoute(item.route::class) == true
            NavigationBarItem(
              selected = selected,
              onClick = {
                navController.navigate(item.route) {
                  popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                  }
                  launchSingleTop = true
                  restoreState = true
                }
              },
              icon = {
                Icon(
                  imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                  contentDescription = item.label,
                )
              },
              label = { Text(item.label) },
              modifier = Modifier.testTag(item.testTag),
            )
          }
        }
      }
    },
  ) { innerPadding ->
    NavHost(
      navController = navController,
      startDestination = HomeRoute,
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
    ) {
      composable<HomeRoute> {
        val state by homeViewModel.uiState.collectAsStateWithLifecycle()
        HomeScreen(
          uiState = state,
          onNavigateToSearch = {
            navController.navigate(SearchRoute) {
              popUpTo(navController.graph.findStartDestination().id) { saveState = true }
              launchSingleTop = true
              restoreState = true
            }
          },
          onNavigateToRepositories = {
            navController.navigate(RepositoriesRoute)
          },
          onOpenDetails = { summary ->
            navController.navigate(DetailsRoute(summary.providerId, summary.id))
          },
          onPlayDirectly = { providerId, mediaId, episodeId ->
            navController.navigate(PlayerRoute(providerId, mediaId, episodeId, 0))
          },
          onSelectProviderFilter = homeViewModel::selectHomeProvider,
          onSelectCategory = homeViewModel::selectCategory,
          onToggleFavorite = homeViewModel::toggleFavorite,
          onRefresh = homeViewModel::refresh,
        )
      }

      composable<SearchRoute> {
        val state by searchViewModel.uiState.collectAsStateWithLifecycle()
        SearchScreen(
          uiState = state,
          onQueryChange = searchViewModel::updateQuery,
          onSelectFilter = searchViewModel::selectFilter,
          onSubmitSearch = searchViewModel::submitSearch,
          onDeleteHistoryItem = searchViewModel::deleteHistoryQuery,
          onClearHistory = searchViewModel::clearSearchHistory,
          onOpenDetails = { summary ->
            navController.navigate(DetailsRoute(summary.providerId, summary.id))
          },
          onNavigateToRepositories = {
            navController.navigate(RepositoriesRoute)
          },
        )
      }

      composable<LibraryRoute> {
        val state by libraryViewModel.uiState.collectAsStateWithLifecycle()
        LibraryScreen(
          uiState = state,
          onOpenDetails = { providerId, mediaId ->
            navController.navigate(DetailsRoute(providerId, mediaId))
          },
          onResumePlayback = { providerId, mediaId, episodeId ->
            navController.navigate(PlayerRoute(providerId, mediaId, episodeId, 0))
          },
          onRemoveHistoryItem = libraryViewModel::removeWatchHistory,
          onClearHistory = libraryViewModel::clearHistory,
        )
      }

      composable<DownloadsRoute> {
        val downloads by downloadsViewModel.downloadsFlow.collectAsStateWithLifecycle()
        DownloadsScreen(
          downloads = downloads,
          onPlayDownloaded = { item ->
            navController.navigate(
              PlayerRoute(
                providerId = item.providerId,
                mediaId = item.mediaId,
                localFilePath = item.localFilePath,
                localTitle = item.title,
              )
            )
          },
          onDeleteDownload = downloadsViewModel::deleteDownload,
          onClearAll = downloadsViewModel::clearAll,
          onBrowseHome = {
            navController.navigate(HomeRoute) {
              popUpTo(navController.graph.findStartDestination().id) { saveState = true }
              launchSingleTop = true
              restoreState = true
            }
          },
        )
      }

      composable<RepositoriesRoute> {
        val state by repoViewModel.uiState.collectAsStateWithLifecycle()
        RepositoryManagerScreen(
          uiState = state,
          onBack = { navController.popBackStack() },
          onSearchQueryChange = repoViewModel::updateSearchQuery,
          onAddRepository = repoViewModel::addRepository,
          onRefreshRepository = repoViewModel::refreshRepository,
          onRefreshAll = repoViewModel::refreshAllRepositories,
          onRemoveRepository = repoViewModel::removeRepository,
          onOpenRepositoryExtensions = { repoUrl ->
            navController.navigate(ExtensionsRoute(repoUrl))
          },
          onToggleProviderEnabled = repoViewModel::toggleProviderEnabled,
          onUninstallProvider = repoViewModel::uninstallProvider,
          onClearOperationState = repoViewModel::clearOperationState,
        )
      }

      composable<ExtensionsRoute> { entry ->
        val route = entry.toRoute<ExtensionsRoute>()
        val state by repoViewModel.uiState.collectAsStateWithLifecycle()
        val repo = state.repositories.firstOrNull { it.url == route.repositoryUrl }
        ExtensionListScreen(
          repository = repo,
          onBack = { navController.popBackStack() },
          onRefresh = { repoViewModel.refreshRepository(route.repositoryUrl) },
          onInstallAndEnable = repoViewModel::installAndEnableProvider,
          onToggleEnabled = repoViewModel::toggleProviderEnabled,
          onUninstall = repoViewModel::uninstallProvider,
        )
      }

      composable<SettingsRoute> {
        SettingsScreen(
          settings = settings,
          onOpenExtensions = { navController.navigate(RepositoriesRoute) },
          onSetThemeMode = settingsViewModel::setThemeMode,
          onSetAccentPreset = settingsViewModel::setAccentPreset,
          onSetAutoplayNext = settingsViewModel::setAutoplayNextEpisode,
          onClearHistory = settingsViewModel::clearWatchHistory,
          onClearFavorites = settingsViewModel::clearFavorites,
        )
      }

      composable<DetailsRoute> { entry ->
        val route = entry.toRoute<DetailsRoute>()
        val detailsViewModel: DetailsViewModel = viewModel(
          key = "details_${route.providerId}_${route.mediaId}",
          factory = MyStreamViewModelFactory(
            container = container,
            providerId = route.providerId,
            mediaId = route.mediaId,
          ),
        )
        val state by detailsViewModel.uiState.collectAsStateWithLifecycle()
        DetailsScreen(
          uiState = state,
          onBack = { navController.popBackStack() },
          onRetry = detailsViewModel::loadDetails,
          onToggleFavorite = detailsViewModel::toggleFavorite,
          onSelectSeason = detailsViewModel::selectSeason,
          onSelectEpisode = detailsViewModel::selectEpisode,
          onPlay = { episodeId, sourceIndex ->
            navController.navigate(
              PlayerRoute(
                providerId = route.providerId,
                mediaId = route.mediaId,
                episodeId = episodeId,
                sourceIndex = sourceIndex,
              )
            )
          },
          onDownloadSource = detailsViewModel::startDownload,
          onClearDownloadFeedback = detailsViewModel::clearDownloadFeedback,
        )
      }

      composable<PlayerRoute> { entry ->
        val route = entry.toRoute<PlayerRoute>()
        val playerViewModel: PlayerViewModel = viewModel(
          key = "player_${route.providerId}_${route.mediaId}_${route.episodeId}_${route.sourceIndex}_${route.localFilePath}",
          factory = MyStreamViewModelFactory(
            container = container,
            providerId = route.providerId,
            mediaId = route.mediaId,
            episodeId = route.episodeId,
            sourceIndex = route.sourceIndex,
            localFilePath = route.localFilePath,
            localTitle = route.localTitle,
          ),
        )
        val state by playerViewModel.uiState.collectAsStateWithLifecycle()
        PlayerScreen(
          uiState = state,
          onBack = { navController.popBackStack() },
          onRetryLoad = { playerViewModel.loadPlayback() },
          onSwitchSource = playerViewModel::switchStreamSource,
          onSaveProgress = playerViewModel::saveProgress,
        )
      }
    }
  }
}
