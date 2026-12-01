package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.MyStreamDatabase
import com.example.data.local.RepositoryEntity
import com.example.data.repository.RepoManagerRepository
import com.example.network.RepositoryManifestParser
import com.example.provider.ProviderRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MyStreamCoreTest {

  private lateinit var db: MyStreamDatabase
  private lateinit var parser: RepositoryManifestParser
  private lateinit var registry: ProviderRegistry
  private lateinit var repoManager: RepoManagerRepository

  @Before
  fun setup() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    db = Room.inMemoryDatabaseBuilder(context, MyStreamDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    parser = RepositoryManifestParser()
    registry = ProviderRegistry()
    repoManager = RepoManagerRepository(
      repositoryDao = db.repositoryDao(),
      providerDao = db.providerDao(),
      manifestParser = parser,
      providerRegistry = registry,
    )
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun `repository manager supports adding built-in repo and 40 persistent entries`() = runTest {
    val addDemo = repoManager.addRepository("mystream-demo")
    assertTrue(addDemo.isSuccess)

    // Verify duplicate prevention
    val dup = repoManager.addRepository("mystream-demo")
    assertTrue(dup.isFailure)

    // Verify 40 repository entries (>37 requirement) persist cleanly in Room
    for (i in 1..40) {
      db.repositoryDao().upsertRepository(
        RepositoryEntity(
          url = "https://example.com/repo_$i.json",
          name = "Test Repo $i",
          description = "Repo #$i",
          version = 1,
          author = "Author",
          lastSyncedAt = System.currentTimeMillis(),
        )
      )
    }

    val allRepos = repoManager.repositoriesFlow.first()
    assertEquals(41, allRepos.size)
  }
}
