package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.LibraryRepository
import com.example.data.repository.MediaCatalogRepository
import com.example.model.Episode
import com.example.model.MediaDetails
import com.example.model.MediaSummary
import com.example.model.MediaType
import com.example.model.StreamFormat
import com.example.model.StreamSource
import com.example.model.StreamUrlInspector
import com.example.model.UiState
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class PlayerUiState(
  val loadState: UiState<StreamSource> = UiState.Loading,
  val details: MediaDetails? = null,
  val currentEpisode: Episode? = null,
  val availableSources: List<StreamSource> = emptyList(),
  val selectedSourceIndex: Int = 0,
  val resumePositionMs: Long = 0L,
)

class PlayerViewModel(
  private val providerId: String,
  private val mediaId: String,
  private val initialEpisodeId: String?,
  private val initialSourceIndex: Int,
  private val localFilePath: String? = null,
  private val localTitle: String? = null,
  private val catalogRepository: MediaCatalogRepository,
  private val libraryRepository: LibraryRepository,
) : ViewModel() {

  private val _uiState = MutableStateFlow(PlayerUiState())
  val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

  init {
    loadPlayback()
  }

  fun loadPlayback(overrideSourceIndex: Int? = null, overrideEpisodeId: String? = initialEpisodeId) {
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(loadState = UiState.Loading)

      if (!localFilePath.isNullOrBlank()) {
        val file = File(localFilePath)
        if (!file.exists()) {
          _uiState.value = PlayerUiState(
            loadState = UiState.Error("Downloaded file could not be found on device.")
          )
          return@launch
        }
        val uriString = android.net.Uri.fromFile(file).toString()
        val offlineSource = StreamSource(
          id = "offline",
          name = "Downloaded Offline MP4",
          url = uriString,
          quality = "Offline",
          format = StreamFormat.MP4,
          providerId = providerId,
        )
        val offlineDetails = MediaDetails(
          summary = MediaSummary(
            id = mediaId,
            title = localTitle ?: file.nameWithoutExtension,
            mediaType = MediaType.MOVIE,
            providerId = providerId,
            providerName = "Offline Download",
          ),
          description = "",
        )
        _uiState.value = PlayerUiState(
          loadState = UiState.Success(offlineSource),
          details = offlineDetails,
          availableSources = listOf(offlineSource),
        )
        return@launch
      }

      val detailsResult = catalogRepository.getMediaDetails(providerId, mediaId)
      if (detailsResult.isFailure) {
        _uiState.value = _uiState.value.copy(
          loadState = UiState.Error(
            detailsResult.exceptionOrNull()?.message ?: "Unable to load media metadata."
          )
        )
        return@launch
      }

      val details = detailsResult.getOrThrow()
      val episode = overrideEpisodeId?.let { epId ->
        details.episodes.firstOrNull { it.id == epId }
      } ?: if (details.episodes.isNotEmpty() && overrideEpisodeId == null) {
        val saved = libraryRepository.getWatchProgressSync(providerId, mediaId)
        saved?.episodeId?.let { sId -> details.episodes.firstOrNull { it.id == sId } }
          ?: details.episodes.first()
      } else null

      val sourcesResult = catalogRepository.getStreamSources(providerId, mediaId, episode?.id)
      val rawSources = sourcesResult.getOrElse { details.streamSources }

      if (rawSources.isEmpty()) {
        _uiState.value = _uiState.value.copy(
          details = details,
          currentEpisode = episode,
          loadState = UiState.Error("No stream sources available for this title."),
        )
        return@launch
      }

      val idx = (overrideSourceIndex ?: initialSourceIndex).coerceIn(0, rawSources.lastIndex)
      val chosen = rawSources[idx]

      val urlCheck = StreamUrlInspector.validateHttpsStreamUrl(chosen.url)
      if (urlCheck.isFailure) {
        _uiState.value = _uiState.value.copy(
          details = details,
          currentEpisode = episode,
          availableSources = rawSources,
          selectedSourceIndex = idx,
          loadState = UiState.Error(urlCheck.exceptionOrNull()?.message ?: "Invalid stream URL."),
        )
        return@launch
      }

      val detectedFormat = StreamUrlInspector.detectFormat(chosen.url, chosen.format)
      if (detectedFormat == StreamFormat.UNSUPPORTED) {
        _uiState.value = _uiState.value.copy(
          details = details,
          currentEpisode = episode,
          availableSources = rawSources,
          selectedSourceIndex = idx,
          loadState = UiState.Error("Unsupported video format for stream '${chosen.name}'."),
        )
        return@launch
      }

      val savedProgress = libraryRepository.getWatchProgressSync(providerId, mediaId)
      val resumeMs = if (savedProgress != null && savedProgress.episodeId == episode?.id) {
        if (savedProgress.durationMs > 0 && savedProgress.positionMs > savedProgress.durationMs * 0.95) {
          0L
        } else {
          savedProgress.positionMs
        }
      } else 0L

      _uiState.value = PlayerUiState(
        loadState = UiState.Success(chosen.copy(format = detectedFormat)),
        details = details,
        currentEpisode = episode,
        availableSources = rawSources,
        selectedSourceIndex = idx,
        resumePositionMs = resumeMs,
      )
    }
  }

  fun switchStreamSource(index: Int) {
    loadPlayback(overrideSourceIndex = index, overrideEpisodeId = _uiState.value.currentEpisode?.id)
  }

  fun selectEpisode(episode: Episode) {
    loadPlayback(overrideSourceIndex = 0, overrideEpisodeId = episode.id)
  }

  fun saveProgress(positionMs: Long, durationMs: Long) {
    if (!localFilePath.isNullOrBlank()) return
    val details = _uiState.value.details ?: return
    val ep = _uiState.value.currentEpisode
    viewModelScope.launch {
      libraryRepository.savePlaybackProgress(
        mediaId = details.summary.id,
        providerId = details.summary.providerId,
        providerName = details.summary.providerName,
        title = details.summary.title,
        posterUrl = details.summary.posterUrl,
        mediaType = details.summary.mediaType,
        episodeId = ep?.id,
        seasonNumber = ep?.seasonNumber,
        episodeNumber = ep?.episodeNumber,
        episodeTitle = ep?.title,
        positionMs = positionMs,
        durationMs = durationMs,
      )
    }
  }
}
