package com.nuvio.app.core.security

import com.russhwolf.settings.NSUserDefaultsSettings
import com.russhwolf.settings.Settings
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.value
import platform.CoreFoundation.CFDataRefVar
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFDictionarySetValue
import platform.CoreFoundation.CFMutableDictionaryRef
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFStringRef
import platform.CoreFoundation.kCFAllocatorDefault
import platform.CoreFoundation.kCFBooleanTrue
import platform.CoreFoundation.kCFTypeDictionaryKeyCallBacks
import platform.CoreFoundation.kCFTypeDictionaryValueCallBacks
import platform.Foundation.CFBridgingRelease
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSData
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.NSUserDefaults
import platform.Foundation.create
import platform.Foundation.dataUsingEncoding
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemDelete
import platform.Security.errSecSuccess
import platform.Security.kSecAttrAccessible
import platform.Security.kSecAttrAccessibleWhenUnlockedThisDeviceOnly
import platform.Security.kSecAttrAccount
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecReturnData
import platform.Security.kSecValueData

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
actual object PlatformSessionSettings {
    actual fun settings(): Settings {
        val defaults = NSUserDefaultsSettings(NSUserDefaults.standardUserDefaults)
        // The SDK's plaintext store is NSUserDefaults; values move to the Keychain.
        return MigratingSettings(
            secure = KeychainStringSettings(defaults),
            legacy = defaults,
        )
    }
}

/**
 * Keeps string values (the auth session) in the Keychain and delegates any
 * other type to the given settings store.
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal class KeychainStringSettings(
    private val defaults: Settings,
) : Settings by defaults {
    override fun putString(key: String, value: String) {
        val query = baseQuery(key)
        try {
            CFDictionarySetValue(query, kSecAttrAccessible, kSecAttrAccessibleWhenUnlockedThisDeviceOnly)
            val data = value.toNSData()
            val bridgedData = CFBridgingRetain(data)
            try {
                CFDictionarySetValue(query, kSecValueData, bridgedData)
                deleteItem(key)
                SecItemAdd(query, null)
            } finally {
                bridgedData?.let { CFRelease(it) }
            }
        } finally {
            CFRelease(query)
        }
    }

    override fun getString(key: String, defaultValue: String): String =
        getStringOrNull(key) ?: defaultValue

    override fun getStringOrNull(key: String): String? {
        val query = baseQuery(key)
        return memScoped {
            try {
                CFDictionarySetValue(query, kSecReturnData, kCFBooleanTrue)
                val result = alloc<CFDataRefVar>()
                result.value = null
                val status = SecItemCopyMatching(query, result.ptr.reinterpret())
                val data = if (status == errSecSuccess) {
                    CFBridgingRelease(result.value) as? NSData
                } else {
                    result.value?.let { CFRelease(it) }
                    null
                }
                data?.let { NSString.create(data = it, encoding = NSUTF8StringEncoding)?.toString() }
            } finally {
                CFRelease(query)
            }
        }
    }

    override fun remove(key: String) {
        deleteItem(key)
        defaults.remove(key)
    }

    override fun hasKey(key: String): Boolean = getStringOrNull(key) != null

    private fun deleteItem(key: String): Int {
        val query = baseQuery(key)
        return try {
            SecItemDelete(query)
        } finally {
            CFRelease(query)
        }
    }

    private fun baseQuery(key: String): CFMutableDictionaryRef =
        CFDictionaryCreateMutable(
            kCFAllocatorDefault,
            5,
            kCFTypeDictionaryKeyCallBacks.ptr,
            kCFTypeDictionaryValueCallBacks.ptr,
        )!!.also {
            CFDictionarySetValue(it, kSecClass, kSecClassGenericPassword)
            addString(it, kSecAttrService, SERVICE)
            addString(it, kSecAttrAccount, key)
        }

    private fun addString(
        query: CFMutableDictionaryRef,
        key: CFStringRef?,
        value: String,
    ) {
        val retained = CFBridgingRetain(value) ?: return
        try {
            CFDictionarySetValue(query, key, retained)
        } finally {
            CFRelease(retained)
        }
    }

    private fun String.toNSData(): NSData =
        NSString.create(string = this).dataUsingEncoding(NSUTF8StringEncoding) ?: NSData()

    private companion object {
        const val SERVICE = "com.mew.mobile.supabase-session"
    }
}
