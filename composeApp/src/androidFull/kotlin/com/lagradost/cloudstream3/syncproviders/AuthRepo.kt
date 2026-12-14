package com.lagradost.cloudstream3.syncproviders

import com.lagradost.cloudstream3.syncproviders.AccountManager.Companion.NONE_ID

/**
 * Host shim for upstream `AuthRepo` (recloudstream @ 3496e5f). Same member surface;
 * with no hosted accounts, [authData] always returns null so every repo operation
 * fails soft exactly like upstream with no logged-in user.
 */
abstract class AuthRepo(open val api: AuthAPI) {
    val idPrefix get() = api.idPrefix
    val name get() = api.name
    val icon get() = api.icon
    val requiresLogin get() = api.requiresLogin
    val createAccountUrl get() = api.createAccountUrl
    val hasOAuth2 get() = api.hasOAuth2
    val hasPin get() = api.hasPin
    val hasInApp get() = api.hasInApp
    val inAppLoginRequirement get() = api.inAppLoginRequirement
    val isAvailable get() = !api.requiresLogin || authUser() != null

    @Throws(Exception::class)
    protected suspend fun freshAuth(): AuthData? {
        val data = authData() ?: return null
        if (data.token.isAccessTokenExpired()) {
            val newToken = api.refreshToken(data.token) ?: return null
            val newAuth = AuthData(user = data.user, token = newToken)
            refreshUser(newAuth)
            return newAuth
        }
        return data
    }

    @Throws(Exception::class)
    fun openOAuth2Page(): Boolean = false

    fun openOAuth2PageWithToast() {
        // No hosted CloudStream account UI in Mew; opening the browser is left to the extension.
        runCatching { openOAuth2Page() }
    }

    suspend fun logout(from: AuthUser) {
        val currentAccounts = AccountManager.accounts(idPrefix)
        val (newAccounts, oldAccounts) = currentAccounts.partition { it.user.id != from.id }
        if (newAccounts.size < currentAccounts.size) {
            AccountManager.updateAccounts(idPrefix, newAccounts.toTypedArray())
            AccountManager.updateAccountsId(idPrefix, 0)
        }
        for (oldAccount in oldAccounts) {
            try {
                api.invalidateToken(oldAccount.token)
            } catch (_: NotImplementedError) {
                // no-op
            } catch (_: Throwable) {
                // Mew hosts no accounts; invalidation is best-effort only.
            }
        }
    }

    fun refreshUser(newAuth: AuthData) {
        val currentAccounts = AccountManager.accounts(idPrefix)
        val newAccounts = currentAccounts.map {
            if (it.user.id == newAuth.user.id) newAuth else it
        }.toTypedArray()
        AccountManager.updateAccounts(idPrefix, newAccounts)
    }

    fun authData(): AuthData? = synchronized(AccountManager.cachedAccountIds) {
        AccountManager.cachedAccountIds[idPrefix]?.let { id ->
            AccountManager.cachedAccounts[idPrefix]?.firstOrNull { data -> data.user.id == id }
        }
    }

    fun authToken(): AuthToken? = authData()?.token

    fun authUser(): AuthUser? = authData()?.user

    val accounts
        get() = synchronized(AccountManager.cachedAccounts) {
            AccountManager.cachedAccounts[idPrefix] ?: emptyArray()
        }

    var accountId
        get() = synchronized(AccountManager.cachedAccountIds) {
            AccountManager.cachedAccountIds[idPrefix] ?: NONE_ID
        }
        set(value) {
            AccountManager.updateAccountsId(idPrefix, value)
        }

    @Throws(Exception::class)
    suspend fun pinRequest() = api.pinRequest()

    @Throws(Exception::class)
    private suspend fun setupLogin(token: AuthToken): Boolean {
        val user = api.user(token) ?: return false
        val newAccount = AuthData(token = token, user = user)
        val currentAccounts = AccountManager.accounts(idPrefix)
        if (currentAccounts.any { it.user.id == newAccount.user.id }) {
            throw IllegalStateException("Already logged into this account")
        }
        AccountManager.updateAccounts(idPrefix, currentAccounts + newAccount)
        AccountManager.updateAccountsId(idPrefix, user.id)
        if (this is SyncRepo) {
            requireLibraryRefresh = true
        }
        return true
    }

    @Throws(Exception::class)
    suspend fun login(form: AuthLoginResponse): Boolean =
        setupLogin(api.login(form) ?: return false)

    @Throws(Exception::class)
    suspend fun login(payload: AuthPinData): Boolean =
        setupLogin(api.login(payload) ?: return false)

    @Throws(Exception::class)
    suspend fun login(redirectUrl: String): Boolean =
        setupLogin(api.login(redirectUrl, null) ?: return false)
}

/** General-purpose repo (upstream shape). */
class PlainAuthRepo(api: AuthAPI) : AuthRepo(api)
