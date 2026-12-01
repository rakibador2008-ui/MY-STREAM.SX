package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.repository.WatchProgressItem
import com.example.model.MediaSummary
import com.example.ui.theme.AppSpacing

@Composable
fun SectionHeader(
  title: String,
  subtitle: String? = null,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = AppSpacing.md, vertical = AppSpacing.xs),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onBackground,
      )
      if (!subtitle.isNullOrBlank()) {
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
    if (actionLabel != null && onAction != null) {
      Text(
        text = actionLabel,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .clickable(onClick = onAction)
          .padding(horizontal = AppSpacing.xs, vertical = AppSpacing.xxs),
      )
    }
  }
}

@Composable
fun MediaPosterCard(
  item: MediaSummary,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .width(126.dp)
      .clip(MaterialTheme.shapes.medium)
      .clickable(onClick = onClick)
      .testTag("media_card_${item.id}"),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .aspectRatio(2f / 3f)
        .clip(MaterialTheme.shapes.medium)
        .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
      if (!item.posterUrl.isNullOrBlank()) {
        AsyncImage(
          model = item.posterUrl,
          contentDescription = item.title,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      } else {
        Box(
          modifier = Modifier.fillMaxSize(),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.Movie,
            contentDescription = item.title,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(36.dp),
          )
        }
      }

      // Top quality or Demo badge
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        if (!item.qualityLabel.isNullOrBlank()) {
          SmallOverlayBadge(text = item.qualityLabel)
        } else {
          Spacer(modifier = Modifier.width(1.dp))
        }
        if (item.isDemoContent) {
          SmallOverlayBadge(text = "DEMO", containerColor = MaterialTheme.colorScheme.primary)
        }
      }

      // Bottom rating badge if available
      if (item.rating != null) {
        Surface(
          color = Color.Black.copy(alpha = 0.72f),
          shape = RoundedCornerShape(6.dp),
          modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(6.dp),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Filled.Star,
              contentDescription = null,
              tint = Color(0xFFFFC107),
              modifier = Modifier.size(11.dp),
            )
            Spacer(modifier = Modifier.width(2.dp))
            Text(
              text = String.format("%.1f", item.rating),
              style = MaterialTheme.typography.labelSmall,
              color = Color.White,
            )
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = item.title,
      style = MaterialTheme.typography.titleSmall,
      color = MaterialTheme.colorScheme.onBackground,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis,
    )
    Text(
      text = buildString {
        if (item.year != null) append("${item.year} • ")
        append(item.categoryTag)
      },
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.primary,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Text(
      text = item.providerName,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
fun ContinueWatchingCard(
  item: WatchProgressItem,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier
      .width(210.dp)
      .clickable(onClick = onClick)
      .testTag("continue_card_${item.mediaId}"),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    shape = MaterialTheme.shapes.medium,
  ) {
    Column {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(114.dp)
          .background(MaterialTheme.colorScheme.surfaceContainerHigh),
      ) {
        if (!item.posterUrl.isNullOrBlank()) {
          AsyncImage(
            model = item.posterUrl,
            contentDescription = item.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        }
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.3f)),
          contentAlignment = Alignment.Center,
        ) {
          Surface(
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
            shape = RoundedCornerShape(50),
            modifier = Modifier.size(40.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = "Resume",
                tint = Color.White,
              )
            }
          }
        }
      }
      LinearProgressIndicator(
        progress = { item.progressFraction },
        modifier = Modifier
          .fillMaxWidth()
          .height(3.dp),
        color = MaterialTheme.colorScheme.primary,
        trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
      )
      Column(modifier = Modifier.padding(AppSpacing.xs)) {
        Text(
          text = item.title,
          style = MaterialTheme.typography.titleSmall,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        val sub = if (item.seasonNumber != null && item.episodeNumber != null) {
          "S${item.seasonNumber} E${item.episodeNumber} • ${item.episodeTitle.orEmpty()}"
        } else {
          item.providerName
        }
        Text(
          text = sub,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
fun HeroBanner(
  item: MediaSummary,
  isFavorite: Boolean,
  onPlay: () -> Unit,
  onDetails: () -> Unit,
  onToggleFavorite: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .fillMaxWidth()
      .height(340.dp)
      .background(MaterialTheme.colorScheme.surfaceVariant),
  ) {
    val imageUrl = item.backdropUrl ?: item.posterUrl
    if (!imageUrl.isNullOrBlank()) {
      AsyncImage(
        model = imageUrl,
        contentDescription = item.title,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    }

    // Cinematic bottom scrim
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = listOf(
              Color.Black.copy(alpha = 0.15f),
              Color.Black.copy(alpha = 0.45f),
              MaterialTheme.colorScheme.background,
            )
          )
        )
    )

    Column(
      modifier = Modifier
        .align(Alignment.BottomStart)
        .fillMaxWidth()
        .padding(AppSpacing.md),
    ) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (item.isDemoContent) {
          SmallOverlayBadge(text = "DEMO CATALOG", containerColor = MaterialTheme.colorScheme.primary)
        }
        SmallOverlayBadge(text = item.providerName)
        if (!item.qualityLabel.isNullOrBlank()) {
          SmallOverlayBadge(text = item.qualityLabel)
        }
      }

      Spacer(modifier = Modifier.height(AppSpacing.xs))

      Text(
        text = item.title,
        style = MaterialTheme.typography.headlineMedium,
        color = Color.White,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )

      if (item.genres.isNotEmpty()) {
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = item.genres.joinToString(" • ") { it.name },
          style = MaterialTheme.typography.bodySmall,
          color = Color.White.copy(alpha = 0.85f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Spacer(modifier = Modifier.height(AppSpacing.sm))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Button(
          onClick = onPlay,
          modifier = Modifier
            .weight(1f)
            .minimumInteractiveComponentSize()
            .testTag("hero_play_button"),
        ) {
          Icon(imageVector = Icons.Filled.PlayArrow, contentDescription = null)
          Spacer(modifier = Modifier.width(6.dp))
          Text("Play", fontWeight = FontWeight.SemiBold)
        }
        OutlinedButton(
          onClick = onDetails,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("hero_details_button"),
        ) {
          Icon(imageVector = Icons.Filled.Info, contentDescription = null, tint = Color.White)
          Spacer(modifier = Modifier.width(6.dp))
          Text("Details", color = Color.White)
        }
        OutlinedButton(
          onClick = onToggleFavorite,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("hero_favorite_button"),
        ) {
          Icon(
            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
            contentDescription = if (isFavorite) "Remove favorite" else "Add favorite",
            tint = if (isFavorite) MaterialTheme.colorScheme.primary else Color.White,
          )
        }
      }
    }
  }
}

