package com.nuvio.app.features.settings

import com.nuvio.app.features.profiles.ProfileRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.concurrent.atomics.AtomicReference
import kotlin.concurrent.atomics.ExperimentalAtomicApi

/**
 * Mew Studio settings (DECISIONS D1). One blob per profile under `mew_studio_payload`; writes are debounced
 * (sliders / steppers) and always land on the profile that was active when the change was made.
 *
 * The repository follows [ProfileRepository.activeProfileId]: [ensureLoaded] reloads when the active profile
 * changed, and the Studio provider calls [onProfileChanged] whenever the profile state emits.
 */
@OptIn(ExperimentalAtomicApi::class)
internal object MewStudioSettingsRepository {
    private const val WRITE_DEBOUNCE_MILLIS = 300L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _uiState = MutableStateFlow(MewStudioSettings())
    val uiState: StateFlow<MewStudioSettings> = _uiState.asStateFlow()

    private var loadedProfileId: Int? = null
    private var pendingWrite: Job? = null
    private val pendingPayload = AtomicReference<Pair<Int, String>?>(null)

    /** Test seam: replace platform storage. */
    internal var storage: MewStudioStorage = PlatformMewStudioStorage

    fun ensureLoaded() {
        val profileId = activeProfileId()
        if (loadedProfileId == profileId) return
        flush()
        loadedProfileId = profileId
        publish(MewStudioCodec.decode(storage.load(profileId)))
    }

    /** Call after the active profile changed; flushes pending writes to the old profile first. */
    fun onProfileChanged() {
        ensureLoaded()
    }

    fun update(transform: (MewStudioSettings) -> MewStudioSettings) {
        ensureLoaded()
        val current = _uiState.value
        val next = transform(current)
        if (next == current) return
        publish(next)
        schedulePersist(next)
    }

    /** Replace the whole blob (backup restore / share-code import of a full payload). */
    fun replace(settings: MewStudioSettings) = update { settings }

    fun resetLook() = update { it.withoutLook() }

    fun exportPayload(): String {
        ensureLoaded()
        return MewStudioCodec.encode(_uiState.value)
    }

    /** Lenient import; null/blank resets to defaults (old backups without Studio data). */
    fun importPayload(payload: String?) {
        ensureLoaded()
        val decoded = MewStudioCodec.decode(payload)
        publish(decoded)
        schedulePersist(decoded)
        flush()
    }

    /** Writes any pending change immediately (profile switch, export, app background). */
    fun flush() {
        val pending = pendingPayload.exchange(null) ?: return
        storage.save(pending.first, pending.second)
    }

    /** Test helper: forget the loaded profile so the next access reloads from storage. */
    internal fun resetForTests() {
        pendingWrite?.cancel()
        pendingWrite = null
        pendingPayload.store(null)
        loadedProfileId = null
        _uiState.value = MewStudioSettings()
    }

    /** Test seam / hook: called when a Mew hero style is picked or cleared (Home must (re)load hero items). */
    internal var onHeroItemsNeedChanged: () -> Unit = {
        runCatching { com.nuvio.app.features.home.HomeRepository.applyCurrentSettings() }
    }

    private fun publish(next: MewStudioSettings) {
        val before = _uiState.value.hero.style.isMewStudioStyle
        _uiState.value = next
        if (before != next.hero.style.isMewStudioStyle) onHeroItemsNeedChanged()
    }

    private fun schedulePersist(settings: MewStudioSettings) {
        val profileId = loadedProfileId ?: activeProfileId()
        pendingPayload.store(profileId to MewStudioCodec.encode(settings))
        pendingWrite?.cancel()
        pendingWrite = scope.launch {
            delay(WRITE_DEBOUNCE_MILLIS)
            flush()
        }
    }

    private fun activeProfileId(): Int = runCatching { ProfileRepository.activeProfileId }.getOrDefault(1)
}

internal interface MewStudioStorage {
    fun load(profileId: Int): String?
    fun save(profileId: Int, payload: String)
}

private object PlatformMewStudioStorage : MewStudioStorage {
    override fun load(profileId: Int): String? = NuvioEnhancedSettingsStorage.loadStudioPayload(profileId)
    override fun save(profileId: Int, payload: String) =
        NuvioEnhancedSettingsStorage.saveStudioPayload(profileId, payload)
}
