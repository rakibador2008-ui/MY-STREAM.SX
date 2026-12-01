package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "repositories")
data class RepositoryEntity(
  @PrimaryKey val url: String,
  val name: String,
  val description: String,
  val version: Int,
  val author: String,
  val lastSyncedAt: Long,
  val isBuiltInDefault: Boolean = false,
  val lastError: String? = null,
)

@Entity(tableName = "providers")
data class ProviderEntity(
  @PrimaryKey val id: String,
  val repositoryUrl: String,
  val internalName: String,
  val name: String,
  val version: Int,
  val apiVersion: Int,
  val description: String,
  val author: String,
  val language: String,
  val categoriesJson: String,
  val iconUrl: String?,
  val baseUrl: String?,
  val feedUrl: String?,
  val pluginUrl: String?,
  val fileSizeBytes: Long?,
  val runtimeType: String,
  val compatibilityStatus: String,
  val trustLevel: String,
  val compatibilityNote: String,
  val isInstalled: Boolean,
  val isEnabled: Boolean,
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
  @PrimaryKey val mediaKey: String, // "$providerId::$mediaId"
  val mediaId: String,
  val providerId: String,
  val providerName: String,
  val title: String,
  val year: Int?,
  val posterUrl: String?,
  val backdropUrl: String?,
  val rating: Double?,
  val qualityLabel: String?,
  val mediaType: String,
  val description: String,
  val isDemoContent: Boolean,
  val addedAt: Long,
)

@Entity(tableName = "watch_history")
data class WatchHistoryEntity(
  @PrimaryKey val mediaKey: String, // "$providerId::$mediaId"
  val mediaId: String,
  val providerId: String,
  val providerName: String,
  val title: String,
  val posterUrl: String?,
  val mediaType: String,
  val episodeId: String?,
  val seasonNumber: Int?,
  val episodeNumber: Int?,
  val episodeTitle: String?,
  val positionMs: Long,
  val durationMs: Long,
  val lastWatchedAt: Long,
)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
  @PrimaryKey val query: String,
  val searchedAt: Long,
)

@Entity(tableName = "recent_providers")
data class RecentProviderEntity(
  @PrimaryKey val providerId: String,
  val providerName: String,
  val lastUsedAt: Long,
)

@Entity(tableName = "downloads")
data class DownloadEntity(
  @PrimaryKey val downloadId: String,
  val mediaId: String,
  val providerId: String,
  val providerName: String,
  val title: String,
  val subtitle: String,
  val posterUrl: String?,
  val sourceUrl: String,
  val localFilePath: String?,
  val status: String, // QUEUED, DOWNLOADING, COMPLETED, FAILED
  val progressPercent: Int,
  val downloadedBytes: Long,
  val totalBytes: Long,
  val errorMessage: String?,
  val createdAt: Long,
)
