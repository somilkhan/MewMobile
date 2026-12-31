package com.nuvio.app.features.cloudstream

import android.app.Application
import android.content.Context
import com.lagradost.cloudstream3.CloudStreamApp
import com.lagradost.cloudstream3.plugins.RepositoryManager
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
import kotlin.test.assertNull
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class CloudStreamLocalStateTest {
    private lateinit var context: Application

    @BeforeTest
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences("nuvio_cloudstream", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        CloudStreamApp.context = context
        CloudStreamPlatformStorage.initialize(context)
    }

    @AfterTest
    fun tearDown() {
        CloudStreamPlatformStorage.setActiveProfile(1)
    }

    @Test
    fun activeStorageProfileAlsoScopesTheNativeRepositoryRegistry() = runBlocking {
        CloudStreamPlatformStorage.setActiveProfile(4)
        RepositoryManager.addRepository(RepositoryData(null, "Repo", "https://p4.example/repo.json"))
        CloudStreamPlatformStorage.setActiveProfile(5)
        assertTrue(RepositoryManager.getRepositories().isEmpty())
        CloudStreamPlatformStorage.setActiveProfile(4)
        assertEquals(1, RepositoryManager.getRepositories().size)
    }

    @Test
    fun clearLocalStateWipesEveryProfileStateAndNativeRegistry() = runBlocking {
        CloudStreamPlatformStorage.saveState(1, "{\"profile\":1}")
        CloudStreamPlatformStorage.saveState(2, "{\"profile\":2}")
        CloudStreamPlatformStorage.setActiveProfile(2)
        RepositoryManager.addRepository(RepositoryData(null, "Repo", "https://p2.example/repo.json"))

        CloudStreamRepository.clearLocalState()

        assertNull(CloudStreamPlatformStorage.loadState(1))
        assertNull(CloudStreamPlatformStorage.loadState(2))
        CloudStreamPlatformStorage.setActiveProfile(2)
        assertTrue(RepositoryManager.getRepositories().isEmpty())
        assertTrue(CloudStreamRepository.uiState.value.plugins.isEmpty())
    }
}
