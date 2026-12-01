package com.example.provider

import com.example.model.CompatibilityStatus
import com.example.model.MediaSummary
import com.example.model.ProviderManifest
import com.example.model.ProviderRuntimeType
import com.example.network.RepositoryManifestParser
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull

data class ProviderSearchGroup(
  val providerId: String,
  val providerName: String,
  val results: List<MediaSummary> = emptyList(),
  val errorMessage: String? = null,
)

/**
 * Central registry that instantiates and manages enabled [MyStreamProvider] instances
 * from verified [ProviderManifest] definitions.
 */
class ProviderRegistry {

  private val activeProviders = ConcurrentHashMap<String, MyStreamProvider>()

  fun syncEnabledProviders(manifests: List<ProviderManifest>) {
    val enabledCompatible = manifests.filter {
      it.isInstalled && it.isEnabled && it.compatibilityStatus == CompatibilityStatus.COMPATIBLE
    }
    val enabledIds = enabledCompatible.map { it.id }.toSet()

    // Remove disabled or uninstalled providers
    activeProviders.keys.toList().forEach { key ->
      if (key !in enabledIds) activeProviders.remove(key)
    }

    // Instantiate or refresh active providers
    enabledCompatible.forEach { manifest ->
      val current = activeProviders[manifest.id]
      if (current == null || current.manifest.version != manifest.version) {
        createProviderInstance(manifest)?.let { instance ->
          activeProviders[manifest.id] = instance
        }
      }
    }
  }

  fun getProvider(providerId: String): MyStreamProvider? = activeProviders[providerId]

  fun getAllEnabledProviders(): List<MyStreamProvider> =
    activeProviders.values.sortedBy { it.manifest.name.lowercase() }

  suspend fun searchAllEnabled(query: String): List<ProviderSearchGroup> = coroutineScope {
    val providers = getAllEnabledProviders()
    if (providers.isEmpty()) return@coroutineScope emptyList()

    providers.map { provider ->
      async {
        val result = withTimeoutOrNull(12_000L) {
          provider.search(query)
        }
        when {
          result == null -> ProviderSearchGroup(
            providerId = provider.manifest.id,
            providerName = provider.manifest.name,
            errorMessage = "Search timed out for ${provider.manifest.name}.",
          )
          result.isSuccess -> ProviderSearchGroup(
            providerId = provider.manifest.id,
            providerName = provider.manifest.name,
            results = result.getOrDefault(emptyList()),
          )
          else -> ProviderSearchGroup(
            providerId = provider.manifest.id,
            providerName = provider.manifest.name,
            errorMessage = result.exceptionOrNull()?.message ?: "Provider search failed.",
          )
        }
      }
    }.awaitAll()
  }

  private fun createProviderInstance(manifest: ProviderManifest): MyStreamProvider? {
    return when (manifest.runtimeType) {
      ProviderRuntimeType.BUILTIN_DEMO -> {
        DemoPublicDomainProvider(manifest)
      }
      ProviderRuntimeType.REMOTE_JSON_FEED -> {
        if (manifest.feedUrl.isNullOrBlank()) null else RemoteJsonFeedProvider(manifest)
      }
      ProviderRuntimeType.CLOUDSTREAM_COMPAT_MANIFEST -> {
        // Blocked by compatibility & security layer unless converted to a safe declarative feed
        null
      }
    }
  }
}
