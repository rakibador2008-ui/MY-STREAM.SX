package com.example.provider

import com.example.model.Category
import com.example.model.Episode
import com.example.model.Genre
import com.example.model.HomeFeed
import com.example.model.MediaCategoryFilter
import com.example.model.MediaDetails
import com.example.model.MediaSummary
import com.example.model.MediaType
import com.example.model.ProviderManifest
import com.example.model.StreamFormat
import com.example.model.StreamSource
import com.example.network.RepositoryManifestParser
import kotlinx.coroutines.delay

/**
 * Built-in clearly labeled Demo Catalog provider using open-license / Creative Commons
 * sample streams (Blender Foundation open movies & Mux/Google sample test streams).
 *
 * Tailors its catalog slice based on [manifest.id] so switching between Demo Catalog,
 * 4K HDHUB (Demo), UHDmovies (Demo), AniVortex (Demo), and DramaVerse Commons (Demo)
 * displays distinct provider-specific results across Movies, TV Series, Anime, and Asian Drama.
 */
class DemoPublicDomainProvider(
  override val manifest: ProviderManifest,
) : MyStreamProvider {

  private data class DemoEntry(
    val summary: MediaSummary,
    val description: String,
    val durationMinutes: Int?,
    val seasons: List<Int>,
    val episodes: List<Episode>,
    val sources: List<StreamSource>,
    val tags: List<String>,
    val categoryKeys: Set<String>,
    val isFeatured: Boolean = false,
    val isTrending: Boolean = false,
    val isRecent: Boolean = false,
  )

  private val fullCatalog: List<DemoEntry> by lazy {
    listOf(
      DemoEntry(
        summary = MediaSummary(
          id = "demo_big_buck_bunny",
          title = "Big Buck Bunny (Demo)",
          year = 2008,
          posterUrl = "https://peach.blender.org/wp-content/uploads/title_anouncement.jpg?x11217",
          backdropUrl = "https://peach.blender.org/wp-content/uploads/bbb-splash.png",
          rating = 8.4,
          qualityLabel = "4K / HLS",
          categoryTag = "মুভিসমূহ",
          mediaType = MediaType.MOVIE,
          providerId = manifest.id,
          providerName = manifest.name,
          genres = listOf(Genre("animation", "Animation"), Genre("comedy", "Comedy")),
          description = "Creative Commons open movie by the Blender Foundation. A gentle giant rabbit confronts three mischievous rodents.",
          isDemoContent = true,
        ),
        description = "Creative Commons Attribution 3.0 open movie produced by the Blender Foundation. Ideal for testing adaptive HLS and direct MP4 playback.",
        durationMinutes = 10,
        seasons = emptyList(),
        episodes = emptyList(),
        sources = listOf(
          StreamSource(
            id = "bbb_hls",
            name = "Mux Adaptive Stream (HLS)",
            url = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
            quality = "Adaptive HLS",
            format = StreamFormat.HLS,
            providerId = manifest.id,
          ),
          StreamSource(
            id = "bbb_mp4",
            name = "Google Sample CDN (MP4)",
            url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
            quality = "1080p MP4",
            format = StreamFormat.MP4,
            providerId = manifest.id,
          ),
        ),
        tags = listOf("Demo Catalog", "CC-BY 3.0", "HLS", "MP4"),
        categoryKeys = setOf("movies", "anime"),
        isFeatured = true,
        isTrending = true,
        isRecent = true,
      ),
      DemoEntry(
        summary = MediaSummary(
          id = "demo_tears_of_steel",
          title = "Tears of Steel (Demo)",
          year = 2012,
          posterUrl = "https://mango.blender.org/wp-content/uploads/2013/05/01_thom_celia_bridge.jpg",
          backdropUrl = "https://mango.blender.org/wp-content/uploads/2012/09/tos-poster.jpg",
          rating = 8.1,
          qualityLabel = "1080p MP4",
          categoryTag = "মুভিসমূহ",
          mediaType = MediaType.MOVIE,
          providerId = manifest.id,
          providerName = manifest.name,
          genres = listOf(Genre("scifi", "Sci-Fi"), Genre("action", "Action")),
          description = "Live-action & VFX open sci-fi short film set in a futuristic Amsterdam.",
          isDemoContent = true,
        ),
        description = "Blender Foundation Mango Open Movie (CC-BY). In a dystopian future, warriors and scientists attempt to save the world from destructive robots.",
        durationMinutes = 12,
        seasons = emptyList(),
        episodes = emptyList(),
        sources = listOf(
          StreamSource(
            id = "tos_mp4",
            name = "Sample CDN Direct (MP4)",
            url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4",
            quality = "1080p MP4",
            format = StreamFormat.MP4,
            providerId = manifest.id,
          ),
        ),
        tags = listOf("Demo Catalog", "Sci-Fi", "VFX", "CC-BY"),
        categoryKeys = setOf("movies"),
        isFeatured = true,
        isTrending = true,
      ),
      DemoEntry(
        summary = MediaSummary(
          id = "demo_sintel",
          title = "Sintel: Dragon Quest (Demo)",
          year = 2010,
          posterUrl = "https://durian.blender.org/wp-content/uploads/2010/06/05_comp_000272.jpg",
          backdropUrl = "https://durian.blender.org/wp-content/uploads/2010/09/sintel_poster_small.jpg",
          rating = 8.7,
          qualityLabel = "HD Anime",
          categoryTag = "এনিমে",
          mediaType = MediaType.MOVIE,
          providerId = manifest.id,
          providerName = manifest.name,
          genres = listOf(Genre("anime", "Anime"), Genre("fantasy", "Fantasy")),
          description = "A young wanderer embarks on a perilous quest to find a baby dragon she befriended.",
          isDemoContent = true,
        ),
        description = "Durian Open Movie Project by the Blender Foundation (CC-BY 3.0). A fantasy animated short following Sintel across desert and mountain realms.",
        durationMinutes = 15,
        seasons = emptyList(),
        episodes = emptyList(),
        sources = listOf(
          StreamSource(
            id = "sintel_mp4",
            name = "Google Sample CDN (MP4)",
            url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4",
            quality = "720p MP4",
            format = StreamFormat.MP4,
            providerId = manifest.id,
          ),
        ),
        tags = listOf("Demo Catalog", "Anime", "Fantasy"),
        categoryKeys = setOf("movies", "anime"),
        isTrending = true,
        isRecent = true,
      ),
      DemoEntry(
        summary = MediaSummary(
          id = "demo_elephants_dream",
          title = "Elephants Dream (Demo)",
          year = 2006,
          posterUrl = "https://orange.blender.org/wp-content/themes/orange/images/media/gallery/e_01.jpg",
          backdropUrl = "https://orange.blender.org/wp-content/themes/orange/images/media/gallery/e_04.jpg",
          rating = 7.4,
          qualityLabel = "HD MP4",
          categoryTag = "এনিমে",
          mediaType = MediaType.MOVIE,
          providerId = manifest.id,
          providerName = manifest.name,
          genres = listOf(Genre("anime", "Anime"), Genre("scifi", "Sci-Fi")),
          description = "The world's first open movie project exploring an infinite surreal machine.",
          isDemoContent = true,
        ),
        description = "Project Orange (CC-BY 2.5). Two characters, Proog and Emo, navigate an ever-shifting mechanical world.",
        durationMinutes = 11,
        seasons = emptyList(),
        episodes = emptyList(),
        sources = listOf(
          StreamSource(
            id = "ed_mp4",
            name = "Sample CDN (MP4)",
            url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4",
            quality = "720p MP4",
            format = StreamFormat.MP4,
            providerId = manifest.id,
          ),
        ),
        tags = listOf("Demo Catalog", "Anime", "Classic Open Movie"),
        categoryKeys = setOf("anime", "movies"),
        isRecent = true,
      ),
      DemoEntry(
        summary = MediaSummary(
          id = "demo_open_anthology_series",
          title = "Open Cinema Anthology (Demo)",
          year = 2024,
          posterUrl = "https://peach.blender.org/wp-content/uploads/bbb-splash.png",
          backdropUrl = "https://mango.blender.org/wp-content/uploads/2013/05/01_thom_celia_bridge.jpg",
          rating = 8.9,
          qualityLabel = "2 Seasons",
          categoryTag = "টিভি সিরিজ",
          mediaType = MediaType.SERIES,
          providerId = manifest.id,
          providerName = manifest.name,
          genres = listOf(Genre("series", "TV Series"), Genre("scifi", "Sci-Fi")),
          description = "Multi-season demo anthology bundling open-license test episodes for testing Season & Episode playback.",
          isDemoContent = true,
        ),
        description = "Demo series entry designed for testing season switching, episode selection, playback progress resumption, and next-episode tracking.",
        durationMinutes = 12,
        seasons = listOf(1, 2),
        episodes = listOf(
          Episode(
            id = "ep_s1e1",
            seriesId = "demo_open_anthology_series",
            seasonNumber = 1,
            episodeNumber = 1,
            title = "Forest Prologue (HLS Stream)",
            description = "Adaptive HLS test episode featuring Big Buck Bunny.",
            durationMinutes = 10,
            releaseDate = "Demo S1E1",
          ),
          Episode(
            id = "ep_s1e2",
            seriesId = "demo_open_anthology_series",
            seasonNumber = 1,
            episodeNumber = 2,
            title = "The Dragon's Trail (MP4 Stream)",
            description = "Direct MP4 test episode featuring Sintel.",
            durationMinutes = 15,
            releaseDate = "Demo S1E2",
          ),
          Episode(
            id = "ep_s2e1",
            seriesId = "demo_open_anthology_series",
            seasonNumber = 2,
            episodeNumber = 1,
            title = "Bridge Over Amsterdam (VFX Test)",
            description = "Season 2 premiere testing Tears of Steel 1080p MP4 playback.",
            durationMinutes = 12,
            releaseDate = "Demo S2E1",
          ),
          Episode(
            id = "ep_s2e2",
            seriesId = "demo_open_anthology_series",
            seasonNumber = 2,
            episodeNumber = 2,
            title = "Inside the Machine",
            description = "Season 2 finale testing Elephants Dream playback.",
            durationMinutes = 11,
            releaseDate = "Demo S2E2",
          ),
        ),
        sources = listOf(
          StreamSource(
            id = "series_default_hls",
            name = "Default HLS Stream",
            url = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
            quality = "Adaptive HLS",
            format = StreamFormat.HLS,
            providerId = manifest.id,
          ),
        ),
        tags = listOf("Demo Catalog", "Multi-Season", "TV Series"),
        categoryKeys = setOf("series"),
        isFeatured = true,
        isRecent = true,
      ),
      DemoEntry(
        summary = MediaSummary(
          id = "demo_seoul_horizon_drama",
          title = "Horizon of Dawn (Demo Drama)",
          year = 2025,
          posterUrl = "https://durian.blender.org/wp-content/uploads/2010/09/sintel_poster_small.jpg",
          backdropUrl = "https://durian.blender.org/wp-content/uploads/2010/06/05_comp_000272.jpg",
          rating = 8.6,
          qualityLabel = "Asian Drama",
          categoryTag = "এশিয়ান নাটক",
          mediaType = MediaType.SERIES,
          providerId = manifest.id,
          providerName = manifest.name,
          genres = listOf(Genre("asian_drama", "Asian Drama"), Genre("drama", "Drama")),
          description = "Sample Asian Drama episodic showcase backed by open Creative Commons test video streams.",
          isDemoContent = true,
        ),
        description = "Demo Asian Drama series entry showcasing multi-episode playback, Bengali/English category filtering, and stream switching.",
        durationMinutes = 14,
        seasons = listOf(1),
        episodes = listOf(
          Episode(
            id = "drama_s1e1",
            seriesId = "demo_seoul_horizon_drama",
            seasonNumber = 1,
            episodeNumber = 1,
            title = "Episode 1: First Light",
            description = "Opening episode using adaptive HLS open sample stream.",
            durationMinutes = 10,
            releaseDate = "Demo Drama E1",
          ),
          Episode(
            id = "drama_s1e2",
            seriesId = "demo_seoul_horizon_drama",
            seasonNumber = 1,
            episodeNumber = 2,
            title = "Episode 2: Distant Echo",
            description = "Second episode using 1080p MP4 open sample stream.",
            durationMinutes = 12,
            releaseDate = "Demo Drama E2",
          ),
        ),
        sources = listOf(
          StreamSource(
            id = "drama_hls",
            name = "Mux Adaptive Stream (HLS)",
            url = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
            quality = "Adaptive HLS",
            format = StreamFormat.HLS,
            providerId = manifest.id,
          ),
        ),
        tags = listOf("Demo Catalog", "Asian Drama", "Series"),
        categoryKeys = setOf("asian_drama", "series"),
        isTrending = true,
        isRecent = true,
      ),
    )
  }

  private val catalog: List<DemoEntry> by lazy {
    when (manifest.id) {
      RepositoryManifestParser.HDHUB_DEMO_PROVIDER_ID ->
        fullCatalog.filter { "movies" in it.categoryKeys || "asian_drama" in it.categoryKeys }
      RepositoryManifestParser.UHD_DEMO_PROVIDER_ID ->
        fullCatalog.filter { "movies" in it.categoryKeys || "series" in it.categoryKeys }
      RepositoryManifestParser.ANIVORTEX_DEMO_PROVIDER_ID,
      RepositoryManifestParser.OPEN_ARCHIVE_PROVIDER_ID ->
        fullCatalog.filter { "anime" in it.categoryKeys }
      RepositoryManifestParser.ASIAN_DRAMA_DEMO_PROVIDER_ID ->
        fullCatalog.filter { "asian_drama" in it.categoryKeys || "series" in it.categoryKeys }
      else -> fullCatalog
    }.ifEmpty { fullCatalog }
  }

  override suspend fun getCategories(): Result<List<Category>> {
    return Result.success(
      MediaCategoryFilter.entries.map { Category(it.id, it.label) }
    )
  }

  override suspend fun getHomeContent(category: String?): Result<HomeFeed> {
    delay(80)
    val cat = category?.trim()?.lowercase()
    val filtered =
      if (cat.isNullOrBlank() || cat == "all") {
        catalog
      } else {
        catalog.filter { entry ->
          cat in entry.categoryKeys ||
            entry.summary.genres.any { it.id.equals(cat, true) || it.name.equals(cat, true) }
        }
      }

    return Result.success(
      HomeFeed(
        featured = filtered.filter { it.isFeatured }.map { it.summary }.ifEmpty { filtered.take(2).map { it.summary } },
        trending = filtered.filter { it.isTrending }.map { it.summary },
        recentlyAdded = filtered.filter { it.isRecent }.map { it.summary },
        movies = filtered.filter { it.summary.mediaType == MediaType.MOVIE }.map { it.summary },
        series = filtered.filter { it.summary.mediaType == MediaType.SERIES }.map { it.summary },
        anime = filtered.filter { "anime" in it.categoryKeys }.map { it.summary },
        asianDrama = filtered.filter { "asian_drama" in it.categoryKeys }.map { it.summary },
      )
    )
  }

  override suspend fun search(query: String): Result<List<MediaSummary>> {
    delay(60)
    val q = query.trim().lowercase()
    if (q.isEmpty()) return Result.success(emptyList())
    val matches = catalog.filter { entry ->
      entry.summary.title.lowercase().contains(q) ||
        entry.description.lowercase().contains(q) ||
        entry.summary.categoryTag.lowercase().contains(q) ||
        entry.summary.genres.any { it.name.lowercase().contains(q) }
    }.map { it.summary }
    return Result.success(matches)
  }

  override suspend fun getMovieDetails(mediaId: String): Result<MediaDetails> {
    delay(60)
    val entry = fullCatalog.firstOrNull { it.summary.id == mediaId }
      ?: return Result.failure(NoSuchElementException("Demo item '$mediaId' not found."))
    return Result.success(
      MediaDetails(
        summary = entry.summary,
        description = entry.description,
        genres = entry.summary.genres,
        rating = entry.summary.rating,
        durationMinutes = entry.durationMinutes,
        seasons = entry.seasons,
        episodes = entry.episodes,
        streamSources = entry.sources,
        tags = entry.tags,
      )
    )
  }

  override suspend fun getEpisodes(seriesId: String): Result<List<Episode>> {
    val entry = fullCatalog.firstOrNull { it.summary.id == seriesId }
      ?: return Result.failure(NoSuchElementException("Series '$seriesId' not found."))
    return Result.success(entry.episodes)
  }

  override suspend fun getStreamSources(mediaId: String, episodeId: String?): Result<List<StreamSource>> {
    val entry = fullCatalog.firstOrNull { it.summary.id == mediaId }
      ?: return Result.failure(NoSuchElementException("Media '$mediaId' not found."))

    if (episodeId == null) {
      return Result.success(entry.sources)
    }

    val episodeSources = when (episodeId) {
      "ep_s1e1", "drama_s1e1" -> listOf(
        StreamSource(
          id = "${episodeId}_hls",
          name = "Adaptive HLS Stream",
          url = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
          quality = "Adaptive HLS",
          format = StreamFormat.HLS,
          providerId = manifest.id,
        ),
        StreamSource(
          id = "${episodeId}_mp4",
          name = "Direct MP4 Mirror",
          url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
          quality = "1080p MP4",
          format = StreamFormat.MP4,
          providerId = manifest.id,
        ),
      )
      "ep_s1e2" -> listOf(
        StreamSource(
          id = "ep_s1e2_mp4",
          name = "Direct MP4 Stream",
          url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4",
          quality = "720p MP4",
          format = StreamFormat.MP4,
          providerId = manifest.id,
        )
      )
      "ep_s2e1", "drama_s1e2" -> listOf(
        StreamSource(
          id = "${episodeId}_mp4",
          name = "Direct MP4 Stream",
          url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4",
          quality = "1080p MP4",
          format = StreamFormat.MP4,
          providerId = manifest.id,
        )
      )
      "ep_s2e2" -> listOf(
        StreamSource(
          id = "ep_s2e2_mp4",
          name = "Direct MP4 Stream",
          url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4",
          quality = "720p MP4",
          format = StreamFormat.MP4,
          providerId = manifest.id,
        )
      )
      else -> entry.sources
    }
    return Result.success(episodeSources)
  }
}
