package com.example.provider

import com.example.model.CompatibilityStatus
import com.example.model.ProviderManifest
import com.example.model.ProviderRuntimeType
import com.example.model.RemoteProviderDto
import com.example.model.TrustLevel

/**
 * Evaluates repository extension manifests for API compatibility and runtime safety.
 *
 * Security policy:
 * - Never executes downloaded .cs3, .dex, .jar, .apk, or .so code.
 * - Requires HTTPS URLs for remote feeds and metadata.
 * - Validates API version range and required manifest fields.
 */
object ProviderCompatibility {

  private val binaryExtensions = listOf(".cs3", ".dex", ".jar", ".apk", ".so", ".zip")

  fun evaluateRemoteProvider(
    dto: RemoteProviderDto,
    repositoryUrl: String,
    defaultApiVersion: Int = MyStreamProvider.CURRENT_EXTENSION_API_VERSION,
  ): ProviderManifest {
    val safeName = dto.name?.trim()?.take(80).orEmpty().ifEmpty { "Unnamed Extension" }
    val safeInternal = dto.internalName?.trim()?.take(80).orEmpty().ifEmpty { safeName }
    val safeId =
      dto.id?.trim()?.take(120).orEmpty().ifEmpty {
        val slug = safeInternal.lowercase().replace(Regex("[^a-z0-9._-]"), "_")
        "${repositoryUrl.hashCode().toUInt()}_$slug"
      }
    val apiVersion = dto.apiVersion ?: defaultApiVersion
    val version = (dto.version ?: 1).coerceAtLeast(1)
    val categories = (dto.categories + dto.tvTypes).map { it.trim() }.filter { it.isNotEmpty() }.distinct()

    val feedUrl = dto.feedUrl?.trim()?.takeIf { it.isNotEmpty() }
    val pluginUrl = dto.url?.trim()?.takeIf { it.isNotEmpty() }
    val baseUrl = dto.baseUrl?.trim()?.takeIf { it.isNotEmpty() }
    val iconUrl = dto.iconUrl?.trim()?.takeIf { it.startsWith("https://", ignoreCase = true) }

    val lowerPluginUrl = pluginUrl?.lowercase().orEmpty()
    val pointsToBinary = binaryExtensions.any { lowerPluginUrl.substringBefore('?').endsWith(it) }

    val (runtimeType, status, trust, note) =
      when {
        safeName == "Unnamed Extension" && feedUrl == null && pluginUrl == null -> {
          Quad(
            ProviderRuntimeType.REMOTE_JSON_FEED,
            CompatibilityStatus.INVALID_MANIFEST,
            TrustLevel.HTTPS_JSON_MANIFEST,
            "Manifest is missing a valid provider name or endpoint.",
          )
        }
        apiVersion < MyStreamProvider.MIN_SUPPORTED_API_VERSION ||
          apiVersion > MyStreamProvider.MAX_SUPPORTED_API_VERSION -> {
          Quad(
            ProviderRuntimeType.REMOTE_JSON_FEED,
            CompatibilityStatus.UNSUPPORTED_API_VERSION,
            TrustLevel.HTTPS_JSON_MANIFEST,
            "Extension targets API v$apiVersion; My Stream supports API v${MyStreamProvider.MIN_SUPPORTED_API_VERSION}..v${MyStreamProvider.MAX_SUPPORTED_API_VERSION}.",
          )
        }
        feedUrl != null -> {
          if (!feedUrl.startsWith("https://", ignoreCase = true)) {
            Quad(
              ProviderRuntimeType.REMOTE_JSON_FEED,
              CompatibilityStatus.INVALID_MANIFEST,
              TrustLevel.HTTPS_JSON_MANIFEST,
              "Feed URL must use HTTPS for secure playback metadata.",
            )
          } else {
            Quad(
              ProviderRuntimeType.REMOTE_JSON_FEED,
              CompatibilityStatus.COMPATIBLE,
              TrustLevel.HTTPS_JSON_MANIFEST,
              "Verified declarative HTTPS JSON feed provider.",
            )
          }
        }
        pointsToBinary || pluginUrl != null -> {
          Quad(
            ProviderRuntimeType.CLOUDSTREAM_COMPAT_MANIFEST,
            CompatibilityStatus.UNSUPPORTED_BINARY_FORMAT,
            TrustLevel.UNTRUSTED_BINARY_BLOCKED,
            "Blocked for safety: External compiled extension binaries (.cs3/.dex/.jar) are not executed in My Stream. Declarative JSON feed providers are supported.",
          )
        }
        else -> {
          Quad(
            ProviderRuntimeType.REMOTE_JSON_FEED,
            CompatibilityStatus.INVALID_MANIFEST,
            TrustLevel.HTTPS_JSON_MANIFEST,
            "No compatible HTTPS JSON feedUrl declared in extension manifest.",
          )
        }
      }

    return ProviderManifest(
      id = safeId,
      internalName = safeInternal,
      name = safeName,
      version = version,
      apiVersion = apiVersion,
      description = dto.description?.trim()?.take(400).orEmpty(),
      author = dto.author?.trim()?.take(80).orEmpty().ifEmpty { "Community" },
      language = dto.language?.trim()?.take(16).orEmpty().ifEmpty { "en" },
      categories = categories,
      iconUrl = iconUrl,
      baseUrl = baseUrl,
      feedUrl = feedUrl,
      pluginUrl = pluginUrl,
      fileSizeBytes = dto.fileSize,
      runtimeType = runtimeType,
      compatibilityStatus = status,
      trustLevel = trust,
      compatibilityNote = note,
      isInstalled = false,
      isEnabled = false,
      repositoryUrl = repositoryUrl,
    )
  }

  private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}
