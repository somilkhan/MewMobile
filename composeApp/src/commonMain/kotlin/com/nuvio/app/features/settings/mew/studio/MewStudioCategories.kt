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
            MewStudioPresetsPage,
        )
    }

    val all: List<MewStudioCategoryPage> by lazy {
        (MewStudioSurfacePages.pages + foundation).distinctBy { it.page }
    }

    fun forPage(page: SettingsPage): MewStudioCategoryPage? = all.firstOrNull { it.page == page }

    fun allOptions(): List<Pair<MewStudioCategoryPage, MewStudioOption>> =
        all.flatMap { category -> category.options.map { category to it } }

    /** Options with a wired consumer (search, hub counts). */
    fun availableOptions(): List<Pair<MewStudioCategoryPage, MewStudioOption>> =
        allOptions().filter { MewStudioAvailability.isAvailable(it.second.id) }
}

internal val SettingsPage.isMewStudioPage: Boolean
    get() = MewStudioCategories.forPage(this) != null
