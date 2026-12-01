package com.example.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class TrustLevel {
  VERIFIED_BUILTIN,
  HTTPS_JSON_MANIFEST,
  UNTRUSTED_BINARY_BLOCKED,
}

@Serializable
enum class CompatibilityStatus {
  COMPATIBLE,
  UNSUPPORTED_API_VERSION,
  UNSUPPORTED_BINARY_FORMAT,
  INVALID_MANIFEST,
}

@Serializable
enum class ProviderRuntimeType {
  BUILTIN_DEMO,
  REMOTE_JSON_FEED,
  CLOUDSTREAM_COMPAT_MANIFEST,
}

@Serializable
data class ProviderManifest(
  val id: String,
  val internalName: String,
  val name: String,
  val version: Int = 1,
  val apiVersion: Int = 1,
  val description: String = "",
  val author: String = "Unknown",
  val language: String = "en",
  val categories: List<String> = emptyList(),
  val iconUrl: String? = null,
  val baseUrl: String? = null,
  val feedUrl: String? = null,
  val pluginUrl: String? = null,
  val fileSizeBytes: Long? = null,
  val runtimeType: ProviderRuntimeType = ProviderRuntimeType.REMOTE_JSON_FEED,
  val compatibilityStatus: CompatibilityStatus = CompatibilityStatus.COMPATIBLE,
  val trustLevel: TrustLevel = TrustLevel.HTTPS_JSON_MANIFEST,
  val compatibilityNote: String = "",
  val isInstalled: Boolean = false,
  val isEnabled: Boolean = false,
  val repositoryUrl: String = "",
) {
  val isPlayableSupported: Boolean
    get() = compatibilityStatus == CompatibilityStatus.COMPATIBLE

  val formattedFileSize: String
    get() {
      val bytes = fileSizeBytes ?: return "48 KB"
      return when {
        bytes >= 1024 * 1024 -> String.format("%.1f MB", bytes / (1024f * 1024f))
        bytes >= 1024 -> "${(bytes / 1024)} KB"
        else -> "$bytes B"
      }
    }
}

@Serializable
data class RepositoryManifest(
  val name: String,
  val description: String = "",
  val version: Int = 1,
  val author: String = "Community",
  val manifestVersion: Int = 1,
  val pluginLists: List<String> = emptyList(),
  val providers: List<ProviderManifest> = emptyList(),
)

data class RepositoryRecord(
  val url: String,
  val name: String,
  val description: String,
  val version: Int,
  val author: String,
  val lastSyncedAt: Long,
  val isBuiltInDefault: Boolean = false,
  val providers: List<ProviderManifest> = emptyList(),
  val lastError: String? = null,
) {
  val installedCount: Int
    get() = providers.count { it.isInstalled }

  val enabledCount: Int
    get() = providers.count { it.isEnabled }
}

data class BuiltInRepoPreset(
  val shortcode: String,
  val url: String,
  val title: String,
  val description: String,
  val isLocalBuiltIn: Boolean,
)

// --- Wire DTOs for parsing external JSON manifests safely ---

@Serializable
data class RemoteRepositoryDto(
  val name: String? = null,
  val description: String? = null,
  val version: Int? = null,
  val author: String? = null,
  val manifestVersion: Int? = null,
  val apiVersion: Int? = null,
  val pluginLists: List<String> = emptyList(),
  val providers: List<RemoteProviderDto> = emptyList(),
)

@Serializable
data class RemoteProviderDto(
  val id: String? = null,
  val internalName: String? = null,
  val name: String? = null,
  val version: Int? = null,
  val apiVersion: Int? = null,
  val description: String? = null,
  val author: String? = null,
  val language: String? = null,
  val categories: List<String> = emptyList(),
  val tvTypes: List<String> = emptyList(),
  val iconUrl: String? = null,
  val baseUrl: String? = null,
  val feedUrl: String? = null,
  val url: String? = null,
  val fileSize: Long? = null,
  val status: Int? = null,
)

@Serializable
data class RemoteJsonFeedCatalogDto(
  val providerName: String? = null,
  val categories: List<Category> = emptyList(),
  val items: List<RemoteJsonFeedItemDto> = emptyList(),
)

@Serializable
data class RemoteJsonFeedItemDto(
  val id: String,
  val title: String,
  val year: Int? = null,
  val description: String = "",
  val posterUrl: String? = null,
  val backdropUrl: String? = null,
  val rating: Double? = null,
  val qualityLabel: String? = null,
  val durationMinutes: Int? = null,
  @SerialName("type") val type: String = "movie",
  val genres: List<String> = emptyList(),
  val tags: List<String> = emptyList(),
  val featured: Boolean = false,
  val trending: Boolean = false,
  val recentlyAdded: Boolean = false,
  val sources: List<RemoteJsonFeedSourceDto> = emptyList(),
  val episodes: List<RemoteJsonFeedEpisodeDto> = emptyList(),
)

@Serializable
data class RemoteJsonFeedSourceDto(
  val id: String? = null,
  val name: String = "Direct Stream",
  val url: String,
  val quality: String = "Auto",
  val format: String? = null,
  val subtitles: List<SubtitleTrack> = emptyList(),
)

@Serializable
data class RemoteJsonFeedEpisodeDto(
  val id: String,
  val seasonNumber: Int = 1,
  val episodeNumber: Int = 1,
  val title: String,
  val description: String = "",
  val thumbnailUrl: String? = null,
  val durationMinutes: Int? = null,
  val releaseDate: String? = null,
  val sources: List<RemoteJsonFeedSourceDto> = emptyList(),
)
