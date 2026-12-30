package com.nuvio.app.features.settings

import com.nuvio.app.features.details.MewDetailsStudioRegistry
import com.nuvio.app.features.home.MewHomeStudioRegistry

/**
 * Category pages implemented by the surface agents (DECISIONS D7). Owners register pages in their own
 * registry (`features/home/mew/studio/MewHomeStudioRegistry.kt`, `features/details/mew/studio/MewDetailsStudioRegistry.kt`).
 * Order here = hub order inside the "Studio" group, ahead of the foundation pages.
 */
internal object MewStudioSurfacePages {
    val pages: List<MewStudioCategoryPage> get() = MewHomeStudioRegistry.pages + MewDetailsStudioRegistry.pages
}
