package com.example.model

import kotlinx.serialization.Serializable

/**
 * Shared UI state wrapper for asynchronous operations across My Stream.
 */
sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Empty(val message: String) : UiState<Nothing>
  data class Error(val message: String, val cause: Throwable? = null) : UiState<Nothing>
}

@Serializable
enum class MediaType {
  MOVIE,
  SERIES,
}

enum class MediaCategoryFilter(val id: String, val label: String) {
  ALL("all", "All"),
  MOVIES("movies", "মুভিসমূহ"),
  SERIES("series", "টিভি সিরিজ"),
  ANIME("anime", "এনিমে"),
  ASIAN_DRAMA("asian_drama", "এশিয়ান নাটক"),
}

@Serializable
data class Genre(
  val id: String,
  val name: String,
)

@Serializable
data class Category(
  val id: String,
  val name: String,
)

@Serializable
data class SubtitleTrack(
  val url: String,
  val label: String,
  val language: String = "en",
  val mimeType: String = "text/vtt",
)

@Serializable
enum class StreamFormat {
  MP4,
  HLS,
  DASH,
  AUTO,
  UNSUPPORTED,
}

@Serializable
data class StreamSource(
  val id: String,
  val name: String,
  val url: String,
  val quality: String = "Auto",
  val format: StreamFormat = StreamFormat.AUTO,
  val subtitles: List<SubtitleTrack> = emptyList(),
  val headers: Map<String, String> = emptyMap(),
  val providerId: String = "",
)

@Serializable
data class Episode(
  val id: String,
  val seriesId: String,
  val seasonNumber: Int,
  val episodeNumber: Int,
  val title: String,
  val description: String = "",
  val thumbnailUrl: String? = null,
  val durationMinutes: Int? = null,
  val releaseDate: String? = null,
)

@Serializable
data class Movie(
  val id: String,
  val title: String,
  val year: Int? = null,
  val description: String = "",
  val posterUrl: String? = null,
  val backdropUrl: String? = null,
  val genres: List<Genre> = emptyList(),
  val rating: Double? = null,
  val durationMinutes: Int? = null,
  val providerId: String,
  val providerName: String,
  val tags: List<String> = emptyList(),
)

@Serializable
data class Series(
  val id: String,
  val title: String,
  val year: Int? = null,
  val description: String = "",
  val posterUrl: String? = null,
  val backdropUrl: String? = null,
  val genres: List<Genre> = emptyList(),
  val rating: Double? = null,
  val totalSeasons: Int = 1,
  val episodes: List<Episode> = emptyList(),
  val providerId: String,
  val providerName: String,
  val tags: List<String> = emptyList(),
)

@Serializable
data class MediaSummary(
  val id: String,
  val title: String,
  val year: Int? = null,
  val posterUrl: String? = null,
  val backdropUrl: String? = null,
  val rating: Double? = null,
  val qualityLabel: String? = null,
  val categoryTag: String = "Movies",
  val mediaType: MediaType,
  val providerId: String,
  val providerName: String,
  val genres: List<Genre> = emptyList(),
  val description: String = "",
  val isDemoContent: Boolean = false,
) {
  val uniqueKey: String
    get() = "$providerId::$id"
}

@Serializable
data class MediaDetails(
  val summary: MediaSummary,
  val description: String,
  val genres: List<Genre> = emptyList(),
  val rating: Double? = null,
  val durationMinutes: Int? = null,
  val seasons: List<Int> = emptyList(),
  val episodes: List<Episode> = emptyList(),
  val streamSources: List<StreamSource> = emptyList(),
  val tags: List<String> = emptyList(),
)

@Serializable
data class HomeFeed(
  val featured: List<MediaSummary> = emptyList(),
  val trending: List<MediaSummary> = emptyList(),
  val recentlyAdded: List<MediaSummary> = emptyList(),
  val movies: List<MediaSummary> = emptyList(),
  val series: List<MediaSummary> = emptyList(),
  val anime: List<MediaSummary> = emptyList(),
  val asianDrama: List<MediaSummary> = emptyList(),
)

object StreamUrlInspector {
  private val unsupportedExtensions = listOf(".torrent", ".magnet", ".zip", ".rar", ".exe", ".apk")

  fun validateHttpsStreamUrl(url: String): Result<String> {
    val trimmed = url.trim()
    if (trimmed.isEmpty()) {
      return Result.failure(IllegalArgumentException("Stream URL is empty."))
    }
    val lower = trimmed.lowercase()
    if (!lower.startsWith("https://") && !lower.startsWith("file://")) {
      return Result.failure(
        IllegalArgumentException("Only secure HTTPS streams or local downloaded files are supported.")
      )
    }
    if (unsupportedExtensions.any { lower.substringBefore('?').endsWith(it) }) {
      return Result.failure(
        IllegalArgumentException("Unsupported stream container format.")
      )
    }
    return Result.success(trimmed)
  }

  fun detectFormat(url: String, declaredFormat: StreamFormat = StreamFormat.AUTO): StreamFormat {
    if (declaredFormat != StreamFormat.AUTO) return declaredFormat
    val path = url.trim().lowercase().substringBefore('?').substringBefore('#')
    return when {
      path.endsWith(".m3u8") -> StreamFormat.HLS
      path.endsWith(".mpd") -> StreamFormat.DASH
      path.endsWith(".mp4") || path.endsWith(".m4v") || path.endsWith(".webm") || path.endsWith(".mkv") ->
        StreamFormat.MP4
      path.startsWith("https://") || path.startsWith("file://") -> StreamFormat.AUTO
      else -> StreamFormat.UNSUPPORTED
    }
  }
}
