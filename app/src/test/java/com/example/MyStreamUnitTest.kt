package com.example

import com.example.model.CompatibilityStatus
import com.example.model.MediaType
import com.example.model.StreamFormat
import com.example.model.StreamUrlInspector
import com.example.network.RepositoryManifestParser
import com.example.provider.DemoPublicDomainProvider
import com.example.provider.ProviderRegistry
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MyStreamUnitTest {

  private val parser = RepositoryManifestParser()

  @Test
  fun `parser blocks executable cs3 binary and validates https feed`() {
    val sampleJson = """
      {
        "name": "Test Repo",
        "version": 2,
        "author": "Tester",
        "providers": [
          {
            "id": "safe.feed",
            "name": "Safe JSON Feed",
            "version": 1,
            "apiVersion": 1,
            "feedUrl": "https://example.com/feed.json"
          },
          {
            "id": "unsafe.cs3",
            "name": "Legacy CS3",
            "version": 1,
            "apiVersion": 1,
            "url": "https://example.com/plugin.cs3"
          }
        ]
      }
    """.trimIndent()

    val result = parser.parseRepositoryJson(sampleJson, "https://example.com/repo.json")
    assertTrue(result.isSuccess)
    val repo = result.getOrThrow()
    assertEquals(2, repo.providers.size)
    assertEquals(CompatibilityStatus.COMPATIBLE, repo.providers[0].compatibilityStatus)
    assertEquals(CompatibilityStatus.UNSUPPORTED_BINARY_FORMAT, repo.providers[1].compatibilityStatus)
  }

  @Test
  fun `demo provider returns home feed, search results, episodes, and stream sources`() = runTest {
    val demoRepo = parser.buildDemoRepositoryManifest()
    val demoManifest = demoRepo.providers.first()
    val provider = DemoPublicDomainProvider(demoManifest)

    val home = provider.getHomeContent().getOrThrow()
    assertTrue(home.movies.isNotEmpty())
    assertTrue(home.series.isNotEmpty())

    val search = provider.search("Bunny").getOrThrow()
    assertEquals(1, search.size)
    assertEquals(MediaType.MOVIE, search.first().mediaType)

    val seriesId = home.series.first().id
    val episodes = provider.getEpisodes(seriesId).getOrThrow()
    assertTrue(episodes.size >= 4)

    val sources = provider.getStreamSources(seriesId, episodes.first().id).getOrThrow()
    assertTrue(sources.isNotEmpty())
    assertTrue(sources.first().url.startsWith("https://"))
  }

  @Test
  fun `provider registry syncs enabled providers and executes global search`() = runTest {
    val demoManifest = parser.buildDemoRepositoryManifest().providers.first().copy(
      isInstalled = true,
      isEnabled = true,
    )
    val registry = ProviderRegistry()
    registry.syncEnabledProviders(listOf(demoManifest))

    assertEquals(1, registry.getAllEnabledProviders().size)
    val groups = registry.searchAllEnabled("Sintel")
    assertEquals(1, groups.size)
    assertEquals(1, groups.first().results.size)
  }

  @Test
  fun `demo repository includes Demo Catalog, 4K HDHUB, UHDmovies, and anime repo`() = runTest {
    val demoRepo = parser.buildDemoRepositoryManifest()
    assertTrue(demoRepo.providers.size >= 3)
    assertTrue(demoRepo.providers.any { it.id == RepositoryManifestParser.HDHUB_DEMO_PROVIDER_ID })
    assertTrue(demoRepo.providers.any { it.id == RepositoryManifestParser.UHD_DEMO_PROVIDER_ID })

    val animeRepo = parser.buildOpenArchiveStarterManifest()
    assertTrue(animeRepo.providers.any { it.id == RepositoryManifestParser.ANIVORTEX_DEMO_PROVIDER_ID })
    assertTrue(animeRepo.providers.all { it.formattedFileSize.endsWith("KB") || it.formattedFileSize.endsWith("MB") })
  }

  @Test
  fun `demo provider supports category filters for anime and asian drama`() = runTest {
    val demoManifest = parser.buildDemoRepositoryManifest().providers.first()
    val provider = DemoPublicDomainProvider(demoManifest)

    val animeFeed = provider.getHomeContent("anime").getOrThrow()
    assertTrue(animeFeed.anime.isNotEmpty())

    val dramaFeed = provider.getHomeContent("asian_drama").getOrThrow()
    assertTrue(dramaFeed.asianDrama.isNotEmpty())
  }

  @Test
  fun `stream url inspector rejects non-https, accepts file uri, and detects HLS DASH MP4`() {
    assertTrue(StreamUrlInspector.validateHttpsStreamUrl("http://insecure.example/video.mp4").isFailure)
    assertTrue(StreamUrlInspector.validateHttpsStreamUrl("https://cdn.example/video.mp4").isSuccess)
    assertTrue(StreamUrlInspector.validateHttpsStreamUrl("file:///data/user/0/com.example/files/downloads/video.mp4").isSuccess)
    assertEquals(StreamFormat.HLS, StreamUrlInspector.detectFormat("https://cdn.example/master.m3u8"))
    assertEquals(StreamFormat.DASH, StreamUrlInspector.detectFormat("https://cdn.example/manifest.mpd"))
    assertEquals(StreamFormat.MP4, StreamUrlInspector.detectFormat("https://cdn.example/movie.mp4"))
  }
}
