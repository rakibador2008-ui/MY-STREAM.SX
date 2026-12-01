package com.example.provider

import com.example.model.Category
import com.example.model.Episode
import com.example.model.Genre
import com.example.model.HomeFeed
import com.example.model.MediaDetails
import com.example.model.MediaSummary
import com.example.model.MediaType
import com.example.model.ProviderManifest
import com.example.model.RemoteJsonFeedCatalogDto
import com.example.model.RemoteJsonFeedItemDto
import com.example.model.RemoteJsonFeedSourceDto
import com.example.model.StreamFormat
import com.example.model.StreamSource
import com.example.model.StreamUrlInspector
import com.example.network.NetworkClient
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json

/**
 * Declarative HTTPS JSON Feed Adapter implementing [MyStreamProvider].
 *
 * Safely loads structured JSON catalogs from an extension's `feedUrl` over HTTPS
 * without downloading or executing arbitrary executable code.
 */
class RemoteJsonFeedProvider(
  override val manifest: ProviderManifest,
) : MyStreamProvider {

  private val json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    coerceInputValues = true
  }

  private val cacheMutex = Mutex()
  private var cachedCatalog: RemoteJsonFeedCatalogDto? = null
  private var cachedAtMs: Long = 0L

  private suspend fun loadCatalog(forceRefresh: Boolean = false): Result<RemoteJsonFeedCatalogDto> =
    cacheMutex.withLock {
      val now = System.currentTimeMillis()
      val existing = cachedCatalog
      if (!forceRefresh && existing != null && (now - cachedAtMs) < CACHE_TTL_MS) {
        return Result.success(existing)
      }
      val feedUrl = manifest.feedUrl
        ?: return Result.failure(IllegalStateException("Provider '${manifest.name}' has no feedUrl."))

      val raw = NetworkClient.fetchJsonText(feedUrl).getOrElse { return Result.failure(it) }
      val parsed =
        try {
          json.decodeFromString<RemoteJsonFeedCatalogDto>(raw)
        } catch (e: Exception) {
          return Result.failure(
            IllegalArgumentException("Malformed JSON feed from ${manifest.name}: ${e.message}")
          )
        }
      cachedCatalog = parsed
      cachedAtMs = now
      Result.success(parsed)
    }

  override suspend fun getCategories(): Result<List<Category>> {
    val catalog = loadCatalog().getOrElse { return Result.failure(it) }
    val cats = catalog.categories.ifEmpty {
      listOf(Category("all", "All"), Category("movies", "Movies"), Category("series", "Series"))
    }
    return Result.success(cats)
  }

  override suspend fun getHomeContent(category: String?): Result<HomeFeed> {
    val catalog = loadCatalog(forceRefresh = true).getOrElse { return Result.failure(it) }
    val items = catalog.items.filter { item ->
      val lowerGenres = item.genres.map { it.lowercase() }
      when {
        category.isNullOrBlank() || category.equals("all", true) -> true
        category.equals("movies", true) -> !item.type.equals("series", true)
        category.equals("series", true) -> item.type.equals("series", true)
        category.equals("anime", true) -> lowerGenres.any { it.contains("anime") || it.contains("animation") }
        category.equals("asian_drama", true) -> lowerGenres.any {
          it.contains("asian") || it.contains("drama") || it.contains("k-drama")
        }
        else -> item.genres.any { it.equals(category, true) }
      }
    }

    val summaries = items.map { it.toSummary() }
    val featured = items.filter { it.featured }.map { it.toSummary() }.ifEmpty { summaries.take(3) }
    val trending = items.filter { it.trending }.map { it.toSummary() }
    val recent = items.filter { it.recentlyAdded }.map { it.toSummary() }.ifEmpty { summaries.take(8) }
    val movies = items.filter { !it.type.equals("series", true) }.map { it.toSummary() }
    val series = items.filter { it.type.equals("series", true) }.map { it.toSummary() }
    val anime = items.filter { item ->
      item.genres.any { it.equals("Anime", true) || it.equals("Animation", true) }
    }.map { it.toSummary() }
    val asianDrama = items.filter { item ->
      item.genres.any {
        it.contains("Asian", true) || it.contains("Drama", true)
      }
    }.map { it.toSummary() }

    return Result.success(
      HomeFeed(
        featured = featured,
        trending = trending,
        recentlyAdded = recent,
        movies = movies,
        series = series,
        anime = anime,
        asianDrama = asianDrama,
      )
    )
  }

  override suspend fun search(query: String): Result<List<MediaSummary>> {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return Result.success(emptyList())
    val catalog = loadCatalog().getOrElse { return Result.failure(it) }
    val matches = catalog.items.filter { item ->
      item.title.lowercase().contains(q) ||
        item.description.lowercase().contains(q) ||
        item.genres.any { it.lowercase().contains(q) }
    }.map { it.toSummary() }
    return Result.success(matches)
  }

  override suspend fun getMovieDetails(mediaId: String): Result<MediaDetails> {
    val catalog = loadCatalog().getOrElse { return Result.failure(it) }
    val item = catalog.items.firstOrNull { it.id == mediaId }
      ?: return Result.failure(NoSuchElementException("Item '$mediaId' not found in ${manifest.name}."))

    val episodes = item.episodes.map { ep ->
      Episode(
        id = ep.id,
        seriesId = item.id,
        seasonNumber = ep.seasonNumber,
        episodeNumber = ep.episodeNumber,
        title = ep.title,
        description = ep.description,
        thumbnailUrl = ep.thumbnailUrl,
        durationMinutes = ep.durationMinutes,
        releaseDate = ep.releaseDate,
      )
    }
    val seasons = episodes.map { it.seasonNumber }.distinct().sorted()
    val sources = item.sources.mapNotNull { it.toStreamSource(manifest.id) }

    return Result.success(
      MediaDetails(
        summary = item.toSummary(),
        description = item.description,
        genres = item.genres.map { Genre(it.lowercase(), it) },
        rating = item.rating,
        durationMinutes = item.durationMinutes,
        seasons = seasons,
        episodes = episodes,
        streamSources = sources,
        tags = item.tags,
      )
    )
  }

  override suspend fun getEpisodes(seriesId: String): Result<List<Episode>> {
    val details = getMovieDetails(seriesId).getOrElse { return Result.failure(it) }
    return Result.success(details.episodes)
  }

  override suspend fun getStreamSources(mediaId: String, episodeId: String?): Result<List<StreamSource>> {
    val catalog = loadCatalog().getOrElse { return Result.failure(it) }
    val item = catalog.items.firstOrNull { it.id == mediaId }
      ?: return Result.failure(NoSuchElementException("Item '$mediaId' not found."))

    val rawSources =
      if (episodeId != null) {
        item.episodes.firstOrNull { it.id == episodeId }?.sources ?: item.sources
      } else {
        item.sources
      }
    return Result.success(rawSources.mapNotNull { it.toStreamSource(manifest.id) })
  }

  private fun RemoteJsonFeedItemDto.toSummary(): MediaSummary {
    val mediaType = if (type.equals("series", true)) MediaType.SERIES else MediaType.MOVIE
    val lowerGenres = genres.map { it.lowercase() }
    val inferredTag = when {
      lowerGenres.any { it.contains("anime") || it.contains("animation") } -> "Anime"
      lowerGenres.any { it.contains("asian") || it.contains("k-drama") } -> "Asian Drama"
      mediaType == MediaType.SERIES -> "TV Series"
      else -> "Movies"
    }
    return MediaSummary(
      id = id,
      title = title,
      year = year,
      posterUrl = posterUrl,
      backdropUrl = backdropUrl,
      rating = rating,
      qualityLabel = qualityLabel,
      categoryTag = inferredTag,
      mediaType = mediaType,
      providerId = manifest.id,
      providerName = manifest.name,
      genres = genres.map { Genre(it.lowercase(), it) },
      description = description,
      isDemoContent = false,
    )
  }

  private fun RemoteJsonFeedSourceDto.toStreamSource(providerId: String): StreamSource? {
    val validatedUrl = StreamUrlInspector.validateHttpsStreamUrl(url).getOrNull() ?: return null
    val parsedFormat = when (format?.uppercase()) {
      "MP4" -> StreamFormat.MP4
      "HLS" -> StreamFormat.HLS
      "DASH" -> StreamFormat.DASH
      else -> StreamUrlInspector.detectFormat(validatedUrl)
    }
    return StreamSource(
      id = id ?: "${name}_${validatedUrl.hashCode()}",
      name = name,
      url = validatedUrl,
      quality = quality,
      format = parsedFormat,
      subtitles = subtitles,
      providerId = providerId,
    )
  }

  companion object {
    private const val CACHE_TTL_MS = 5 * 60 * 1000L
  }
}
