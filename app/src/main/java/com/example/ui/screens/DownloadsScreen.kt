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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.DownloadEntity
import com.example.data.repository.DownloadStatus
import com.example.ui.components.EmptyStateView
import com.example.ui.theme.AppSpacing
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadsScreen(
  downloads: List<DownloadEntity>,
  onPlayDownloaded: (DownloadEntity) -> Unit,
  onDeleteDownload: (String) -> Unit,
  onClearAll: () -> Unit,
  onBrowseHome: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Scaffold(
    modifier = modifier.fillMaxSize(),
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = "Downloads",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
        },
        actions = {
          if (downloads.isNotEmpty()) {
            IconButton(
              onClick = onClearAll,
              modifier = Modifier.testTag("downloads_clear_all_button"),
            ) {
              Icon(Icons.Filled.DeleteSweep, contentDescription = "Clear all downloads")
            }
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.background,
        ),
      )
    },
  ) { innerPadding ->
    if (downloads.isEmpty()) {
      EmptyStateView(
        icon = Icons.Filled.Download,
        title = "No Downloads Yet",
        message = "Open any movie or episode and tap Download on an MP4 source to save it for offline playback.",
        primaryActionLabel = "Browse Catalog",
        onPrimaryAction = onBrowseHome,
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      )
    } else {
      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
        contentPadding = PaddingValues(AppSpacing.md),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.sm),
      ) {
        items(downloads, key = { it.downloadId }) { item ->
          DownloadItemCard(
            item = item,
            onPlay = { onPlayDownloaded(item) },
            onDelete = { onDeleteDownload(item.downloadId) },
          )
        }
      }
    }
  }
}

@Composable
private fun DownloadItemCard(
  item: DownloadEntity,
  onPlay: () -> Unit,
  onDelete: () -> Unit,
) {
  val isCompleted = item.status == DownloadStatus.COMPLETED.name && !item.localFilePath.isNullOrBlank()
  val isDownloading = item.status == DownloadStatus.DOWNLOADING.name
  val isFailed = item.status == DownloadStatus.FAILED.name

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(enabled = isCompleted, onClick = onPlay)
      .testTag("download_card_${item.mediaId}"),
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
              .width(60.dp)
              .height(80.dp),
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
          Text(
            text = item.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            val (badgeLabel, badgeColor) = when {
              isCompleted -> "Saved Offline" to StatusSuccess
              isFailed -> "Failed" to StatusError
              else -> "${item.progressPercent}%" to MaterialTheme.colorScheme.primary
            }
            Surface(
              color = badgeColor.copy(alpha = 0.16f),
              shape = MaterialTheme.shapes.extraSmall,
            ) {
              Text(
                text = badgeLabel,
                style = MaterialTheme.typography.labelSmall,
                color = badgeColor,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
            if (item.downloadedBytes > 0L) {
              Text(
                text = formatBytes(item.downloadedBytes),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          if (isFailed && !item.errorMessage.isNullOrBlank()) {
            Text(
              text = item.errorMessage,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.error,
              maxLines = 2,
            )
          }
        }
        if (isCompleted) {
          IconButton(onClick = onPlay) {
            Icon(
              imageVector = Icons.Filled.PlayArrow,
              contentDescription = "Play offline",
              tint = MaterialTheme.colorScheme.primary,
            )
          }
        }
        IconButton(onClick = onDelete) {
          Icon(
            imageVector = Icons.Filled.Delete,
            contentDescription = "Delete download",
          )
        }
      }
      if (isDownloading) {
        LinearProgressIndicator(
          progress = { (item.progressPercent / 100f).coerceIn(0f, 1f) },
          modifier = Modifier
            .fillMaxWidth()
            .height(3.dp),
        )
      }
    }
  }
}

private fun formatBytes(bytes: Long): String {
  val mb = bytes / (1024f * 1024f)
  return if (mb >= 1f) String.format("%.1f MB", mb)
  else "${(bytes / 1024L).coerceAtLeast(1L)} KB"
}
