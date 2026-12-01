package com.example.data.repository

import com.example.data.local.FavoriteDao
import com.example.data.local.FavoriteEntity
import com.example.data.local.RecentProviderDao
import com.example.data.local.RecentProviderEntity
import com.example.data.local.SearchHistoryDao
import com.example.data.local.SearchHistoryEntity
import com.example.data.local.WatchHistoryDao
import com.example.data.local.WatchHistoryEntity
import com.example.model.MediaSummary
import com.example.model.MediaType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class WatchProgressItem(
  val mediaKey: String,
  val mediaId: String,
  val providerId: String,
  val providerName: String,
  val title: String,
  val posterUrl: String?,
  val mediaType: MediaType,
  val episodeId: String?,
  val seasonNumber: Int?,
  val episodeNumber: Int?,
  val episodeTitle: String?,
  val positionMs: Long,
  val durationMs: Long,
  val lastWatchedAt: Long,
) {
  val progressFraction: Float
    get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}

class LibraryRepository(
  private val favoriteDao: FavoriteDao,
  private val watchHistoryDao: WatchHistoryDao,
  private val searchHistoryDao: SearchHistoryDao,
  private val recentProviderDao: RecentProviderDao,
) {

  val favoritesFlow: Flow<List<MediaSummary>> =
    favoriteDao.observeFavorites().map { list ->
      list.map {
        MediaSummary(
          id = it.mediaId,
          title = it.title,
          year = it.year,
          posterUrl = it.posterUrl,
          backdropUrl = it.backdropUrl,
          rating = it.rating,
          qualityLabel = it.qualityLabel,
          mediaType = runCatching { MediaType.valueOf(it.mediaType) }.getOrDefault(MediaType.MOVIE),
          providerId = it.providerId,
          providerName = it.providerName,
          description = it.description,
          isDemoContent = it.isDemoContent,
        )
      }
    }

  val watchHistoryFlow: Flow<List<WatchProgressItem>> =
    watchHistoryDao.observeWatchHistory().map { list ->
      list.map { it.toDomain() }
    }

  val searchHistoryFlow: Flow<List<String>> =
    searchHistoryDao.observeSearchHistory().map { list -> list.map { it.query } }

  val recentProvidersFlow: Flow<List<RecentProviderEntity>> =
    recentProviderDao.observeRecentProviders()

  fun observeIsFavorite(providerId: String, mediaId: String): Flow<Boolean> =
    favoriteDao.observeIsFavorite("$providerId::$mediaId")

  fun observeWatchProgress(providerId: String, mediaId: String): Flow<WatchProgressItem?> =
    watchHistoryDao.observeWatchProgress("$providerId::$mediaId").map { it?.toDomain() }

  suspend fun getWatchProgressSync(providerId: String, mediaId: String): WatchProgressItem? =
    watchHistoryDao.getWatchProgressSync("$providerId::$mediaId")?.toDomain()

  suspend fun toggleFavorite(summary: MediaSummary) {
    val key = summary.uniqueKey
    if (favoriteDao.isFavoriteSync(key)) {
      favoriteDao.deleteFavorite(key)
    } else {
      favoriteDao.insertFavorite(
        FavoriteEntity(
          mediaKey = key,
          mediaId = summary.id,
          providerId = summary.providerId,
          providerName = summary.providerName,
          title = summary.title,
          year = summary.year,
          posterUrl = summary.posterUrl,
          backdropUrl = summary.backdropUrl,
          rating = summary.rating,
          qualityLabel = summary.qualityLabel,
          mediaType = summary.mediaType.name,
          description = summary.description,
          isDemoContent = summary.isDemoContent,
          addedAt = System.currentTimeMillis(),
        )
      )
    }
  }

  suspend fun savePlaybackProgress(
    mediaId: String,
    providerId: String,
    providerName: String,
    title: String,
    posterUrl: String?,
    mediaType: MediaType,
    episodeId: String?,
    seasonNumber: Int?,
    episodeNumber: Int?,
    episodeTitle: String?,
    positionMs: Long,
    durationMs: Long,
  ) {
    val key = "$providerId::$mediaId"
    val now = System.currentTimeMillis()
    watchHistoryDao.upsertWatchHistory(
      WatchHistoryEntity(
        mediaKey = key,
        mediaId = mediaId,
        providerId = providerId,
        providerName = providerName,
        title = title,
        posterUrl = posterUrl,
        mediaType = mediaType.name,
        episodeId = episodeId,
        seasonNumber = seasonNumber,
        episodeNumber = episodeNumber,
        episodeTitle = episodeTitle,
        positionMs = positionMs.coerceAtLeast(0L),
        durationMs = durationMs.coerceAtLeast(0L),
        lastWatchedAt = now,
      )
    )
    recentProviderDao.upsertRecentProvider(
      RecentProviderEntity(
        providerId = providerId,
        providerName = providerName,
        lastUsedAt = now,
      )
    )
  }

  suspend fun recordProviderUsed(providerId: String, providerName: String) {
    recentProviderDao.upsertRecentProvider(
      RecentProviderEntity(
        providerId = providerId,
        providerName = providerName,
        lastUsedAt = System.currentTimeMillis(),
      )
    )
  }

  suspend fun removeWatchHistory(mediaKey: String) {
    watchHistoryDao.deleteWatchHistoryItem(mediaKey)
  }

  suspend fun clearWatchHistory() {
    watchHistoryDao.clearAll()
  }

  suspend fun clearFavorites() {
    favoriteDao.clearAll()
  }

  suspend fun recordSearchQuery(query: String) {
    val cleaned = query.trim()
    if (cleaned.isNotEmpty()) {
      searchHistoryDao.upsertQuery(
        SearchHistoryEntity(query = cleaned, searchedAt = System.currentTimeMillis())
      )
    }
  }

  suspend fun deleteSearchQuery(query: String) {
    searchHistoryDao.deleteQuery(query)
  }

  suspend fun clearSearchHistory() {
    searchHistoryDao.clearAll()
  }

  private fun WatchHistoryEntity.toDomain() = WatchProgressItem(
    mediaKey = mediaKey,
    mediaId = mediaId,
    providerId = providerId,
    providerName = providerName,
    title = title,
    posterUrl = posterUrl,
    mediaType = runCatching { MediaType.valueOf(mediaType) }.getOrDefault(MediaType.MOVIE),
    episodeId = episodeId,
    seasonNumber = seasonNumber,
    episodeNumber = episodeNumber,
    episodeTitle = episodeTitle,
    positionMs = positionMs,
    durationMs = durationMs,
    lastWatchedAt = lastWatchedAt,
  )
}