@Composable
fun SmallOverlayBadge(
  text: String,
  containerColor: Color = Color.Black.copy(alpha = 0.72f),
) {
  Surface(
    color = containerColor,
    shape = RoundedCornerShape(6.dp),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      color = Color.White,
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
fun LoadingStateView(
  message: String = "Loading...",
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .fillMaxWidth()
      .padding(AppSpacing.xl),
    contentAlignment = Alignment.Center,
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
      Spacer(modifier = Modifier.height(AppSpacing.sm))
      Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
fun EmptyStateView(
  icon: ImageVector,
  title: String,
  message: String,
  primaryActionLabel: String? = null,
  onPrimaryAction: (() -> Unit)? = null,
  secondaryActionLabel: String? = null,
  onSecondaryAction: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .fillMaxWidth()
      .padding(AppSpacing.lg),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(AppSpacing.sm),
    ) {
      Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.size(68.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = icon,
            contentDescription = title,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(34.dp),
          )
        }
      }
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        textAlign = TextAlign.Center,
      )
      Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
      if (primaryActionLabel != null && onPrimaryAction != null) {
        Spacer(modifier = Modifier.height(4.dp))
        Button(
          onClick = onPrimaryAction,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("empty_primary_action"),
        ) {
          Text(primaryActionLabel)
        }
      }
      if (secondaryActionLabel != null && onSecondaryAction != null) {
        OutlinedButton(
          onClick = onSecondaryAction,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("empty_secondary_action"),
        ) {
          Text(secondaryActionLabel)
        }
      }
    }
  }
}

@Composable
fun ErrorStateView(
  message: String,
  onRetry: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .fillMaxWidth()
      .padding(AppSpacing.lg),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(AppSpacing.sm),
    ) {
      Icon(
        imageVector = Icons.Filled.ErrorOutline,
        contentDescription = "Error",
        tint = MaterialTheme.colorScheme.error,
        modifier = Modifier.size(44.dp),
      )
      Text(
        text = "Something went wrong",
        style = MaterialTheme.typography.titleMedium,
      )
      Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
      if (onRetry != null) {
        Button(
          onClick = onRetry,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("error_retry_button"),
        ) {
          Icon(imageVector = Icons.Filled.Refresh, contentDescription = null)
          Spacer(modifier = Modifier.width(6.dp))
          Text("Retry")
        }
      }
    }
  }
}
