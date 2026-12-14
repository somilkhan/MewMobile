package com.lagradost.cloudstream3.utils

/**
 * Host shim for upstream app-module `DataStoreHelper` (recloudstream @ 3496e5f).
 * Mew hosts a single CloudStream account slot, so the current account is always "0";
 * extensions key their DataStore folders by this value exactly as upstream.
 */
object DataStoreHelper {
    var currentAccount: String
        get() = "0"
        set(value) {
            // Single-account host: folder keys stay stable regardless of upstream account index.
            ignoredAccount = value
        }

    @Volatile
    private var ignoredAccount: String = "0"
}
