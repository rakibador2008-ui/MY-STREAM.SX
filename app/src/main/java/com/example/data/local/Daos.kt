package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RepositoryDao {
  @Query("SELECT * FROM repositories ORDER BY isBuiltInDefault DESC, lastSyncedAt DESC")
  fun observeRepositories(): Flow<List<RepositoryEntity>>

  @Query("SELECT * FROM repositories WHERE url = :url LIMIT 1")
  suspend fun getRepositoryByUrl(url: String): RepositoryEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertRepository(entity: RepositoryEntity)

  @Query("DELETE FROM repositories WHERE url = :url")
  suspend fun deleteRepository(url: String)

  @Query("SELECT COUNT(*) FROM repositories")
  suspend fun getRepositoryCount(): Int
}

@Dao
interface ProviderDao {
  @Query("SELECT * FROM providers ORDER BY name ASC")
  fun observeAllProviders(): Flow<List<ProviderEntity>>

  @Query("SELECT * FROM providers WHERE repositoryUrl = :repoUrl ORDER BY name ASC")
  fun observeProvidersForRepository(repoUrl: String): Flow<List<ProviderEntity>>

  @Query("SELECT * FROM providers WHERE isInstalled = 1 AND isEnabled = 1 ORDER BY name ASC")
  fun observeEnabledProviders(): Flow<List<ProviderEntity>>

  @Query("SELECT * FROM providers WHERE id = :id LIMIT 1")
  suspend fun getProviderById(id: String): ProviderEntity?

  @Query("SELECT * FROM providers WHERE repositoryUrl = :repoUrl")
  suspend fun getProvidersForRepositorySync(repoUrl: String): List<ProviderEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertProviders(entities: List<ProviderEntity>)

  @Query("UPDATE providers SET isInstalled = :installed, isEnabled = :enabled WHERE id = :id")
  suspend fun updateInstallAndEnableState(id: String, installed: Boolean, enabled: Boolean)

  @Query("UPDATE providers SET isEnabled = :enabled WHERE id = :id")
  suspend fun updateEnabledState(id: String, enabled: Boolean)

  @Query("DELETE FROM providers WHERE repositoryUrl = :repoUrl")
  suspend fun deleteProvidersForRepository(repoUrl: String)
}

@Dao
interface FavoriteDao {
  @Query("SELECT * FROM favorites ORDER BY addedAt DESC")
  fun observeFavorites(): Flow<List<FavoriteEntity>>

  @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE mediaKey = :mediaKey)")
  fun observeIsFavorite(mediaKey: String): Flow<Boolean>

  @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE mediaKey = :mediaKey)")
  suspend fun isFavoriteSync(mediaKey: String): Boolean

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertFavorite(entity: FavoriteEntity)

  @Query("DELETE FROM favorites WHERE mediaKey = :mediaKey")
  suspend fun deleteFavorite(mediaKey: String)

  @Query("DELETE FROM favorites")
  suspend fun clearAll()
}

@Dao
interface WatchHistoryDao {
  @Query("SELECT * FROM watch_history ORDER BY lastWatchedAt DESC")
  fun observeWatchHistory(): Flow<List<WatchHistoryEntity>>

  @Query("SELECT * FROM watch_history WHERE mediaKey = :mediaKey LIMIT 1")
  fun observeWatchProgress(mediaKey: String): Flow<WatchHistoryEntity?>

  @Query("SELECT * FROM watch_history WHERE mediaKey = :mediaKey LIMIT 1")
  suspend fun getWatchProgressSync(mediaKey: String): WatchHistoryEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertWatchHistory(entity: WatchHistoryEntity)

  @Query("DELETE FROM watch_history WHERE mediaKey = :mediaKey")
  suspend fun deleteWatchHistoryItem(mediaKey: String)

  @Query("DELETE FROM watch_history")
  suspend fun clearAll()
}

@Dao
interface SearchHistoryDao {
  @Query("SELECT * FROM search_history ORDER BY searchedAt DESC LIMIT 20")
  fun observeSearchHistory(): Flow<List<SearchHistoryEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertQuery(entity: SearchHistoryEntity)

  @Query("DELETE FROM search_history WHERE query = :query")
  suspend fun deleteQuery(query: String)

  @Query("DELETE FROM search_history")
  suspend fun clearAll()
}

@Dao
interface RecentProviderDao {
  @Query("SELECT * FROM recent_providers ORDER BY lastUsedAt DESC LIMIT 12")
  fun observeRecentProviders(): Flow<List<RecentProviderEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertRecentProvider(entity: RecentProviderEntity)

  @Query("DELETE FROM recent_providers")
  suspend fun clearAll()
}

@Dao
interface DownloadDao {
  @Query("SELECT * FROM downloads ORDER BY createdAt DESC")
  fun observeDownloads(): Flow<List<DownloadEntity>>

  @Query("SELECT * FROM downloads WHERE downloadId = :downloadId LIMIT 1")
  suspend fun getDownloadById(downloadId: String): DownloadEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertDownload(entity: DownloadEntity)

  @Query("DELETE FROM downloads WHERE downloadId = :downloadId")
  suspend fun deleteDownload(downloadId: String)

  @Query("DELETE FROM downloads")
  suspend fun clearAll()
}
