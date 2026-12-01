package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stream
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.Episode
import com.example.model.StreamFormat
import com.example.model.StreamSource
import com.example.model.UiState
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.components.SmallOverlayBadge
import com.example.ui.theme.AppSpacing
import com.example.viewmodel.DetailsUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DetailsScreen(
  uiState: DetailsUiState,
  onBack: () -> Unit,
  onRetry: () -> Unit,
  onToggleFavorite: () -> Unit,
  onSelectSeason: (Int) -> Unit,
  onSelectEpisode: (Episode) -> Unit,
  onPlay: (episodeId: String?, sourceIndex: Int) -> Unit,
  onDownloadSource: (StreamSource) -> Unit,
  onClearDownloadFeedback: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(uiState.downloadFeedback) {
    val msg = uiState.downloadFeedback ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(msg)
    onClearDownloadFeedback()
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    snackbarHost = { SnackbarHost(snackbarHostState) },
    topBar = {
      TopAppBar(
        title = {
          val titleText = (uiState.detailsState as? UiState.Success)?.data?.summary?.title ?: "Details"
          Text(
            text = titleText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("details_back_button")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          if (uiState.detailsState is UiState.Success) {
            IconButton(
              onClick = onToggleFavorite,
              modifier = Modifier.testTag("details_favorite_button"),
            ) {
              Icon(
                imageVector = if (uiState.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = if (uiState.isFavorite) "Remove from favorites" else "Add to favorites",
                tint = if (uiState.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.background,
        ),
      )
    },
  ) { innerPadding ->
    when (val state = uiState.detailsState) {
      is UiState.Loading -> {
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
          LoadingStateView("Loading title details...")
        }
      }
      is UiState.Error -> {
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
          ErrorStateView(message = state.message, onRetry = onRetry)
        }
      }
      is UiState.Empty -> {
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
          ErrorStateView(message = state.message, onRetry = onRetry)
        }
      }
      is UiState.Success -> {
        val details = state.data
        val summary = details.summary
        val seasonEpisodes = remember(details.episodes, uiState.selectedSeason) {
          details.episodes.filter { it.seasonNumber == uiState.selectedSeason }
        }
        val downloadableMp4 = remember(uiState.activeStreamSources) {
          uiState.activeStreamSources.firstOrNull {
            it.format == StreamFormat.MP4 || it.url.substringBefore('?').endsWith(".mp4", true)
          }
        }

        LazyColumn(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
          contentPadding = PaddingValues(bottom = AppSpacing.xl),
        ) {
          item {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
              val backdrop = summary.backdropUrl ?: summary.posterUrl
              if (!backdrop.isNullOrBlank()) {
                AsyncImage(
                  model = backdrop,
                  contentDescription = summary.title,
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxSize(),
                )
              }
              Box(
                modifier = Modifier
                  .fillMaxSize()
                  .background(
                    Brush.verticalGradient(
                      listOf(
                        Color.Black.copy(alpha = 0.1f),
                        MaterialTheme.colorScheme.background,
                      )
                    )
                  )
              )
              Row(
                modifier = Modifier
                  .align(Alignment.BottomStart)
                  .padding(AppSpacing.md),
                verticalAlignment = Alignment.Bottom,
              ) {
                if (!summary.posterUrl.isNullOrBlank()) {
                  AsyncImage(
                    model = summary.posterUrl,
                    contentDescription = summary.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                      .width(96.dp)
                      .aspectRatio(2f / 3f)
                      .clip(MaterialTheme.shapes.medium),
                  )
                  Spacer(modifier = Modifier.width(AppSpacing.md))
                }
                Column(modifier = Modifier.weight(1f)) {
                  Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (summary.isDemoContent) {
                      SmallOverlayBadge(text = "DEMO", containerColor = MaterialTheme.colorScheme.primary)
                    }
                    SmallOverlayBadge(text = summary.categoryTag)
                    SmallOverlayBadge(text = summary.providerName)
                  }
                  Spacer(modifier = Modifier.height(6.dp))
                  Text(
                    text = summary.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                  )
                  Spacer(modifier = Modifier.height(4.dp))
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                  ) {
                    if (summary.year != null) {
                      Text(
                        text = "${summary.year}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                    if (details.durationMinutes != null) {
                      Text(
                        text = "${details.durationMinutes} min",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                    if (details.rating != null) {
                      Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                          imageVector = Icons.Filled.Star,
                          contentDescription = null,
                          tint = Color(0xFFFFC107),
                          modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                          text = String.format("%.1f", details.rating),
                          style = MaterialTheme.typography.bodySmall,
                          fontWeight = FontWeight.SemiBold,
                        )
                      }
                    }
                  }
                }
              }
            }
          }

          // Primary Play + Download buttons
          item {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppSpacing.md, vertical = AppSpacing.sm),
            ) {
              val saved = uiState.watchProgress
              if (saved != null && saved.durationMs > 0L) {
                LinearProgressIndicator(
                  progress = { saved.progressFraction },
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .padding(bottom = AppSpacing.xs),
                )
              }

              val playLabel = when {
                uiState.selectedEpisode != null ->
                  "Play S${uiState.selectedEpisode.seasonNumber} E${uiState.selectedEpisode.episodeNumber}"
                saved != null && saved.positionMs > 5_000L -> "Resume Playback"
                else -> "Play Now"
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
              ) {
                Button(
                  onClick = { onPlay(uiState.selectedEpisode?.id, 0) },
                  enabled = uiState.activeStreamSources.isNotEmpty() && !uiState.isLoadingSources,
                  modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("details_play_button"),
                ) {
                  Icon(Icons.Filled.PlayArrow, contentDescription = null)
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(playLabel, fontWeight = FontWeight.SemiBold)
                }

                if (downloadableMp4 != null) {
                  OutlinedButton(
                    onClick = { onDownloadSource(downloadableMp4) },
                    modifier = Modifier
                      .minimumInteractiveComponentSize()
                      .testTag("details_download_button"),
                  ) {
                    Icon(Icons.Filled.Download, contentDescription = "Download MP4")
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Download")
                  }
                }
              }
            }
          }

          // Description & Genres
          item {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppSpacing.md),
              verticalArrangement = Arrangement.spacedBy(AppSpacing.xs),
            ) {
              if (details.description.isNotBlank()) {
                Text(
                  text = details.description,
                  style = MaterialTheme.typography.bodyLarge,
                  color = MaterialTheme.colorScheme.onBackground,
                )
              }
              if (details.genres.isNotEmpty()) {
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs),
                ) {
                  details.genres.forEach { genre ->
                    AssistChip(
                      onClick = {},
                      label = { Text(genre.name) },
                    )
                  }
                }
              }
            }
          }

          // Available Stream Sources
          item {
            Spacer(modifier = Modifier.height(AppSpacing.md))
            Text(
              text = "Available Stream Sources",
              style = MaterialTheme.typography.titleMedium,
              modifier = Modifier.padding(horizontal = AppSpacing.md),
            )
            Spacer(modifier = Modifier.height(AppSpacing.xs))
            if (uiState.isLoadingSources) {
              Row(
                modifier = Modifier.padding(horizontal = AppSpacing.md, vertical = AppSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(AppSpacing.xs))
                Text("Resolving stream sources...", style = MaterialTheme.typography.bodySmall)
              }
            } else if (!uiState.sourceError.isNullOrBlank()) {
              Text(
                text = uiState.sourceError,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = AppSpacing.md),
              )
            }
          }

          itemsIndexed(uiState.activeStreamSources) { index, source ->
            StreamSourceRow(
              source = source,
              onPlay = { onPlay(uiState.selectedEpisode?.id, index) },
              onDownload = { onDownloadSource(source) },
            )
          }

          // Series Seasons & Episodes
          if (details.episodes.isNotEmpty()) {
            item {
              Spacer(modifier = Modifier.height(AppSpacing.md))
              Text(
                text = "Episodes",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = AppSpacing.md),
              )
              if (details.seasons.size > 1) {
                LazyRow(
                  contentPadding = PaddingValues(horizontal = AppSpacing.md, vertical = AppSpacing.xs),
                  horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs),
                ) {
                  items(details.seasons) { season ->
                    FilterChip(
                      selected = uiState.selectedSeason == season,
                      onClick = { onSelectSeason(season) },
                      label = { Text("Season $season") },
                    )
                  }
                }
              }
            }

            items(seasonEpisodes, key = { it.id }) { ep ->
              val isSelected = uiState.selectedEpisode?.id == ep.id
              val isLastWatched = uiState.watchProgress?.episodeId == ep.id
              EpisodeRow(
                episode = ep,
                isSelected = isSelected,
                isLastWatched = isLastWatched,
                onClick = {
                  onSelectEpisode(ep)
                  onPlay(ep.id, 0)
                },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun StreamSourceRow(
  source: StreamSource,
  onPlay: () -> Unit,
  onDownload: () -> Unit,
) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = AppSpacing.md, vertical = 4.dp)
      .clickable(onClick = onPlay)
      .testTag("stream_source_${source.id}"),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(AppSpacing.sm),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = Icons.Filled.Stream,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
      )
      Spacer(modifier = Modifier.width(AppSpacing.sm))
      Column(modifier = Modifier.weight(1f)) {
        Text(text = source.name, style = MaterialTheme.typography.titleSmall)
        Text(
          text = "${source.quality} • ${source.format.name}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      if (source.format == StreamFormat.MP4) {
        IconButton(onClick = onDownload) {
          Icon(
            imageVector = Icons.Filled.Download,
            contentDescription = "Download stream",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      IconButton(onClick = onPlay) {
        Icon(
          imageVector = Icons.Filled.PlayArrow,
          contentDescription = "Play source",
          tint = MaterialTheme.colorScheme.primary,
        )
      }
    }
  }
}

@Composable
private fun EpisodeRow(
  episode: Episode,
  isSelected: Boolean,
  isLastWatched: Boolean,
  onClick: () -> Unit,
) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = AppSpacing.md, vertical = 4.dp)
      .clickable(onClick = onClick)
      .testTag("episode_row_${episode.id}"),
    colors = CardDefaults.cardColors(
      containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer
      else MaterialTheme.colorScheme.surfaceVariant,
    ),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(AppSpacing.sm),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.size(44.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Filled.PlayArrow,
            contentDescription = "Play episode ${episode.episodeNumber}",
            tint = MaterialTheme.colorScheme.primary,
          )
        }
      }
      Spacer(modifier = Modifier.width(AppSpacing.sm))
      Column(modifier = Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = "${episode.episodeNumber}. ${episode.title}",
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          if (isLastWatched) {
            Spacer(modifier = Modifier.width(6.dp))
            SmallOverlayBadge(text = "LAST", containerColor = MaterialTheme.colorScheme.primary)
          }
        }
        if (episode.description.isNotBlank()) {
          Text(
            text = episode.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
        if (episode.durationMinutes != null) {
          Text(
            text = "${episode.durationMinutes} min",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}
