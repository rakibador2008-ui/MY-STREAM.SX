package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [
    RepositoryEntity::class,
    ProviderEntity::class,
    FavoriteEntity::class,
    WatchHistoryEntity::class,
    SearchHistoryEntity::class,
    RecentProviderEntity::class,
    DownloadEntity::class,
  ],
  version = 2,
  exportSchema = false,
)
abstract class MyStreamDatabase : RoomDatabase() {
  abstract fun repositoryDao(): RepositoryDao
  abstract fun providerDao(): ProviderDao
  abstract fun favoriteDao(): FavoriteDao
  abstract fun watchHistoryDao(): WatchHistoryDao
  abstract fun searchHistoryDao(): SearchHistoryDao
  abstract fun recentProviderDao(): RecentProviderDao
  abstract fun downloadDao(): DownloadDao

  companion object {
    @Volatile
    private var INSTANCE: MyStreamDatabase? = null

    fun getInstance(context: Context): MyStreamDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          MyStreamDatabase::class.java,
          "my_stream_db",
        )
          .fallbackToDestructiveMigration(true)
          .build()
          .also { INSTANCE = it }
      }
    }
  }
}
