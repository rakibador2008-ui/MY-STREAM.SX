package com.example.provider

import com.example.model.Category
import com.example.model.Episode
import com.example.model.HomeFeed
import com.example.model.MediaDetails
import com.example.model.MediaSummary
import com.example.model.ProviderManifest
import com.example.model.StreamSource

/**
 * My Stream Extension API (v1).
 *
 * Every provider must return structured domain models only — never UI components or views.
 * The My Stream host application owns all Compose UI rendering, navigation, local persistence,
 * and Media3 ExoPlayer playback.
 */
interface MyStreamProvider {
  val manifest: ProviderManifest

  /** Returns supported catalog categories (e.g., Movies, Series, Sci-Fi, Animation). */
  suspend fun getCategories(): Result<List<Category>>

  /** Returns home feed sections, optionally filtered by a category ID. */
  suspend fun getHomeContent(category: String? = null): Result<HomeFeed>

  /** Searches titles matching [query] within this provider. */
  suspend fun search(query: String): Result<List<MediaSummary>>

  /** Loads full metadata, genres, seasons/episodes, and initial stream sources for [mediaId]. */
  suspend fun getMovieDetails(mediaId: String): Result<MediaDetails>

  /** Loads episode list for a series identified by [seriesId]. */
  suspend fun getEpisodes(seriesId: String): Result<List<Episode>>

  /** Resolves playable HTTPS [StreamSource] entries for [mediaId] and optional [episodeId]. */
  suspend fun getStreamSources(mediaId: String, episodeId: String? = null): Result<List<StreamSource>>

  companion object {
    const val CURRENT_EXTENSION_API_VERSION = 1
    const val MIN_SUPPORTED_API_VERSION = 1
    const val MAX_SUPPORTED_API_VERSION = 2
  }
}
