package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.model.MediaCategoryFilter
import com.example.model.MediaSummary
import com.example.model.UiState
import com.example.provider.ProviderSearchGroup
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.components.MediaPosterCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AppSpacing
import com.example.viewmodel.SearchUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
  uiState: SearchUiState,
  onQueryChange: (String) -> Unit,
  onSelectFilter: (MediaCategoryFilter) -> Unit,
  onSubmitSearch: (String?) -> Unit,
  onDeleteHistoryItem: (String) -> Unit,
  onClearHistory: () -> Unit,
  onOpenDetails: (MediaSummary) -> Unit,
  onNavigateToRepositories: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val keyboardController = LocalSoftwareKeyboardController.current

  Scaffold(
    modifier = modifier.fillMaxSize(),
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = "খুঁজুন • Search",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.background,
        ),
      )
    },
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
    ) {
      OutlinedTextField(
        value = uiState.query,
        onValueChange = onQueryChange,
        placeholder = { Text("Search movies, series, anime, or drama...") },
        leadingIcon = {
          IconButton(onClick = {
            keyboardController?.hide()
            onSubmitSearch(null)
          }) {
            Icon(Icons.Filled.Search, contentDescription = "Run search")
          }
        },
        trailingIcon = {
          if (uiState.query.isNotEmpty()) {
            IconButton(
              onClick = { onQueryChange("") },
              modifier = Modifier.testTag("search_clear_button"),
            ) {
              Icon(Icons.Filled.Close, contentDescription = "Clear search")
            }
          }
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(
          onSearch = {
            keyboardController?.hide()
            onSubmitSearch(null)
          }
        ),
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = AppSpacing.md, vertical = AppSpacing.xs)
          .testTag("global_search_input"),
      )

      LazyRow(
        contentPadding = PaddingValues(horizontal = AppSpacing.md, vertical = AppSpacing.xxs),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs),
      ) {
        items(MediaCategoryFilter.entries, key = { it.id }) { filter ->
          FilterChip(
            selected = uiState.filter == filter,
            onClick = { onSelectFilter(filter) },
            label = { Text(filter.label) },
            modifier = Modifier.testTag("search_category_${filter.id}"),
          )
        }
      }

      if (uiState.enabledProviders.isEmpty()) {
        EmptyStateView(
          icon = Icons.Filled.Extension,
          title = "No Providers Enabled",
          message = "Enable at least one compatible provider in এক্সটেনশনসমূহ to search.",
          primaryActionLabel = "Open Repositories",
          onPrimaryAction = onNavigateToRepositories,
        )
      } else {
        when (val state = uiState.resultsState) {
          null -> {
            LazyColumn(
              modifier = Modifier.fillMaxSize(),
              contentPadding = PaddingValues(AppSpacing.md),
            ) {
              if (uiState.searchHistory.isEmpty()) {
                item {
                  EmptyStateView(
                    icon = Icons.Filled.Search,
                    title = "Instant Search Across ${uiState.enabledProviders.size} Provider(s)",
                    message = "Start typing a title or genre (e.g. 'Bunny', 'Sintel', 'Drama', 'Demo') for live results.",
                  )
                }
              } else {
                item {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(bottom = AppSpacing.xs),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = "Recent Searches",
                      style = MaterialTheme.typography.titleMedium,
                    )
                    TextButton(
                      onClick = onClearHistory,
                      modifier = Modifier.testTag("search_clear_all_history"),
                    ) {
                      Text("Clear All")
                    }
                  }
                }
                items(uiState.searchHistory, key = { it }) { item ->
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .minimumInteractiveComponentSize()
                      .clickable {
                        keyboardController?.hide()
                        onSubmitSearch(item)
                      }
                      .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Icon(
                      imageVector = Icons.Filled.History,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.width(AppSpacing.sm))
                    Text(
                      text = item,
                      style = MaterialTheme.typography.bodyLarge,
                      modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { onDeleteHistoryItem(item) }) {
                      Icon(Icons.Filled.Close, contentDescription = "Remove search history")
                    }
                  }
                }
              }
            }
          }
          is UiState.Loading -> {
            LoadingStateView("Searching across ${uiState.enabledProviders.size} provider(s)...")
          }
          is UiState.Empty -> {
            EmptyStateView(
              icon = Icons.Filled.Search,
              title = "No Results",
              message = state.message,
            )
          }
          is UiState.Error -> {
            ErrorStateView(
              message = state.message,
              onRetry = { onSubmitSearch(null) },
            )
          }
          is UiState.Success -> {
            val groups: List<ProviderSearchGroup> = state.data
            LazyColumn(
              modifier = Modifier.fillMaxSize(),
              contentPadding = PaddingValues(vertical = AppSpacing.sm),
              verticalArrangement = Arrangement.spacedBy(AppSpacing.md),
            ) {
              items(groups, key = { it.providerId }) { group ->
                Column(modifier = Modifier.fillMaxWidth()) {
                  SectionHeader(
                    title = group.providerName,
                    subtitle = if (group.errorMessage != null) "Provider error" else "${group.results.size} result(s)",
                  )
                  if (group.errorMessage != null) {
                    Card(
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = AppSpacing.md),
                      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    ) {
                      Row(
                        modifier = Modifier.padding(AppSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Icon(
                          imageVector = Icons.Filled.Warning,
                          contentDescription = null,
                          tint = MaterialTheme.colorScheme.error,
                        )
                        Spacer(modifier = Modifier.width(AppSpacing.xs))
                        Text(
                          text = group.errorMessage,
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.error,
                        )
                      }
                    }
                  } else if (group.results.isNotEmpty()) {
                    LazyRow(
                      contentPadding = PaddingValues(horizontal = AppSpacing.md),
                      horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                    ) {
                      items(group.results, key = { it.uniqueKey }) { media ->
                        MediaPosterCard(
                          item = media,
                          onClick = { onOpenDetails(media) },
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
