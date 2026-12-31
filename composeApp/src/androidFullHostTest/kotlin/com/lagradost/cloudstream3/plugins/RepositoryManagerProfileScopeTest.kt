package com.lagradost.cloudstream3.plugins

import android.app.Application
import android.content.Context
import com.lagradost.cloudstream3.CloudStreamApp
import com.lagradost.cloudstream3.ui.settings.extensions.RepositoryData
import com.lagradost.cloudstream3.utils.PREFERENCES_NAME
import kotlinx.coroutines.runBlocking
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class RepositoryManagerProfileScopeTest {
    private lateinit var context: Application

    @BeforeTest
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        preferences().edit().clear().commit()
        CloudStreamApp.context = context
        RepositoryManager.setActiveProfile(1)
    }

    @AfterTest
    fun tearDown() {
        RepositoryManager.setActiveProfile(1)
        preferences().edit().clear().commit()
    }

    @Test
    fun repositoriesRegisteredByOneProfileAreInvisibleToAnother() = runBlocking {
        RepositoryManager.addRepository(RepositoryData(null, "Repo A", "https://a.example/repo.json"))
        assertEquals(listOf("https://a.example/repo.json"), RepositoryManager.getRepositories().map { it.url })

        RepositoryManager.setActiveProfile(2)
        assertTrue(RepositoryManager.getRepositories().isEmpty())
        RepositoryManager.addRepository(RepositoryData(null, "Repo B", "https://b.example/repo.json"))
        assertEquals(listOf("https://b.example/repo.json"), RepositoryManager.getRepositories().map { it.url })

        RepositoryManager.setActiveProfile(1)
        assertEquals(listOf("https://a.example/repo.json"), RepositoryManager.getRepositories().map { it.url })
    }

    @Test
    fun removeOnlyAffectsTheActiveProfile() = runBlocking {
        val repo = RepositoryData(null, "Shared", "https://shared.example/repo.json")
        RepositoryManager.addRepository(repo)
        RepositoryManager.setActiveProfile(2)
        RepositoryManager.addRepository(repo)

        RepositoryManager.removeRepository(context, repo)
        assertTrue(RepositoryManager.getRepositories().isEmpty())
        RepositoryManager.setActiveProfile(1)
        assertEquals(1, RepositoryManager.getRepositories().size)
    }

    @Test
    fun legacyGlobalRegistryIsNeverImportedIntoAProfile() {
        preferences().edit().putString(RepositoryManager.REPOSITORIES_KEY, "[{\"iconUrl\":null,\"name\":\"Old\",\"url\":\"https://old.example/repo.json\"}]").commit()
        assertTrue(RepositoryManager.getRepositories().isEmpty())
        assertFalse(preferences().contains(RepositoryManager.REPOSITORIES_KEY))
    }

    @Test
    fun clearAllProfilesRemovesEveryProfileRegistryOnly() = runBlocking {
        RepositoryManager.addRepository(RepositoryData(null, "Repo A", "https://a.example/repo.json"))
        RepositoryManager.setActiveProfile(3)
        RepositoryManager.addRepository(RepositoryData(null, "Repo C", "https://c.example/repo.json"))
        preferences().edit().putString("unrelated", "keep").commit()

        RepositoryManager.clearAllProfiles(context)

        assertTrue(RepositoryManager.getRepositories().isEmpty())
        RepositoryManager.setActiveProfile(1)
        assertTrue(RepositoryManager.getRepositories().isEmpty())
        assertEquals("keep", preferences().getString("unrelated", null))
    }

    private fun preferences() = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
}
