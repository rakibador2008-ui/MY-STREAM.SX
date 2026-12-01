package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.repository.WatchProgressItem
import com.example.model.MediaSummary
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MediaPosterCard
import com.example.ui.theme.AppSpacing
import com.example.viewmodel.LibraryUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
  uiState: LibraryUiState,
  onOpenDetails: (providerId: String, mediaId: String) -> Unit,
  onResumePlayback: (providerId: String, mediaId: String, episodeId: String?) -> Unit,
  onRemoveHistoryItem: (String) -> Unit,
  onClearHistory: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var selectedTab by remember { mutableIntStateOf(0) }
  val tabs = listOf("History (${uiState.watchHistory.size})", "Favorites (${uiState.favorites.size})")

  Scaffold(
    modifier = modifier.fillMaxSize(),
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = "Library",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
        },
        actions = {
          if (selectedTab == 0 && uiState.watchHistory.isNotEmpty()) {
            IconButton(
              onClick = onClearHistory,
              modifier = Modifier.testTag("library_clear_history_button"),
            ) {
              Icon(Icons.Filled.DeleteSweep, contentDescription = "Clear watch history")
            }
          }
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
      TabRow(selectedTabIndex = selectedTab) {
        tabs.forEachIndexed { idx, title ->
          Tab(
            selected = selectedTab == idx,
            onClick = { selectedTab = idx },
            text = { Text(title) },
          )
        }
      }

      if (selectedTab == 0) {
        if (uiState.watchHistory.isEmpty()) {
          EmptyStateView(
            icon = Icons.Filled.History,
            title = "No Watch History",
            message = "Movies and episodes you play will appear here with saved playback positions.",
          )
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(AppSpacing.md),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.sm),
          ) {
            items(uiState.watchHistory, key = { it.mediaKey }) { item ->
              HistoryRowCard(
                item = item,
                onPlay = { onResumePlayback(item.providerId, item.mediaId, item.episodeId) },
                onOpenDetails = { onOpenDetails(item.providerId, item.mediaId) },
                onRemove = { onRemoveHistoryItem(item.mediaKey) },
              )
            }
          }
        }
      } else {
        if (uiState.favorites.isEmpty()) {
          EmptyStateView(
            icon = Icons.Filled.Bookmark,
            title = "No Favorites Yet",
            message = "Tap the heart icon on any movie or series to save it here.",
          )
        } else {
          LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 116.dp),
            contentPadding = PaddingValues(AppSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.md),
          ) {
            items(uiState.favorites, key = { it.uniqueKey }) { media ->
              MediaPosterCard(
                item = media,
                onClick = { onOpenDetails(media.providerId, media.id) },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun HistoryRowCard(
  item: WatchProgressItem,
  onPlay: () -> Unit,
  onOpenDetails: () -> Unit,
  onRemove: () -> Unit,
) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onOpenDetails),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
  ) {
    Column {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(AppSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (!item.posterUrl.isNullOrBlank()) {
          AsyncImage(
            model = item.posterUrl,
            contentDescription = item.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
              .width(64.dp)
              .height(84.dp),
          )
          Spacer(modifier = Modifier.width(AppSpacing.sm))
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = item.title,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (item.seasonNumber != null && item.episodeNumber != null) {
            Text(
              text = "S${item.seasonNumber} E${item.episodeNumber} • ${item.episodeTitle.orEmpty()}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Text(
            text = item.providerName,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(onClick = onPlay) {
          Icon(
            imageVector = Icons.Filled.PlayArrow,
            contentDescription = "Resume",
            tint = MaterialTheme.colorScheme.primary,
          )
        }
        IconButton(onClick = onRemove) {
          Icon(
            imageVector = Icons.Filled.Delete,
            contentDescription = "Remove from history",
          )
        }
      }
      if (item.durationMs > 0L) {
        LinearProgressIndicator(
          progress = { item.progressFraction },
          modifier = Modifier
            .fillMaxWidth()
            .height(3.dp),
        )
      }
    }
  }
}
