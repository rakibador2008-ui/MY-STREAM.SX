package com.example.ui.screens

import android.app.Activity
import android.content.pm.ActivityInfo
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.model.StreamFormat
import com.example.model.StreamSource
import com.example.model.UiState
import com.example.ui.theme.AppSpacing
import com.example.viewmodel.PlayerUiState
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
  uiState: PlayerUiState,
  onBack: () -> Unit,
  onRetryLoad: () -> Unit,
  onSwitchSource: (Int) -> Unit,
  onSaveProgress: (positionMs: Long, durationMs: Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val activity = context as? Activity

  var isFullscreen by remember { mutableStateOf(false) }
  var showControls by remember { mutableStateOf(true) }
  var showSourceDialog by remember { mutableStateOf(false) }
  var showTracksDialog by remember { mutableStateOf(false) }

  var isPlaying by remember { mutableStateOf(false) }
  var isBuffering by remember { mutableStateOf(true) }
  var playerError by remember { mutableStateOf<String?>(null) }
  var bufferingTimedOut by remember { mutableStateOf(false) }
  var retryNonce by remember { mutableIntStateOf(0) }

  var currentPositionMs by remember { mutableLongStateOf(0L) }
  var totalDurationMs by remember { mutableLongStateOf(0L) }
  var isSeeking by remember { mutableStateOf(false) }
  var currentTracks by remember { mutableStateOf(Tracks.EMPTY) }

  val exoPlayer = remember(context) {
    ExoPlayer.Builder(context).build()
  }

  // Handle fullscreen orientation + system bars
  LaunchedEffect(isFullscreen) {
    val window = activity?.window ?: return@LaunchedEffect
    val controller = WindowCompat.getInsetsController(window, window.decorView)
    if (isFullscreen) {
      activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
      controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
      controller.hide(WindowInsetsCompat.Type.systemBars())
    } else {
      activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
      controller.show(WindowInsetsCompat.Type.systemBars())
    }
  }

  DisposableEffect(exoPlayer) {
    val listener = object : Player.Listener {
      override fun onPlaybackStateChanged(playbackState: Int) {
        isBuffering = playbackState == Player.STATE_BUFFERING
        if (playbackState == Player.STATE_READY) {
          bufferingTimedOut = false
          playerError = null
          totalDurationMs = exoPlayer.duration.coerceAtLeast(0L)
        }
      }

      override fun onIsPlayingChanged(playing: Boolean) {
        isPlaying = playing
      }

      override fun onTracksChanged(tracks: Tracks) {
        currentTracks = tracks
      }

      override fun onPlayerError(error: PlaybackException) {
        isBuffering = false
        bufferingTimedOut = false
        playerError = friendlyPlaybackError(error)
      }
    }
    exoPlayer.addListener(listener)

    onDispose {
      onSaveProgress(exoPlayer.currentPosition.coerceAtLeast(0L), exoPlayer.duration.coerceAtLeast(0L))
      exoPlayer.removeListener(listener)
      exoPlayer.release()
      activity?.let { act ->
        act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        val controller = WindowCompat.getInsetsController(act.window, act.window.decorView)
        controller.show(WindowInsetsCompat.Type.systemBars())
      }
    }
  }

  // Load MediaItem whenever active StreamSource changes
  val activeSource = (uiState.loadState as? UiState.Success)?.data
  LaunchedEffect(activeSource?.url, retryNonce) {
    if (activeSource == null) return@LaunchedEffect
    playerError = null
    bufferingTimedOut = false
    isBuffering = true

    val mimeType = when (activeSource.format) {
      StreamFormat.HLS -> MimeTypes.APPLICATION_M3U8
      StreamFormat.DASH -> MimeTypes.APPLICATION_MPD
      StreamFormat.MP4 -> MimeTypes.VIDEO_MP4
      else -> null
    }

    val subtitles = activeSource.subtitles.map { sub ->
      MediaItem.SubtitleConfiguration.Builder(android.net.Uri.parse(sub.url))
        .setMimeType(sub.mimeType)
        .setLanguage(sub.language)
        .setLabel(sub.label)
        .build()
    }

    val mediaItem = MediaItem.Builder()
      .setUri(activeSource.url)
      .apply {
        if (mimeType != null) setMimeType(mimeType)
        if (subtitles.isNotEmpty()) setSubtitleConfigurations(subtitles)
      }
      .build()

    exoPlayer.setMediaItem(mediaItem)
    if (uiState.resumePositionMs > 0L) {
      exoPlayer.seekTo(uiState.resumePositionMs)
    }
    exoPlayer.prepare()
    exoPlayer.playWhenReady = true
  }

  // Timeout guard so player never gets stuck on an endless loading spinner
  LaunchedEffect(isBuffering, activeSource?.url, retryNonce) {
    if (isBuffering && activeSource != null && playerError == null) {
      delay(15_000L)
      if (exoPlayer.playbackState == Player.STATE_BUFFERING) {
        bufferingTimedOut = true
        playerError = "Stream buffering timed out. The server may be slow or unreachable."
      }
    }
  }

  // Poll playback position & persist progress periodically
  LaunchedEffect(exoPlayer, activeSource) {
    var ticks = 0
    while (true) {
      if (!isSeeking && exoPlayer.playbackState != Player.STATE_IDLE) {
        currentPositionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
        totalDurationMs = exoPlayer.duration.coerceAtLeast(0L)
      }
      ticks++
      if (ticks % 6 == 0 && activeSource != null && totalDurationMs > 0L) {
        onSaveProgress(currentPositionMs, totalDurationMs)
      }
      delay(500L)
    }
  }

  // Auto-hide controls after 4 seconds while playing
  LaunchedEffect(showControls, isPlaying) {
    if (showControls && isPlaying) {
      delay(4_000L)
      showControls = false
    }
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(Color.Black)
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
      ) {
        showControls = !showControls
      },
  ) {
    AndroidView(
      factory = { ctx ->
        PlayerView(ctx).apply {
          player = exoPlayer
          useController = false
          keepScreenOn = true
          resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
          layoutParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
          )
        }
      },
      modifier = Modifier.fillMaxSize(),
    )

    // Loading / Preparing state
    val showSpinner = uiState.loadState is UiState.Loading || (isBuffering && playerError == null && !bufferingTimedOut)
    if (showSpinner) {
      Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = if (uiState.loadState is UiState.Loading) "Resolving stream..." else "Buffering video...",
            color = Color.White,
            style = MaterialTheme.typography.bodyMedium,
          )
        }
      }
    }

    // Error card (stream resolution error, playback error, or buffering timeout)
    val effectiveError = (uiState.loadState as? UiState.Error)?.message ?: playerError
    if (effectiveError != null) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(Color.Black.copy(alpha = 0.78f))
          .padding(AppSpacing.lg),
        contentAlignment = Alignment.Center,
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(AppSpacing.sm),
        ) {
          Icon(
            imageVector = Icons.Filled.ErrorOutline,
            contentDescription = "Playback error",
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(48.dp),
          )
          Text(
            text = "Playback Issue",
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
          )
          Text(
            text = effectiveError,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.85f),
            textAlign = TextAlign.Center,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
            Button(
              onClick = {
                playerError = null
                bufferingTimedOut = false
                if (uiState.loadState is UiState.Error) onRetryLoad()
                else retryNonce++
              },
              modifier = Modifier.testTag("player_retry_button"),
            ) {
              Icon(Icons.Filled.Refresh, contentDescription = null)
              Spacer(modifier = Modifier.width(6.dp))
              Text("Retry")
            }
            if (uiState.availableSources.size > 1) {
              OutlinedButton(onClick = { showSourceDialog = true }) {
                Text("Switch Source", color = Color.White)
              }
            }
          }
        }
      }
    }

    // Custom Player Controls Overlay
    AnimatedVisibility(
      visible = showControls || effectiveError != null,
      enter = fadeIn(),
      exit = fadeOut(),
    ) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(Color.Black.copy(alpha = 0.42f))
          .systemBarsPadding()
          .padding(AppSpacing.md),
      ) {
        // Top bar
        Row(
          modifier = Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(
            onClick = {
              onSaveProgress(exoPlayer.currentPosition.coerceAtLeast(0L), exoPlayer.duration.coerceAtLeast(0L))
              onBack()
            },
            modifier = Modifier.testTag("player_back_button"),
          ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = uiState.details?.summary?.title ?: "Player",
              style = MaterialTheme.typography.titleMedium,
              color = Color.White,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            val subtitleText = buildString {
              uiState.currentEpisode?.let {
                append("S${it.seasonNumber} E${it.episodeNumber}: ${it.title}")
              }
              activeSource?.let {
                if (isNotEmpty()) append(" • ")
                append("${it.name} (${it.quality})")
              }
            }
            if (subtitleText.isNotEmpty()) {
              Text(
                text = subtitleText,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
          IconButton(
            onClick = { showTracksDialog = true },
            modifier = Modifier.testTag("player_tracks_button"),
          ) {
            Icon(Icons.Filled.Subtitles, contentDescription = "Audio & Subtitles", tint = Color.White)
          }
          if (uiState.availableSources.isNotEmpty()) {
            IconButton(
              onClick = { showSourceDialog = true },
              modifier = Modifier.testTag("player_sources_button"),
            ) {
              Icon(Icons.Filled.Settings, contentDescription = "Stream sources", tint = Color.White)
            }
          }
        }

        // Center playback controls
        if (effectiveError == null && activeSource != null) {
          Row(
            modifier = Modifier.align(Alignment.Center),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.xl),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            IconButton(
              onClick = { exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)) },
              modifier = Modifier
                .size(52.dp)
                .testTag("player_rewind_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Replay10,
                contentDescription = "Rewind 10 seconds",
                tint = Color.White,
                modifier = Modifier.size(34.dp),
              )
            }

            Surface(
              color = MaterialTheme.colorScheme.primary.copy(alpha = 0.92f),
              shape = CircleShape,
              modifier = Modifier
                .size(64.dp)
                .clickable {
                  if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                }
                .testTag("player_play_pause_button"),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                  contentDescription = if (isPlaying) "Pause" else "Play",
                  tint = Color.White,
                  modifier = Modifier.size(38.dp),
                )
              }
            }

            IconButton(
              onClick = {
                val target = exoPlayer.currentPosition + 10_000L
                val max = if (totalDurationMs > 0L) totalDurationMs else target
                exoPlayer.seekTo(target.coerceAtMost(max))
              },
              modifier = Modifier
                .size(52.dp)
                .testTag("player_forward_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Forward10,
                contentDescription = "Forward 10 seconds",
                tint = Color.White,
                modifier = Modifier.size(34.dp),
              )
            }
          }
        }

        // Bottom seek bar + fullscreen button
        Column(
          modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth(),
        ) {
          val maxDuration = totalDurationMs.coerceAtLeast(1L)
          Slider(
            value = currentPositionMs.coerceIn(0L, maxDuration).toFloat(),
            onValueChange = {
              isSeeking = true
              currentPositionMs = it.toLong()
            },
            onValueChangeFinished = {
              exoPlayer.seekTo(currentPositionMs)
              isSeeking = false
            },
            valueRange = 0f..maxDuration.toFloat(),
            colors = SliderDefaults.colors(
              thumbColor = MaterialTheme.colorScheme.primary,
              activeTrackColor = MaterialTheme.colorScheme.primary,
              inactiveTrackColor = Color.White.copy(alpha = 0.3f),
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("player_seek_slider"),
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "${formatDuration(currentPositionMs)} / ${formatDuration(totalDurationMs)}",
              style = MaterialTheme.typography.labelMedium,
              color = Color.White,
            )
            IconButton(
              onClick = { isFullscreen = !isFullscreen },
              modifier = Modifier.testTag("player_fullscreen_button"),
            ) {
              Icon(
                imageVector = if (isFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                contentDescription = if (isFullscreen) "Exit fullscreen" else "Fullscreen",
                tint = Color.White,
              )
            }
          }
        }
      }
    }
  }

  // Stream source switcher dialog
  if (showSourceDialog) {
    AlertDialog(
      onDismissRequest = { showSourceDialog = false },
      title = { Text("Select Stream Source") },
      text = {
        LazyColumn {
          itemsIndexed(uiState.availableSources) { index, source ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clickable {
                  showSourceDialog = false
                  onSwitchSource(index)
                }
                .padding(vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              RadioButton(
                selected = index == uiState.selectedSourceIndex,
                onClick = {
                  showSourceDialog = false
                  onSwitchSource(index)
                },
              )
              Spacer(modifier = Modifier.width(8.dp))
              Column {
                Text(source.name, style = MaterialTheme.typography.titleSmall)
                Text(
                  "${source.quality} • ${source.format.name}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showSourceDialog = false }) { Text("Close") }
      },
    )
  }

  // Audio & Subtitle track selector dialog
  if (showTracksDialog) {
    TrackSelectorDialog(
      tracks = currentTracks,
      onSelectAudioTrack = { group, trackIndex ->
        val params = exoPlayer.trackSelectionParameters.buildUpon()
          .clearOverridesOfType(C.TRACK_TYPE_AUDIO)
        if (group != null && trackIndex >= 0) {
          params.addOverride(TrackSelectionOverride(group.mediaTrackGroup, trackIndex))
        }
        exoPlayer.trackSelectionParameters = params.build()
      },
      onSelectSubtitleTrack = { group, trackIndex ->
        val params = exoPlayer.trackSelectionParameters.buildUpon()
          .clearOverridesOfType(C.TRACK_TYPE_TEXT)
        if (group == null) {
          params.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
        } else {
          params.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            .addOverride(TrackSelectionOverride(group.mediaTrackGroup, trackIndex))
        }
        exoPlayer.trackSelectionParameters = params.build()
      },
      onDismiss = { showTracksDialog = false },
    )
  }
}

@OptIn(UnstableApi::class)
@Composable
private fun TrackSelectorDialog(
  tracks: Tracks,
  onSelectAudioTrack: (Tracks.Group?, Int) -> Unit,
  onSelectSubtitleTrack: (Tracks.Group?, Int) -> Unit,
  onDismiss: () -> Unit,
) {
  val audioGroups = remember(tracks) {
    tracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }
  }
  val textGroups = remember(tracks) {
    tracks.groups.filter { it.type == C.TRACK_TYPE_TEXT }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Audio & Subtitles") },
    text = {
      LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Audiotrack, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Audio Tracks", style = MaterialTheme.typography.titleSmall)
          }
        }
        if (audioGroups.isEmpty()) {
          item {
            Text(
              "Default audio track only",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        } else {
          audioGroups.forEachIndexed { gIdx, group ->
            for (tIdx in 0 until group.length) {
              val format = group.getTrackFormat(tIdx)
              val label = format.label ?: format.language ?: "Audio ${gIdx + 1}.${tIdx + 1}"
              item(key = "aud_${gIdx}_$tIdx") {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                      onSelectAudioTrack(group, tIdx)
                      onDismiss()
                    }
                    .padding(vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  RadioButton(
                    selected = group.isTrackSelected(tIdx),
                    onClick = {
                      onSelectAudioTrack(group, tIdx)
                      onDismiss()
                    },
                  )
                  Text(label, style = MaterialTheme.typography.bodyMedium)
                }
              }
            }
          }
        }

        item {
          Spacer(modifier = Modifier.height(6.dp))
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Subtitles, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Subtitles", style = MaterialTheme.typography.titleSmall)
          }
        }
        item {
          val anyTextSelected = textGroups.any { it.isSelected }
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable {
                onSelectSubtitleTrack(null, -1)
                onDismiss()
              }
              .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            RadioButton(
              selected = !anyTextSelected,
              onClick = {
                onSelectSubtitleTrack(null, -1)
                onDismiss()
              },
            )
            Text("Off", style = MaterialTheme.typography.bodyMedium)
          }
        }
        textGroups.forEachIndexed { gIdx, group ->
          for (tIdx in 0 until group.length) {
            val format = group.getTrackFormat(tIdx)
            val label = format.label ?: format.language ?: "Subtitle ${gIdx + 1}.${tIdx + 1}"
            item(key = "sub_${gIdx}_$tIdx") {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable {
                    onSelectSubtitleTrack(group, tIdx)
                    onDismiss()
                  }
                  .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                RadioButton(
                  selected = group.isTrackSelected(tIdx),
                  onClick = {
                    onSelectSubtitleTrack(group, tIdx)
                    onDismiss()
                  },
                )
                Text(label, style = MaterialTheme.typography.bodyMedium)
              }
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text("Close") }
    },
  )
}

private fun formatDuration(ms: Long): String {
  if (ms <= 0L) return "00:00"
  val totalSeconds = ms / 1000L
  val hours = totalSeconds / 3600L
  val minutes = (totalSeconds % 3600L) / 60L
  val seconds = totalSeconds % 60L
  return if (hours > 0L) {
    String.format("%d:%02d:%02d", hours, minutes, seconds)
  } else {
    String.format("%02d:%02d", minutes, seconds)
  }
}

private fun friendlyPlaybackError(error: PlaybackException): String {
  return when (error.errorCode) {
    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ->
      "Network connection failed or timed out while streaming."
    PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
    PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND ->
      "Stream URL returned an error or is no longer available."
    PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
    PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED,
    PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
    PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED ->
      "Unsupported or malformed video format."
    PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
    PlaybackException.ERROR_CODE_DECODING_FAILED ->
      "Device video decoder could not play this stream format."
    else -> error.localizedMessage ?: "Playback failed (code ${error.errorCode})."
  }
}
