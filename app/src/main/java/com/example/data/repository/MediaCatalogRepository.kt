package com.example.data.repository

import com.example.model.Episode
import com.example.model.HomeFeed
import com.example.model.MediaDetails
import com.example.model.MediaSummary
import com.example.model.StreamSource
import com.example.provider.ProviderRegistry
import com.example.provider.ProviderSearchGroup
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull

data class AggregatedHomeResult(
  val feed: HomeFeed,
  val providerErrors: List<String> = emptyList(),
)

class MediaCatalogRepository(
  private val providerRegistry: ProviderRegistry,
) {

  suspend fun loadHomeFeed(selectedProviderId: String? = null, category: String? = null): Result<AggregatedHomeResult> =
    coroutineScope {
      val enabled = providerRegistry.getAllEnabledProviders()
      if (enabled.isEmpty()) {
        return@coroutineScope Result.success(AggregatedHomeResult(HomeFeed()))
      }

      val targetProviders =
        if (!selectedProviderId.isNullOrBlank()) {
          enabled.filter { it.manifest.id == selectedProviderId }.ifEmpty { enabled }
        } else {
          enabled
        }

      val results = targetProviders.map { provider ->
        async {
          val res = withTimeoutOrNull(12_000L) {
            provider.getHomeContent(category)
          }
          provider.manifest.name to (res ?: Result.failure(Exception("Timed out loading ${provider.manifest.name}.")))
        }
      }.awaitAll()

      val featured = mutableListOf<MediaSummary>()
      val trending = mutableListOf<MediaSummary>()
      val recentlyAdded = mutableListOf<MediaSummary>()
      val movies = mutableListOf<MediaSummary>()
      val series = mutableListOf<MediaSummary>()
      val anime = mutableListOf<MediaSummary>()
      val asianDrama = mutableListOf<MediaSummary>()
      val errors = mutableListOf<String>()

      results.forEach { (name, result) ->
        if (result.isSuccess) {
          val feed = result.getOrThrow()
          featured += feed.featured
          trending += feed.trending
          recentlyAdded += feed.recentlyAdded
          movies += feed.movies
          series += feed.series
          anime += feed.anime
          asianDrama += feed.asianDrama
        } else {
          errors += "$name: ${result.exceptionOrNull()?.message ?: "Failed to load"}"
        }
      }

      val aggregated = HomeFeed(
        featured = featured.distinctBy { it.uniqueKey },
        trending = trending.distinctBy { it.uniqueKey },
        recentlyAdded = recentlyAdded.distinctBy { it.uniqueKey },
        movies = movies.distinctBy { it.uniqueKey },
        series = series.distinctBy { it.uniqueKey },
        anime = anime.distinctBy { it.uniqueKey },
        asianDrama = asianDrama.distinctBy { it.uniqueKey },
      )

      if (errors.size == targetProviders.size &&
        aggregated.featured.isEmpty() &&
        aggregated.movies.isEmpty() &&
        aggregated.series.isEmpty() &&
        aggregated.anime.isEmpty() &&
        aggregated.asianDrama.isEmpty()
      ) {
        Result.failure(IllegalStateException(errors.joinToString("\n")))
      } else {
        Result.success(AggregatedHomeResult(feed = aggregated, providerErrors = errors))
      }
    }

  suspend fun searchGlobal(query: String): List<ProviderSearchGroup> {
    return providerRegistry.searchAllEnabled(query)
  }

  suspend fun getMediaDetails(providerId: String, mediaId: String): Result<MediaDetails> {
    val provider = providerRegistry.getProvider(providerId)
      ?: return Result.failure(IllegalStateException("Provider '$providerId' is disabled or unavailable."))
    return provider.getMovieDetails(mediaId)
  }

  suspend fun getEpisodes(providerId: String, seriesId: String): Result<List<Episode>> {
    val provider = providerRegistry.getProvider(providerId)
      ?: return Result.failure(IllegalStateException("Provider '$providerId' is disabled or unavailable."))
    return provider.getEpisodes(seriesId)
  }

  suspend fun getStreamSources(
    providerId: String,
    mediaId: String,
    episodeId: String? = null,
  ): Result<List<StreamSource>> {
    val provider = providerRegistry.getProvider(providerId)
      ?: return Result.failure(IllegalStateException("Provider '$providerId' is disabled or unavailable."))
    return provider.getStreamSources(mediaId, episodeId)
  }
}
