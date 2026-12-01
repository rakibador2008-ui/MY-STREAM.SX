package com.example.network

import com.example.model.BuiltInRepoPreset
import com.example.model.CompatibilityStatus
import com.example.model.ProviderManifest
import com.example.model.ProviderRuntimeType
import com.example.model.RemoteProviderDto
import com.example.model.RemoteRepositoryDto
import com.example.model.RepositoryManifest
import com.example.model.TrustLevel
import com.example.provider.MyStreamProvider
import com.example.provider.ProviderCompatibility
import kotlinx.serialization.json.Json

/**
 * Fetches and parses both native My Stream repository JSON manifests and
 * CloudStream-style repository index JSONs safely (no binary execution).
 */
class RepositoryManifestParser {

  private val json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    coerceInputValues = true
  }

  val builtInPresets: List<BuiltInRepoPreset> = listOf(
    BuiltInRepoPreset(
      shortcode = "mystream-demo",
      url = BUILTIN_DEMO_REPO_URL,
      title = "My Stream Demo Repo",
      description = "Pre-configured demo catalog with Demo Catalog, 4K HDHUB (Demo), and UHDmovies (Demo).",
      isLocalBuiltIn = true,
    ),
    BuiltInRepoPreset(
      shortcode = "3737",
      url = BUILTIN_OPEN_ARCHIVE_REPO_URL,
      title = "Anime & Open Commons Repo",
      description = "Starter repository featuring AniVortex (Demo), Open Cinema Archive, and compatibility check samples.",
      isLocalBuiltIn = true,
    ),
    BuiltInRepoPreset(
      shortcode = "drama-demo",
      url = BUILTIN_ASIAN_DRAMA_REPO_URL,
      title = "Asian Drama & Shorts Demo",
      description = "Demo repository featuring open-license Asian Drama & multi-episode test catalogs.",
      isLocalBuiltIn = true,
    ),
  )

  fun resolveInputToUrl(input: String): String {
    val trimmed = input.trim()
    val preset = builtInPresets.firstOrNull {
      it.shortcode.equals(trimmed, ignoreCase = true) || it.url.equals(trimmed, ignoreCase = true)
    }
    return preset?.url ?: trimmed
  }

  suspend fun fetchAndParseRepository(rawInput: String): Result<Pair<String, RepositoryManifest>> {
    val trimmed = rawInput.trim()
    if (trimmed.isEmpty()) {
      return Result.failure(
        IllegalArgumentException("Please enter an HTTPS repository URL or a short code (such as 'mystream-demo', '3737', or 'drama-demo').")
      )
    }

    val resolvedUrl = resolveInputToUrl(trimmed)

    when (resolvedUrl) {
      BUILTIN_DEMO_REPO_URL -> return Result.success(resolvedUrl to buildDemoRepositoryManifest())
      BUILTIN_OPEN_ARCHIVE_REPO_URL -> return Result.success(resolvedUrl to buildOpenArchiveStarterManifest())
      BUILTIN_ASIAN_DRAMA_REPO_URL -> return Result.success(resolvedUrl to buildAsianDramaDemoManifest())
    }

    val validUrl = NetworkClient.validateHttpsUrl(resolvedUrl)
      .getOrElse {
        return Result.failure(
          IllegalArgumentException(
            "Invalid repository URL or unknown short code '$trimmed'. Enter a valid https:// URL or try 'mystream-demo', '3737', or 'drama-demo'."
          )
        )
      }

    val rawJson = NetworkClient.fetchJsonText(validUrl)
      .getOrElse { return Result.failure(it) }

    val parsedRepo = parseRepositoryJson(rawJson, validUrl)
      .getOrElse { return Result.failure(it) }

    val additionalProviders = mutableListOf<ProviderManifest>()
    for (pluginListUrl in parsedRepo.pluginLists.take(10)) {
      if (!pluginListUrl.startsWith("https://", ignoreCase = true)) continue
      val listJson = NetworkClient.fetchJsonText(pluginListUrl).getOrNull() ?: continue
      val pluginDtos = runCatching { json.decodeFromString<List<RemoteProviderDto>>(listJson) }.getOrNull()
        ?: continue
      pluginDtos.forEach { dto ->
        additionalProviders += ProviderCompatibility.evaluateRemoteProvider(
          dto = dto,
          repositoryUrl = validUrl,
          defaultApiVersion = parsedRepo.manifestVersion,
        )
      }
    }

    val combinedProviders = (parsedRepo.providers + additionalProviders).distinctBy { it.id }
    return Result.success(
      validUrl to parsedRepo.copy(providers = combinedProviders)
    )
  }

  fun parseRepositoryJson(rawJson: String, sourceUrl: String): Result<RepositoryManifest> {
    return try {
      val dto = json.decodeFromString<RemoteRepositoryDto>(rawJson)
      val name = dto.name?.trim().orEmpty()
      if (name.isEmpty()) {
        return Result.failure(IllegalArgumentException("Invalid repository JSON: missing a 'name' field."))
      }
      val defaultApi = dto.apiVersion ?: MyStreamProvider.CURRENT_EXTENSION_API_VERSION
      val providers = dto.providers.map {
        ProviderCompatibility.evaluateRemoteProvider(
          dto = it,
          repositoryUrl = sourceUrl,
          defaultApiVersion = defaultApi,
        )
      }
      Result.success(
        RepositoryManifest(
          name = name.take(100),
          description = dto.description?.trim()?.take(500).orEmpty(),
          version = (dto.version ?: 1).coerceAtLeast(1),
          author = dto.author?.trim()?.take(80).orEmpty().ifEmpty { "Community" },
          manifestVersion = dto.manifestVersion ?: 1,
          pluginLists = dto.pluginLists.filter { it.startsWith("https://", ignoreCase = true) },
          providers = providers,
        )
      )
    } catch (_: Exception) {
      Result.failure(
        IllegalArgumentException("The repository file is not valid My Stream JSON. Please verify the URL and JSON syntax.")
      )
    }
  }

  fun buildDemoRepositoryManifest(): RepositoryManifest {
    val demoCatalog = ProviderManifest(
      id = DEMO_PROVIDER_ID,
      internalName = "DemoCatalog",
      name = "Demo Catalog",
      version = 1,
      apiVersion = MyStreamProvider.CURRENT_EXTENSION_API_VERSION,
      description = "Official built-in Creative Commons & open-license catalog for testing HLS, MP4, episodes, and search.",
      author = "My Stream",
      language = "en",
      categories = listOf("Movies", "Series", "Animation"),
      fileSizeBytes = 142 * 1024L,
      runtimeType = ProviderRuntimeType.BUILTIN_DEMO,
      compatibilityStatus = CompatibilityStatus.COMPATIBLE,
      trustLevel = TrustLevel.VERIFIED_BUILTIN,
      compatibilityNote = "Built-in verified demo provider.",
      isInstalled = true,
      isEnabled = true,
      repositoryUrl = BUILTIN_DEMO_REPO_URL,
    )
    val hdHubDemo = ProviderManifest(
      id = HDHUB_DEMO_PROVIDER_ID,
      internalName = "4KHDHUBDemo",
      name = "4K HDHUB (Demo)",
      version = 3,
      apiVersion = MyStreamProvider.CURRENT_EXTENSION_API_VERSION,
      description = "Demo source preset showcasing 4K/1080p open-license films and Asian Drama test entries.",
      author = "My Stream",
      language = "bn",
      categories = listOf("Movies", "Asian Drama"),
      fileSizeBytes = 218 * 1024L,
      runtimeType = ProviderRuntimeType.BUILTIN_DEMO,
      compatibilityStatus = CompatibilityStatus.COMPATIBLE,
      trustLevel = TrustLevel.VERIFIED_BUILTIN,
      compatibilityNote = "Built-in verified demo provider.",
      isInstalled = true,
      isEnabled = true,
      repositoryUrl = BUILTIN_DEMO_REPO_URL,
    )
    val uhdMoviesDemo = ProviderManifest(
      id = UHD_DEMO_PROVIDER_ID,
      internalName = "UHDmoviesDemo",
      name = "UHDmovies (Demo)",
      version = 2,
      apiVersion = MyStreamProvider.CURRENT_EXTENSION_API_VERSION,
      description = "Demo source preset showcasing UHD test movies and multi-season open anthology series.",
      author = "My Stream",
      language = "en",
      categories = listOf("Movies", "TV Series"),
      fileSizeBytes = 194 * 1024L,
      runtimeType = ProviderRuntimeType.BUILTIN_DEMO,
      compatibilityStatus = CompatibilityStatus.COMPATIBLE,
      trustLevel = TrustLevel.VERIFIED_BUILTIN,
      compatibilityNote = "Built-in verified demo provider.",
      isInstalled = true,
      isEnabled = true,
      repositoryUrl = BUILTIN_DEMO_REPO_URL,
    )
    return RepositoryManifest(
      name = "My Stream Demo Repo",
      description = "Built-in starter repository with verified public-domain demo streams.",
      version = 2,
      author = "My Stream",
      manifestVersion = 1,
      providers = listOf(demoCatalog, hdHubDemo, uhdMoviesDemo),
    )
  }

  fun buildOpenArchiveStarterManifest(): RepositoryManifest {
    val aniVortex = ProviderManifest(
      id = ANIVORTEX_DEMO_PROVIDER_ID,
      internalName = "AniVortexDemo",
      name = "AniVortex (Demo)",
      version = 16,
      apiVersion = MyStreamProvider.CURRENT_EXTENSION_API_VERSION,
      description = "Anime & animated open-movie demo provider with HLS & MP4 streams.",
      author = "My Stream Community",
      language = "en",
      categories = listOf("Anime", "Animation"),
      fileSizeBytes = 166 * 1024L,
      runtimeType = ProviderRuntimeType.BUILTIN_DEMO,
      compatibilityStatus = CompatibilityStatus.COMPATIBLE,
      trustLevel = TrustLevel.VERIFIED_BUILTIN,
      compatibilityNote = "Verified built-in anime demo catalog.",
      isInstalled = true,
      isEnabled = true,
      repositoryUrl = BUILTIN_OPEN_ARCHIVE_REPO_URL,
    )
    val openArchive = ProviderManifest(
      id = OPEN_ARCHIVE_PROVIDER_ID,
      internalName = "OpenCinemaArchive",
      name = "Open Cinema Archive (Demo)",
      version = 4,
      apiVersion = MyStreamProvider.CURRENT_EXTENSION_API_VERSION,
      description = "Curated Creative Commons animated shorts with adaptive streaming.",
      author = "My Stream Starter",
      language = "en",
      categories = listOf("Movies", "Anime"),
      fileSizeBytes = 98 * 1024L,
      runtimeType = ProviderRuntimeType.BUILTIN_DEMO,
      compatibilityStatus = CompatibilityStatus.COMPATIBLE,
      trustLevel = TrustLevel.VERIFIED_BUILTIN,
      compatibilityNote = "Verified built-in starter catalog.",
      isInstalled = true,
      isEnabled = false,
      repositoryUrl = BUILTIN_OPEN_ARCHIVE_REPO_URL,
    )
    val compatSampleProvider = ProviderManifest(
      id = "sample.compat.legacy_cs3",
      internalName = "LegacyBinarySample",
      name = "External Binary Sample (.cs3)",
      version = 3,
      apiVersion = 1,
      description = "Demonstrates how My Stream safely inspects and blocks untrusted executable extension binaries.",
      author = "Compatibility Demo",
      language = "en",
      categories = listOf("Movies"),
      pluginUrl = "https://example.invalid/plugins/LegacySample.cs3",
      fileSizeBytes = 64 * 1024L,
      runtimeType = ProviderRuntimeType.CLOUDSTREAM_COMPAT_MANIFEST,
      compatibilityStatus = CompatibilityStatus.UNSUPPORTED_BINARY_FORMAT,
      trustLevel = TrustLevel.UNTRUSTED_BINARY_BLOCKED,
      compatibilityNote = "Blocked for safety: External compiled extension binaries (.cs3/.dex/.jar) are not executed in My Stream.",
      isInstalled = false,
      isEnabled = false,
      repositoryUrl = BUILTIN_OPEN_ARCHIVE_REPO_URL,
    )
    return RepositoryManifest(
      name = "Anime & Open Commons Repo",
      description = "Anime demo streams, open archive shorts, and safe compatibility inspection sample.",
      version = 3,
      author = "My Stream Community",
      manifestVersion = 1,
      providers = listOf(aniVortex, openArchive, compatSampleProvider),
    )
  }

  private fun buildAsianDramaDemoManifest(): RepositoryManifest {
    val dramaProvider = ProviderManifest(
      id = ASIAN_DRAMA_DEMO_PROVIDER_ID,
      internalName = "AsianDramaCommons",
      name = "DramaVerse Commons (Demo)",
      version = 5,
      apiVersion = MyStreamProvider.CURRENT_EXTENSION_API_VERSION,
      description = "Sample Asian Drama & episodic anthology test catalog using open-license test streams.",
      author = "My Stream",
      language = "bn",
      categories = listOf("Asian Drama", "TV Series"),
      fileSizeBytes = 128 * 1024L,
      runtimeType = ProviderRuntimeType.BUILTIN_DEMO,
      compatibilityStatus = CompatibilityStatus.COMPATIBLE,
      trustLevel = TrustLevel.VERIFIED_BUILTIN,
      compatibilityNote = "Built-in verified Asian Drama demo catalog.",
      isInstalled = true,
      isEnabled = true,
      repositoryUrl = BUILTIN_ASIAN_DRAMA_REPO_URL,
    )
    return RepositoryManifest(
      name = "Asian Drama & Shorts Demo",
      description = "Sample Asian Drama series and open-license stream catalog.",
      version = 1,
      author = "My Stream",
      manifestVersion = 1,
      providers = listOf(dramaProvider),
    )
  }

  companion object {
    const val BUILTIN_DEMO_REPO_URL = "https://mystream.local/repositories/demo-catalog.json"
    const val BUILTIN_OPEN_ARCHIVE_REPO_URL = "https://mystream.local/repositories/open-commons.json"
    const val BUILTIN_ASIAN_DRAMA_REPO_URL = "https://mystream.local/repositories/asian-drama-demo.json"

    const val DEMO_PROVIDER_ID = "builtin.demo.publicdomain"
    const val HDHUB_DEMO_PROVIDER_ID = "builtin.demo.hdhub4k"
    const val UHD_DEMO_PROVIDER_ID = "builtin.demo.uhdmovies"
    const val ANIVORTEX_DEMO_PROVIDER_ID = "builtin.demo.anivortex"
    const val OPEN_ARCHIVE_PROVIDER_ID = "builtin.demo.openanimation"
    const val ASIAN_DRAMA_DEMO_PROVIDER_ID = "builtin.demo.asiandrama"
  }
}
