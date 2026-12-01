package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.HomeFeed
import com.example.model.MediaCategoryFilter
import com.example.model.MediaSummary
import com.example.model.UiState
import com.example.ui.components.ContinueWatchingCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.HeroBanner
import com.example.ui.components.LoadingStateView
import com.example.ui.components.MediaPosterCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AppSpacing
import com.example.viewmodel.HomeUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
  uiState: HomeUiState,
  onNavigateToSearch: () -> Unit,
  onNavigateToRepositories: () -> Unit,
  onOpenDetails: (MediaSummary) -> Unit,
  onPlayDirectly: (providerId: String, mediaId: String, episodeId: String?) -> Unit,
  onSelectProviderFilter: (String?) -> Unit,
  onSelectCategory: (MediaCategoryFilter) -> Unit,
  onToggleFavorite: (MediaSummary) -> Unit,
  onRefresh: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showProviderSheet by remember { mutableStateOf(false) }

  val activeProviderName = remember(uiState.enabledProviders, uiState.selectedProviderId) {
    uiState.enabledProviders.firstOrNull { it.id == uiState.selectedProviderId }?.name
      ?: "All Sources (${uiState.enabledProviders.size})"
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    topBar = {
      TopAppBar(
        title = {
          Column(
            modifier = Modifier.clickable {
              if (uiState.enabledProviders.isNotEmpty()) showProviderSheet = true
            }
          ) {
            Text(
              text = "My Stream",
              style = MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.Bold,
            )
            if (uiState.enabledProviders.isNotEmpty()) {
              Text(
                text = activeProviderName,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.background,
        ),
        actions = {
          IconButton(
            onClick = onNavigateToRepositories,
            modifier = Modifier.testTag("home_extensions_button"),
          ) {
            Icon(Icons.Filled.Extension, contentDescription = "Extensions & Repositories")
          }
          if (uiState.enabledProviders.isNotEmpty()) {
            IconButton(
              onClick = { showProviderSheet = true },
              modifier = Modifier.testTag("home_provider_filter_button"),
            ) {
              Icon(Icons.Filled.FilterList, contentDescription = "Select active provider")
            }
            IconButton(
              onClick = onRefresh,
              modifier = Modifier.testTag("home_refresh_button"),
            ) {
              Icon(Icons.Filled.Refresh, contentDescription = "Refresh content")
            }
          }
          IconButton(
            onClick = onNavigateToSearch,
            modifier = Modifier.testTag("home_search_button"),
          ) {
            Icon(Icons.Filled.Search, contentDescription = "Search")
          }
        },
      )
    },
  ) { innerPadding ->
    if (uiState.enabledProviders.isEmpty()) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
        contentAlignment = Alignment.Center,
      ) {
        EmptyStateView(
          icon = Icons.Filled.Extension,
          title = "No Providers Enabled",
          message = "Add a repository or enable one of the built-in extensions in এক্সটেনশনসমূহ to load movies and series.",
          primaryActionLabel = "Add Repository",
          onPrimaryAction = onNavigateToRepositories,
        )
      }
    } else {
      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
        contentPadding = PaddingValues(bottom = AppSpacing.xl),
      ) {
        if (uiState.isRefreshing) {
          item {
            LinearProgressIndicator(
              modifier = Modifier.fillMaxWidth(),
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }

        // Category Filter Pills: All, মুভিসমূহ, টিভি সিরিজ, এনিমে, এশিয়ান নাটক
        item(key = "category_pills") {
          LazyRow(
            contentPadding = PaddingValues(horizontal = AppSpacing.md, vertical = AppSpacing.xs),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs),
          ) {
            items(MediaCategoryFilter.entries, key = { it.id }) { category ->
              FilterChip(
                selected = uiState.selectedCategory == category,
                onClick = { onSelectCategory(category) },
                label = { Text(category.label) },
                modifier = Modifier.testTag("home_category_${category.id}"),
              )
            }
          }
        }

        // Provider quick switcher pills
        if (uiState.enabledProviders.size > 1) {
          item(key = "provider_pills") {
            LazyRow(
              contentPadding = PaddingValues(horizontal = AppSpacing.md, vertical = 2.dp),
              horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs),
            ) {
              item {
                FilterChip(
                  selected = uiState.selectedProviderId == null,
                  onClick = { onSelectProviderFilter(null) },
                  label = { Text("All Providers") },
                )
              }
              items(uiState.enabledProviders, key = { it.id }) { provider ->
                FilterChip(
                  selected = uiState.selectedProviderId == provider.id,
                  onClick = { onSelectProviderFilter(provider.id) },
                  label = { Text(provider.name) },
                )
              }
            }
          }
        }

        if (uiState.providerWarnings.isNotEmpty()) {
          item {
            Card(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppSpacing.md, vertical = AppSpacing.xs),
              colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
              ),
            ) {
              Row(
                modifier = Modifier.padding(AppSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Filled.Warning,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(AppSpacing.xs))
                Text(
                  text = uiState.providerWarnings.first(),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }

        when (val state = uiState.feedState) {
          is UiState.Loading -> {
            item { LoadingStateView("Loading catalog from active providers...") }
          }
          is UiState.Error -> {
            item {
              ErrorStateView(
                message = state.message,
                onRetry = onRefresh,
              )
            }
          }
          is UiState.Empty -> {
            item {
              EmptyStateView(
                icon = Icons.Filled.Extension,
                title = "Nothing in Feed",
                message = state.message,
                primaryActionLabel = "Reset Category",
                onPrimaryAction = { onSelectCategory(MediaCategoryFilter.ALL) },
                secondaryActionLabel = "Manage Repositories",
                onSecondaryAction = onNavigateToRepositories,
              )
            }
          }
          is UiState.Success -> {
            val feed: HomeFeed = state.data
            val hero = feed.featured.firstOrNull()
              ?: feed.trending.firstOrNull()
              ?: feed.movies.firstOrNull()
              ?: feed.series.firstOrNull()
              ?: feed.anime.firstOrNull()
              ?: feed.asianDrama.firstOrNull()

            if (hero != null) {
              val isHeroFavorite = uiState.favorites.any { it.uniqueKey == hero.uniqueKey }
              item(key = "hero") {
                Spacer(modifier = Modifier.height(4.dp))
                HeroBanner(
                  item = hero,
                  isFavorite = isHeroFavorite,
                  onPlay = { onPlayDirectly(hero.providerId, hero.id, null) },
                  onDetails = { onOpenDetails(hero) },
                  onToggleFavorite = { onToggleFavorite(hero) },
                )
                Spacer(modifier = Modifier.height(AppSpacing.md))
              }
            }

            if (uiState.continueWatching.isNotEmpty()) {
              item(key = "continue_header") {
                SectionHeader(title = "Continue Watching")
              }
              item(key = "continue_list") {
                LazyRow(
                  contentPadding = PaddingValues(horizontal = AppSpacing.md),
                  horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                ) {
                  items(uiState.continueWatching, key = { it.mediaKey }) { item ->
                    ContinueWatchingCard(
                      item = item,
                      onClick = {
                        onPlayDirectly(item.providerId, item.mediaId, item.episodeId)
                      },
                    )
                  }
                }
                Spacer(modifier = Modifier.height(AppSpacing.md))
              }
            }

            if (feed.recentlyAdded.isNotEmpty()) {
              item(key = "recent_header") {
                SectionHeader(title = "Recently Added")
              }
              item(key = "recent_list") {
                MediaCarousel(items = feed.recentlyAdded, onOpenDetails = onOpenDetails)
                Spacer(modifier = Modifier.height(AppSpacing.md))
              }
            }

            if (feed.movies.isNotEmpty()) {
              item(key = "movies_header") {
                SectionHeader(title = "মুভিসমূহ • Movies")
              }
              item(key = "movies_list") {
                MediaCarousel(items = feed.movies, onOpenDetails = onOpenDetails)
                Spacer(modifier = Modifier.height(AppSpacing.md))
              }
            }

            if (feed.series.isNotEmpty()) {
              item(key = "series_header") {
                SectionHeader(title = "টিভি সিরিজ • TV Series")
              }
              item(key = "series_list") {
                MediaCarousel(items = feed.series, onOpenDetails = onOpenDetails)
                Spacer(modifier = Modifier.height(AppSpacing.md))
              }
            }

            if (feed.anime.isNotEmpty()) {
              item(key = "anime_header") {
                SectionHeader(title = "এনিমে • Anime")
              }
              item(key = "anime_list") {
                MediaCarousel(items = feed.anime, onOpenDetails = onOpenDetails)
                Spacer(modifier = Modifier.height(AppSpacing.md))
              }
            }

            if (feed.asianDrama.isNotEmpty()) {
              item(key = "drama_header") {
                SectionHeader(title = "এশিয়ান নাটক • Asian Drama")
              }
              item(key = "drama_list") {
                MediaCarousel(items = feed.asianDrama, onOpenDetails = onOpenDetails)
                Spacer(modifier = Modifier.height(AppSpacing.md))
              }
            }

            if (uiState.favorites.isNotEmpty()) {
              item(key = "favorites_header") {
                SectionHeader(title = "Favorites")
              }
              item(key = "favorites_list") {
                MediaCarousel(items = uiState.favorites, onOpenDetails = onOpenDetails)
                Spacer(modifier = Modifier.height(AppSpacing.md))
              }
            }
          }
        }
      }
    }
  }

  if (showProviderSheet) {
    ModalBottomSheet(onDismissRequest = { showProviderSheet = false }) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = AppSpacing.md, vertical = AppSpacing.sm),
      ) {
        Text(
          text = "Active Content Source",
          style = MaterialTheme.typography.titleLarge,
        )
        Spacer(modifier = Modifier.height(AppSpacing.sm))

        ProviderSelectRow(
          title = "All Enabled Providers",
          subtitle = "Combine feeds from ${uiState.enabledProviders.size} active provider(s)",
          selected = uiState.selectedProviderId == null,
          onClick = {
            onSelectProviderFilter(null)
            showProviderSheet = false
          },
        )

        uiState.enabledProviders.forEach { provider ->
          ProviderSelectRow(
            title = provider.name,
            subtitle = "v${provider.version} • ${provider.language.uppercase()} • ${provider.formattedFileSize}",
            selected = uiState.selectedProviderId == provider.id,
            onClick = {
              onSelectProviderFilter(provider.id)
              showProviderSheet = false
            },
          )
        }

        Spacer(modifier = Modifier.height(AppSpacing.sm))
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer,
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable {
              showProviderSheet = false
              onNavigateToRepositories()
            },
        ) {
          Row(
            modifier = Modifier.padding(AppSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Filled.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(AppSpacing.xs))
            Text(
              text = "এক্সটেনশনসমূহ • Manage Repositories",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
        Spacer(modifier = Modifier.height(AppSpacing.lg))
      }
    }
  }
}

@Composable
private fun MediaCarousel(
  items: List<MediaSummary>,
  onOpenDetails: (MediaSummary) -> Unit,
) {
  LazyRow(
    contentPadding = PaddingValues(horizontal = AppSpacing.md),
    horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
  ) {
    items(items, key = { it.uniqueKey }) { media ->
      MediaPosterCard(
        item = media,
        onClick = { onOpenDetails(media) },
      )
    }
  }
}

@Composable
private fun ProviderSelectRow(
  title: String,
  subtitle: String,
  selected: Boolean,
  onClick: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .minimumInteractiveComponentSize()
      .clickable(onClick = onClick)
      .padding(vertical = AppSpacing.sm, horizontal = AppSpacing.xs),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(text = title, style = MaterialTheme.typography.titleMedium)
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    if (selected) {
      Icon(
        imageVector = Icons.Filled.Check,
        contentDescription = "Selected",
        tint = MaterialTheme.colorScheme.primary,
      )
    }
  }
}
