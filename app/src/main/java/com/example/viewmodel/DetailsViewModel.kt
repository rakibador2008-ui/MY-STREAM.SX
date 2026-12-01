package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.DownloadRepository
import com.example.data.repository.LibraryRepository
import com.example.data.repository.MediaCatalogRepository
import com.example.data.repository.WatchProgressItem
import com.example.model.Episode
import com.example.model.MediaDetails
import com.example.model.StreamSource
import com.example.model.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DetailsUiState(
  val detailsState: UiState<MediaDetails> = UiState.Loading,
  val isFavorite: Boolean = false,
  val watchProgress: WatchProgressItem? = null,
  val selectedSeason: Int = 1,
  val selectedEpisode: Episode? = null,
  val activeStreamSources: List<StreamSource> = emptyList(),
  val isLoadingSources: Boolean = false,
  val sourceError: String? = null,
  val downloadFeedback: String? = null,
)

class DetailsViewModel(
  private val providerId: String,
  private val mediaId: String,
  private val catalogRepository: MediaCatalogRepository,
  private val libraryRepository: LibraryRepository,
  private val downloadRepository: DownloadRepository,
) : ViewModel() {

  private val detailsState = MutableStateFlow<UiState<MediaDetails>>(UiState.Loading)
  private val selectedSeason = MutableStateFlow(1)
  private val selectedEpisode = MutableStateFlow<Episode?>(null)
  private val activeStreamSources = MutableStateFlow<List<StreamSource>>(emptyList())
  private val isLoadingSources = MutableStateFlow(false)
  private val sourceError = MutableStateFlow<String?>(null)
  private val downloadFeedback = MutableStateFlow<String?>(null)

  val uiState: StateFlow<DetailsUiState> =
    combine(
      detailsState,
      libraryRepository.observeIsFavorite(providerId, mediaId),
      libraryRepository.observeWatchProgress(providerId, mediaId),
      selectedSeason,
      selectedEpisode,
      activeStreamSources,
      isLoadingSources,
      sourceError,
      downloadFeedback,
    ) { values ->
      @Suppress("UNCHECKED_CAST")
      DetailsUiState(
        detailsState = values[0] as UiState<MediaDetails>,
        isFavorite = values[1] as Boolean,
        watchProgress = values[2] as WatchProgressItem?,
        selectedSeason = values[3] as Int,
        selectedEpisode = values[4] as Episode?,
        activeStreamSources = values[5] as List<StreamSource>,
        isLoadingSources = values[6] as Boolean,
        sourceError = values[7] as String?,
        downloadFeedback = values[8] as String?,
      )
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = DetailsUiState(),
    )

  init {
    loadDetails()
  }

  fun loadDetails() {
    viewModelScope.launch {
      detailsState.value = UiState.Loading
      val res = catalogRepository.getMediaDetails(providerId, mediaId)
      if (res.isSuccess) {
        val details = res.getOrThrow()
        detailsState.value = UiState.Success(details)
        libraryRepository.recordProviderUsed(providerId, details.summary.providerName)

        if (details.episodes.isNotEmpty()) {
          val saved = libraryRepository.getWatchProgressSync(providerId, mediaId)
          val initialEp = saved?.episodeId?.let { savedId ->
            details.episodes.firstOrNull { it.id == savedId }
          } ?: details.episodes.first()
          selectedSeason.value = initialEp.seasonNumber
          selectEpisode(initialEp)
        } else {
          activeStreamSources.value = details.streamSources
          if (details.streamSources.isEmpty()) {
            loadStreamSources(episodeId = null)
          }
        }
      } else {
        detailsState.value = UiState.Error(
          res.exceptionOrNull()?.message ?: "Failed to load title details."
        )
      }
    }
  }

  fun selectSeason(season: Int) {
    selectedSeason.value = season
  }

  fun selectEpisode(episode: Episode) {
    selectedEpisode.value = episode
    selectedSeason.value = episode.seasonNumber
    loadStreamSources(episodeId = episode.id)
  }

  fun startDownload(source: StreamSource) {
    val details = (detailsState.value as? UiState.Success)?.data ?: return
    val ep = selectedEpisode.value
    val subtitle = if (ep != null) {
      "S${ep.seasonNumber} E${ep.episodeNumber} • ${ep.title}"
    } else {
      "${details.summary.providerName} • ${source.quality}"
    }
    val res = downloadRepository.enqueueDownload(
      mediaId = details.summary.id,
      providerId = details.summary.providerId,
      providerName = details.summary.providerName,
      title = details.summary.title,
      subtitle = subtitle,
      posterUrl = details.summary.posterUrl,
      source = source,
    )
    downloadFeedback.value = if (res.isSuccess) {
      "Started downloading '${details.summary.title}' (${source.quality}). Check Downloads tab."
    } else {
      res.exceptionOrNull()?.message ?: "Unable to start download."
    }
  }

  fun clearDownloadFeedback() {
    downloadFeedback.value = null
  }

  private fun loadStreamSources(episodeId: String?) {
    viewModelScope.launch {
      isLoadingSources.value = true
      sourceError.value = null
      val res = catalogRepository.getStreamSources(providerId, mediaId, episodeId)
      isLoadingSources.value = false
      if (res.isSuccess) {
        activeStreamSources.value = res.getOrThrow()
        if (activeStreamSources.value.isEmpty()) {
          sourceError.value = "No playable stream sources returned for this selection."
        }
      } else {
        sourceError.value = res.exceptionOrNull()?.message ?: "Failed to resolve stream sources."
      }
    }
  }

  fun toggleFavorite() {
    val current = detailsState.value as? UiState.Success ?: return
    viewModelScope.launch {
      libraryRepository.toggleFavorite(current.data.summary)
    }
  }
}
