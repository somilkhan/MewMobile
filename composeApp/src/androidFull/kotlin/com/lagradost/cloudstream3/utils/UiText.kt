package com.lagradost.cloudstream3.utils

/**
 * Minimal host shim for upstream `UiText` (recloudstream @ 3496e5f, `utils/TextUtil.kt`).
 * Only the variants extensions construct when building sync library metadata.
 */
sealed class UiText {
    companion object {
        const val TAG = "UiText"
    }

    data class DynamicString(val value: String) : UiText() {
        override fun toString(): String = value
    }

    class StringResource(
        val resId: Int,
        val args: List<Any> = emptyList(),
    ) : UiText() {
        override fun toString(): String = "resId = $resId"
        override fun equals(other: Any?): Boolean =
            other is StringResource && resId == other.resId && args == other.args
        override fun hashCode(): Int = 31 * resId + args.hashCode()
    }
}
