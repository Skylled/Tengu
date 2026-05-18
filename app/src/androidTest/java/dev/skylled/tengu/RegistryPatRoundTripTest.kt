package dev.skylled.tengu

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.skylled.tengu.data.local.Repo
import dev.skylled.tengu.data.local.TenguDatabase
import dev.skylled.tengu.data.registry.RepoRegistry
import dev.skylled.tengu.data.secrets.PatStore
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The data-layer round trip the spec asks for before any git code: register a
 * repo, store its PAT, read both back, then confirm removal wipes both.
 *
 * Instrumented because EncryptedSharedPreferences needs the Android keystore.
 */
@RunWith(AndroidJUnit4::class)
class RegistryPatRoundTripTest {

    private lateinit var db: TenguDatabase
    private lateinit var registry: RepoRegistry
    private lateinit var patStore: PatStore

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, TenguDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        registry = RepoRegistry(db.repoDao())
        patStore = PatStore(context)
    }

    @After
    fun tearDown() {
        db.close()
        patStore.remove(REPO_ID)
    }

    @Test
    fun registerStoreAndDecryptRoundTrip() = runBlocking {
        val repo = Repo(
            id = REPO_ID,
            displayName = "Notes",
            remoteUrl = "https://github.com/user/repo.git",
            defaultBranch = "main",
            username = "user",
            lastSyncAt = null,
            createdAt = 1_700_000_000_000L,
        )

        registry.add(repo)
        patStore.put(REPO_ID, "super-secret-token")

        assertEquals(repo, registry.find(REPO_ID))
        assertEquals("super-secret-token", patStore.get(REPO_ID))

        registry.remove(repo)
        patStore.remove(REPO_ID)

        assertNull(registry.find(REPO_ID))
        assertNull(patStore.get(REPO_ID))
    }

    private companion object {
        const val REPO_ID = "test-repo-id"
    }
}
