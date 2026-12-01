package com.example.data.repository

import com.example.data.local.ProviderDao
import com.example.data.local.ProviderEntity
import com.example.data.local.RepositoryDao
import com.example.data.local.RepositoryEntity
import com.example.model.BuiltInRepoPreset
import com.example.model.CompatibilityStatus
import com.example.model.ProviderManifest
import com.example.model.ProviderRuntimeType
import com.example.model.RepositoryRecord
import com.example.model.TrustLevel
import com.example.network.RepositoryManifestParser
import com.example.provider.ProviderRegistry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class RepoManagerRepository(
  private val repositoryDao: RepositoryDao,
  private val providerDao: ProviderDao,
  private val manifestParser: RepositoryManifestParser,
  private val providerRegistry: ProviderRegistry,
) {
  private val json = Json { ignoreUnknownKeys = true }

  val builtInPresets: List<BuiltInRepoPreset> = manifestParser.builtInPresets

  val repositoriesFlow: Flow<List<RepositoryRecord>> =
    combine(
      repositoryDao.observeRepositories(),
      providerDao.observeAllProviders(),
    ) { repos, providers ->
      val providersByRepo = providers.map { it.toModel() }.groupBy { it.repositoryUrl }
      repos.map { repo ->
        RepositoryRecord(
          url = repo.url,
          name = repo.name,
          description = repo.description,
          version = repo.version,
          author = repo.author,
          lastSyncedAt = repo.lastSyncedAt,
          isBuiltInDefault = repo.isBuiltInDefault,
          providers = providersByRepo[repo.url].orEmpty(),
          lastError = repo.lastError,
        )
      }
    }

  val allProvidersFlow: Flow<List<ProviderManifest>> =
    providerDao.observeAllProviders().map { list ->
      val models = list.map { it.toModel() }
      providerRegistry.syncEnabledProviders(models)
      models
    }

  val enabledProvidersFlow: Flow<List<ProviderManifest>> =
    providerDao.observeEnabledProviders().map { list ->
      val models = list.map { it.toModel() }
      models
    }

  suspend fun seedDefaultRepositoriesIfEmpty() {
    if (repositoryDao.getRepositoryCount() > 0) return
    addRepository("mystream-demo")
    addRepository("3737")
  }

  suspend fun addRepository(rawInput: String): Result<RepositoryRecord> {
    val candidateUrl = manifestParser.resolveInputToUrl(rawInput)
    val existing = repositoryDao.getRepositoryByUrl(candidateUrl)
    if (existing != null) {
      return Result.failure(
        IllegalStateException("Repository '${existing.name}' is already added.")
      )
    }

    val (resolvedUrl, manifest) = manifestParser.fetchAndParseRepository(rawInput)
      .getOrElse { return Result.failure(it) }

    // Double-check duplicate after URL canonicalization
    val existingCanonical = repositoryDao.getRepositoryByUrl(resolvedUrl)
    if (existingCanonical != null) {
      return Result.failure(
        IllegalStateException("Repository '${existingCanonical.name}' is already added.")
      )
    }

    val now = System.currentTimeMillis()
    val isBuiltIn =
      resolvedUrl == RepositoryManifestParser.BUILTIN_DEMO_REPO_URL ||
        resolvedUrl == RepositoryManifestParser.BUILTIN_OPEN_ARCHIVE_REPO_URL ||
        resolvedUrl == RepositoryManifestParser.BUILTIN_ASIAN_DRAMA_REPO_URL

    val repoEntity = RepositoryEntity(
      url = resolvedUrl,
      name = manifest.name,
      description = manifest.description,
      version = manifest.version,
      author = manifest.author,
      lastSyncedAt = now,
      isBuiltInDefault = isBuiltIn,
      lastError = null,
    )
    repositoryDao.upsertRepository(repoEntity)

    val providerEntities = manifest.providers.map { it.toEntity(resolvedUrl) }
    providerDao.upsertProviders(providerEntities)

    return Result.success(
      RepositoryRecord(
        url = resolvedUrl,
        name = manifest.name,
        description = manifest.description,
        version = manifest.version,
        author = manifest.author,
        lastSyncedAt = now,
        isBuiltInDefault = isBuiltIn,
        providers = manifest.providers,
      )
    )
  }

  suspend fun refreshRepository(repoUrl: String): Result<RepositoryRecord> {
    val existingRepo = repositoryDao.getRepositoryByUrl(repoUrl)
      ?: return Result.failure(NoSuchElementException("Repository not found."))

    val fetched = manifestParser.fetchAndParseRepository(repoUrl)
    if (fetched.isFailure) {
      val err = fetched.exceptionOrNull()?.message ?: "Unable to refresh repository."
      repositoryDao.upsertRepository(existingRepo.copy(lastError = err))
      return Result.failure(fetched.exceptionOrNull() ?: IllegalStateException(err))
    }

    val (_, manifest) = fetched.getOrThrow()
    val existingProviders = providerDao.getProvidersForRepositorySync(repoUrl).associateBy { it.id }

    val mergedProviders = manifest.providers.map { fresh ->
      val prev = existingProviders[fresh.id]
      if (prev != null && fresh.compatibilityStatus == CompatibilityStatus.COMPATIBLE) {
        fresh.copy(isInstalled = prev.isInstalled, isEnabled = prev.isEnabled)
      } else {
        fresh
      }
    }

    val now = System.currentTimeMillis()
    repositoryDao.upsertRepository(
      existingRepo.copy(
        name = manifest.name,
        description = manifest.description,
        version = manifest.version,
        author = manifest.author,
        lastSyncedAt = now,
        lastError = null,
      )
    )
    providerDao.deleteProvidersForRepository(repoUrl)
    providerDao.upsertProviders(mergedProviders.map { it.toEntity(repoUrl) })

    return Result.success(
      RepositoryRecord(
        url = repoUrl,
        name = manifest.name,
        description = manifest.description,
        version = manifest.version,
        author = manifest.author,
        lastSyncedAt = now,
        isBuiltInDefault = existingRepo.isBuiltInDefault,
        providers = mergedProviders,
      )
    )
  }

  suspend fun removeRepository(repoUrl: String) {
    providerDao.deleteProvidersForRepository(repoUrl)
    repositoryDao.deleteRepository(repoUrl)
  }

  suspend fun installAndEnableProvider(providerId: String): Result<Unit> {
    val entity = providerDao.getProviderById(providerId)
      ?: return Result.failure(NoSuchElementException("Extension not found."))
    val model = entity.toModel()
    if (!model.isPlayableSupported) {
      return Result.failure(
        IllegalStateException(
          model.compatibilityNote.ifEmpty { "This extension is incompatible with My Stream." }
        )
      )
    }
    providerDao.updateInstallAndEnableState(providerId, installed = true, enabled = true)
    return Result.success(Unit)
  }

  suspend fun uninstallProvider(providerId: String) {
    providerDao.updateInstallAndEnableState(providerId, installed = false, enabled = false)
  }

  suspend fun setProviderEnabled(providerId: String, enabled: Boolean): Result<Unit> {
    val entity = providerDao.getProviderById(providerId)
      ?: return Result.failure(NoSuchElementException("Extension not found."))
    val model = entity.toModel()
    if (enabled && !model.isPlayableSupported) {
      return Result.failure(
        IllegalStateException(
          model.compatibilityNote.ifEmpty { "Extension cannot be enabled due to compatibility checks." }
        )
      )
    }
    providerDao.updateInstallAndEnableState(
      id = providerId,
      installed = if (enabled) true else entity.isInstalled,
      enabled = enabled,
    )
    return Result.success(Unit)
  }

  private fun ProviderManifest.toEntity(repoUrl: String): ProviderEntity = ProviderEntity(
    id = id,
    repositoryUrl = repoUrl,
    internalName = internalName,
    name = name,
    version = version,
    apiVersion = apiVersion,
    description = description,
    author = author,
    language = language,
    categoriesJson = json.encodeToString(categories),
    iconUrl = iconUrl,
    baseUrl = baseUrl,
    feedUrl = feedUrl,
    pluginUrl = pluginUrl,
    fileSizeBytes = fileSizeBytes,
    runtimeType = runtimeType.name,
    compatibilityStatus = compatibilityStatus.name,
    trustLevel = trustLevel.name,
    compatibilityNote = compatibilityNote,
    isInstalled = isInstalled,
    isEnabled = isEnabled,
  )

  private fun ProviderEntity.toModel(): ProviderManifest {
    val cats = runCatching { json.decodeFromString<List<String>>(categoriesJson) }.getOrDefault(emptyList())
    val rt = runCatching { ProviderRuntimeType.valueOf(runtimeType) }.getOrDefault(ProviderRuntimeType.REMOTE_JSON_FEED)
    val cs = runCatching { CompatibilityStatus.valueOf(compatibilityStatus) }.getOrDefault(CompatibilityStatus.INVALID_MANIFEST)
    val tl = runCatching { TrustLevel.valueOf(trustLevel) }.getOrDefault(TrustLevel.HTTPS_JSON_MANIFEST)
    return ProviderManifest(
      id = id,
      internalName = internalName,
      name = name,
      version = version,
      apiVersion = apiVersion,
      description = description,
      author = author,
      language = language,
      categories = cats,
      iconUrl = iconUrl,
      baseUrl = baseUrl,
      feedUrl = feedUrl,
      pluginUrl = pluginUrl,
      fileSizeBytes = fileSizeBytes,
      runtimeType = rt,
      compatibilityStatus = cs,
      trustLevel = tl,
      compatibilityNote = compatibilityNote,
      isInstalled = isInstalled,
      isEnabled = isEnabled,
      repositoryUrl = repositoryUrl,
    )
  }
}
