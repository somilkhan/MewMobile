package com.nuvio.app.features.settings

/**
 * All Mew Studio category pages, in hub order. Foundation pages are listed here; surface pages come from
 * [MewStudioSurfacePages] (one line per page, added by the owning agent).
 */
internal object MewStudioCategories {
    val foundation: List<MewStudioCategoryPage> by lazy {
        listOf(
            MewStudioTypographyPage,
            MewStudioMotionPage,
            MewStudioEffectsPage,
            MewStudioComfortPage,
        )
    }

    val all: List<MewStudioCategoryPage> by lazy {
        (MewStudioSurfacePages.pages + foundation).distinctBy { it.page }
    }

    fun forPage(page: SettingsPage): MewStudioCategoryPage? = all.firstOrNull { it.page == page }

    fun allOptions(): List<Pair<MewStudioCategoryPage, MewStudioOption>> =
        all.flatMap { category -> category.options.map { category to it } }
}

internal val SettingsPage.isMewStudioPage: Boolean
    get() = MewStudioCategories.forPage(this) != null
