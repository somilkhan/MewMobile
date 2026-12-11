package com.lagradost.cloudstream3.ui.library

/** Host shim matching upstream `ListSorting` entry order (recloudstream @ 3496e5f). */
enum class ListSorting(val stringRes: Int = 0) {
    Query,
    RatingHigh,
    RatingLow,
    AlphabeticalA,
    AlphabeticalZ,
    UpdatedNew,
    UpdatedOld,
    ReleaseDateNew,
    ReleaseDateOld,
}
