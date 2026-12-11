package com.lagradost.cloudstream3.syncproviders

import com.lagradost.cloudstream3.APIHolder
import java.security.SecureRandom
import java.util.Base64

/**
 * Host shim for upstream app-module auth types (recloudstream @ 3496e5f,
 * `syncproviders/AuthAPI.kt`). Member names/types match upstream so extension
 * bytecode compiled against the merged CloudStream jar links unchanged.
 * Mew hosts no CloudStream accounts: every login/user call fails soft
 * (null / NotImplementedError, exactly like an unconfigured upstream service).
 */

data class AuthLoginPage(
    val url: String,
    val payload: String? = null,
)

data class AuthToken(
    val accessToken: String? = null,
    val refreshToken: String? = null,
    val accessTokenLifetime: Long? = null,
    val refreshTokenLifetime: Long? = null,
    val payload: String? = null,
) {
    fun isAccessTokenExpired(marginSec: Long = 10L) =
        accessTokenLifetime != null && APIHolder.unixTime + marginSec >= accessTokenLifetime

    fun isRefreshTokenExpired(marginSec: Long = 10L) =
        refreshTokenLifetime != null && APIHolder.unixTime + marginSec >= refreshTokenLifetime
}

data class AuthUser(
    val name: String?,
    val id: Int,
    val profilePicture: String? = null,
    val profilePictureHeaders: Map<String, String>? = null,
)

data class AuthData(
    val user: AuthUser,
    val token: AuthToken,
)

data class AuthPinData(
    val deviceCode: String,
    val userCode: String,
    val verificationUrl: String,
    val expiresIn: Int,
    val interval: Int,
)

data class AuthLoginRequirement(
    val password: Boolean = false,
    val username: Boolean = false,
    val email: Boolean = false,
    val server: Boolean = false,
)

data class AuthLoginResponse(
    val password: String?,
    val username: String?,
    val email: String?,
    val server: String?,
)

/** Stateless Authentication class used for all personalized content (upstream shape). */
abstract class AuthAPI {
    open val name: String = "NONE"
    open val idPrefix: String = "NONE"
    open val icon: Int? = null
    open val requiresLogin: Boolean = true
    open val createAccountUrl: String? = null
    open val redirectUrlIdentifier: String? = null
    open val hasOAuth2: Boolean = false
    open val hasPin: Boolean = false
    open val hasInApp: Boolean = false
    open val inAppLoginRequirement: AuthLoginRequirement? = null

    companion object {
        @Deprecated(
            message = "Use APIHolder.unixTime instead",
            level = DeprecationLevel.WARNING,
        )
        val unixTime: Long
            get() = APIHolder.unixTime

        @Deprecated(
            message = "Use APIHolder.unixTimeMS instead",
            level = DeprecationLevel.WARNING,
        )
        val unixTimeMs: Long
            get() = APIHolder.unixTimeMS

        fun generateCodeVerifier(): String {
            val secureRandom = SecureRandom()
            val codeVerifierBytes = ByteArray(96)
            secureRandom.nextBytes(codeVerifierBytes)
            return Base64.getUrlEncoder().withoutPadding().encodeToString(codeVerifierBytes)
                .replace("+", "-").replace("/", "_").replace("\n", "")
        }
    }

    @Throws(Exception::class)
    open fun isValidRedirectUrl(url: String): Boolean =
        redirectUrlIdentifier != null && url.contains("/$redirectUrlIdentifier")

    @Throws(Exception::class)
    open suspend fun login(redirectUrl: String, payload: String?): AuthToken? =
        throw NotImplementedError()

    @Throws(Exception::class)
    open fun loginRequest(): AuthLoginPage? = throw NotImplementedError()

    @Throws(Exception::class)
    open suspend fun pinRequest(): AuthPinData? = throw NotImplementedError()

    @Throws(Exception::class)
    open suspend fun refreshToken(token: AuthToken): AuthToken? = throw NotImplementedError()

    @Throws(Exception::class)
    open suspend fun login(payload: AuthPinData): AuthToken? = throw NotImplementedError()

    @Throws(Exception::class)
    open suspend fun login(form: AuthLoginResponse): AuthToken? = throw NotImplementedError()

    @Throws(Exception::class)
    open suspend fun user(token: AuthToken?): AuthUser? = throw NotImplementedError()

    @Throws(Exception::class)
    open suspend fun invalidateToken(token: AuthToken): Nothing = throw NotImplementedError()

    @Deprecated("Please use the new API for AuthAPI", level = DeprecationLevel.ERROR)
    fun toRepo(): AuthRepo = when (this) {
        is SubtitleAPI -> SubtitleRepo(this)
        is SyncAPI -> SyncRepo(this)
        else -> throw NotImplementedError("Unknown inheritance from AuthAPI")
    }

    @Suppress("DEPRECATION_ERROR")
    @Deprecated("Please use the new API for AuthAPI", level = DeprecationLevel.ERROR)
    fun loginInfo(): LoginInfo? {
        return toRepo().authUser()?.let { user ->
            LoginInfo(
                profilePicture = user.profilePicture,
                name = user.name,
                accountIndex = -1,
            )
        }
    }

    @Suppress("DEPRECATION_ERROR")
    @Deprecated("Please use the new API for AuthAPI", level = DeprecationLevel.ERROR)
    suspend fun getPersonalLibrary(): SyncAPI.LibraryMetadata? {
        return (toRepo() as? SyncRepo)?.library()?.getOrThrow()
    }

    @Deprecated("Please use the new API for AuthAPI", level = DeprecationLevel.ERROR)
    class LoginInfo(
        val profilePicture: String? = null,
        val name: String?,
        val accountIndex: Int,
    )
}
