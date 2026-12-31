package com.nuvio.app.features.cloudstream

internal interface CloudStreamProvider {
    val id: String
    suspend fun getMainPage(page: Int): List<Pair<String, List<CloudStreamSearchItem>>>
    suspend fun search(query: String): List<CloudStreamSearchItem>
    suspend fun loadByExternalId(externalId: String): CloudStreamLoadItem? = null
    suspend fun load(data: String): CloudStreamLoadItem
    suspend fun loadLinks(data: String): List<CloudStreamPlaybackSource>

    /**
     * UPSTREAM: CloudStream's loadLinks delivers ExtractorLinks through a callback as
     * extractors finish. [onProgress] receives the playable sources collected so far
     * (a growing snapshot) while the call is still running; the return value stays the
     * complete result. Providers that cannot stream report only the final list.
     */
    suspend fun loadLinks(
        data: String,
        onProgress: ((List<CloudStreamPlaybackSource>) -> Unit)?,
    ): List<CloudStreamPlaybackSource> = loadLinks(data)
}

internal expect object CloudStreamPlatformRuntime {
    val supportsAndroidDex: Boolean

    fun initialize(context: Any?)
    fun validatePackage(bytes: ByteArray, inspection: CloudStreamPackageInspection)
    suspend fun provider(plugin: CloudStreamPluginItem): CloudStreamProvider?
    fun pluginLoadError(pluginId: String): String?
    fun clearPluginLoadFailure(pluginId: String)
    fun unload(pluginId: String)
    suspend fun registerNativeRepository(url: String, name: String, iconUrl: String?)
    suspend fun removeNativeRepository(url: String)
    fun clear()
}
