package com.nuvio.app.features.settings

/**
 * Category pages implemented by the surface agents (DECISIONS D7). Each owner appends exactly one line for
 * each page object it ships, e.g. `MewHomeHeroStudioPage,` (home) or `MewDetailsStudioPage,` (details).
 * Order here = hub order inside the "Studio" group, ahead of the foundation pages.
 */
internal object MewStudioSurfacePages {
    val pages: List<MewStudioCategoryPage> by lazy {
        listOf<MewStudioCategoryPage>(
            // home: Home hero, Rows & cards, Navigation
            // details: Details, Sheets & menus, Player look, Search
        )
    }
}
