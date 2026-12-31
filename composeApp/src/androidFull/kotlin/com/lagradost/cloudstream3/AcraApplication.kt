package com.lagradost.cloudstream3

/**
 * UPSTREAM: deprecated alias for [CloudStreamApp] kept by CloudStream for older plugins
 * (app/src/main/java/com/lagradost/cloudstream3/AcraApplication.kt). Extensions compiled
 * before the rename still reference these members; without the class they fail with
 * NoClassDefFoundError at load or first use.
 */
@Deprecated("AcraApplication is deprecated, use CloudStreamApp instead")
class AcraApplication {
    companion object {
        val context get() = CloudStreamApp.context

        fun removeKeys(folder: String): Int? = CloudStreamApp.removeKeys(folder)

        fun <T> setKey(path: String, value: T) = CloudStreamApp.setKey(path, value)

        fun <T> setKey(folder: String, path: String, value: T) = CloudStreamApp.setKey(folder, path, value)

        inline fun <reified T : Any> getKey(path: String, defVal: T?): T? =
            CloudStreamApp.getKey(path) ?: defVal

        inline fun <reified T : Any> getKey(path: String): T? = CloudStreamApp.getKey(path)

        inline fun <reified T : Any> getKey(folder: String, path: String): T? =
            CloudStreamApp.getKey(folder, path)

        inline fun <reified T : Any> getKey(folder: String, path: String, defVal: T?): T? =
            CloudStreamApp.getKey(folder, path) ?: defVal
    }
}
