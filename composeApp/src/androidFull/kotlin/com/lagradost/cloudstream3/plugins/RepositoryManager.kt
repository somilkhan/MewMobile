package com.lagradost.cloudstream3.plugins

import android.content.Context
import com.lagradost.cloudstream3.CloudStreamApp
import com.lagradost.cloudstream3.CloudStreamApp.Companion.getKey
import com.lagradost.cloudstream3.CloudStreamApp.Companion.setKey
import com.lagradost.cloudstream3.app
import com.lagradost.cloudstream3.mapper
import com.lagradost.cloudstream3.ui.settings.extensions.RepositoryData
import com.lagradost.cloudstream3.utils.PREFERENCES_NAME
import com.nuvio.app.features.cloudstream.cloudStreamRepositoryKey
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Repository manifest exposed by CloudStream's repository API. */
data class Repository(
    val iconUrl: String?,
    val name: String,
    val description: String?,
    val manifestVersion: Int,
    val pluginLists: List<String>,
)

/**
 * CloudStream-compatible repository registry.
 *
 * Mew owns repository discovery/download UI, but CloudStream extensions expect the
 * native RepositoryManager ABI to exist and persist RepositoryData. This class
 * intentionally implements only that ABI; it does not maintain a second plugin
 * catalog or provider pipeline.
 *
 * Unlike upstream (one user per install), Mew has profiles with separate
 * repository/plugin sets. The registry is therefore stored per profile under
 * `mew_cloudstream_profile_<id>/REPOSITORIES_KEY`; a repository registered while
 * profile A is active is never visible to, or imported into, profile B.
 */
object RepositoryManager {
    const val REPOSITORIES_KEY = "REPOSITORIES_KEY"
    private const val PROFILE_SCOPE_PREFIX = "mew_cloudstream_profile_"

    /** Mew does not ship CloudStream prebuilt repositories. */
    val PREBUILT_REPOSITORIES: Array<RepositoryData> by lazy { emptyArray() }

    private val repoLock = Mutex()

    @Volatile
    private var activeScope: String = profileScope(1)

    internal fun profileScope(profileId: Int): String = PROFILE_SCOPE_PREFIX + profileId.coerceAtLeast(1)

    /** Called by the platform storage whenever the active Mew profile changes. */
    internal fun setActiveProfile(profileId: Int) {
        activeScope = profileScope(profileId)
    }

    fun getRepositories(): Array<RepositoryData> = repositoriesIn(activeScope)

    private fun repositoriesIn(scope: String): Array<RepositoryData> {
        removeLegacyGlobalRegistry()
        return getKey<Array<RepositoryData>>(scope, REPOSITORIES_KEY) ?: emptyArray()
    }

    /**
     * Compatibility API used by CloudStream extensions that inspect a repository before adding it.
     * Repository discovery/installation remains owned by Mew's CloudStream repository runtime.
     */
    suspend fun parseRepository(url: String): Repository? = runCatching {
        val normalizedUrl = cloudStreamRepositoryKey(url) ?: url.trim()
        require(normalizedUrl.isNotBlank()) { "Repository URL is blank" }
        mapper.readValue(app.get(normalizedUrl).text, Repository::class.java)
    }.getOrNull()

    suspend fun addRepository(repository: RepositoryData) {
        val key = cloudStreamRepositoryKey(repository.url) ?: repository.url.trim()
        if (key.isBlank()) return
        val normalized = repository.copy(url = key)
        // Capture the scope before suspending so a profile switch cannot redirect the write.
        val scope = activeScope

        repoLock.withLock {
            val current = repositoriesIn(scope)
            setKey(
                scope,
                REPOSITORIES_KEY,
                (current + normalized).distinctBy { cloudStreamRepositoryKey(it.url) ?: it.url.trim() },
            )
        }
    }

    suspend fun removeRepository(@Suppress("UNUSED_PARAMETER") context: Context, repository: RepositoryData) {
        val targetKey = cloudStreamRepositoryKey(repository.url) ?: repository.url.trim()
        if (targetKey.isBlank()) return
        val scope = activeScope

        repoLock.withLock {
            val current = repositoriesIn(scope)
            setKey(
                scope,
                REPOSITORIES_KEY,
                current.filter { (cloudStreamRepositoryKey(it.url) ?: it.url.trim()) != targetKey }.toTypedArray(),
            )
        }
    }

    /** Sign-out: drop every profile's native registry (and the legacy global one). */
    internal fun clearAllProfiles(context: Context) {
        val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
        val keys = preferences.all.keys.filter { key ->
            key == REPOSITORIES_KEY ||
                (key.startsWith(PROFILE_SCOPE_PREFIX) && key.endsWith("/$REPOSITORIES_KEY"))
        }
        if (keys.isEmpty()) return
        preferences.edit().apply { keys.forEach(::remove) }.commit()
    }

    /**
     * Before profile scoping, every profile wrote to one global REPOSITORIES_KEY, so its
     * contents cannot be attributed to a profile. Drop it instead of importing it into
     * whichever profile happens to be active; plugins re-register their repositories on
     * their next load.
     */
    private fun removeLegacyGlobalRegistry() {
        val context = CloudStreamApp.context ?: return
        val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
        // In-memory lookup; only the first call after an upgrade actually writes.
        if (preferences.contains(REPOSITORIES_KEY)) {
            preferences.edit().remove(REPOSITORIES_KEY).apply()
        }
    }
}
