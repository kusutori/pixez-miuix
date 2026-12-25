package com.perol.pixez.shared.platform

import com.perol.pixez.shared.network.secureRandomBytes
import io.github.aakira.napier.Napier
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import platform.CoreCrypto.CCCrypt
import platform.CoreCrypto.CCHmac
import platform.CoreCrypto.CC_SHA256_DIGEST_LENGTH
import platform.CoreCrypto.kCCAlgorithmAES
import platform.CoreCrypto.kCCBlockSizeAES128
import platform.CoreCrypto.kCCDecrypt
import platform.CoreCrypto.kCCEncrypt
import platform.CoreCrypto.kCCKeySizeAES256
import platform.CoreCrypto.kCCOptionPKCS7Padding
import platform.CoreCrypto.kCCSuccess
import platform.CoreCrypto.kCCHmacAlgSHA256
import platform.CoreFoundation.CFDictionaryAddValue
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFTypeRefVar
import platform.CoreFoundation.kCFBooleanTrue
import platform.Foundation.CFBridgingRelease
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSData
import platform.Foundation.create
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.errSecDuplicateItem
import platform.Security.errSecItemNotFound
import platform.Security.errSecSuccess
import platform.Security.kSecAttrAccessible
import platform.Security.kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
import platform.Security.kSecAttrAccount
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecMatchLimit
import platform.Security.kSecMatchLimitOne
import platform.Security.kSecReturnData
import platform.Security.kSecValueData
import platform.posix.memcpy
import platform.posix.size_tVar
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/**
 * iOS 平台敏感凭据加密实现：
 * - 64 字节主密钥（32 字节 AES-256 加密密钥 + 32 字节 HMAC-SHA256 认证密钥）托管在 iOS Keychain；
 * - 使用 AES-256-CBC + Encrypt-then-MAC (HMAC-SHA256) 保证机密性与完整性；
 * - 保持与 Android 相同的版本前缀与 fail-fast [TokenCipherException] 契约。
 */
@OptIn(ExperimentalForeignApi::class, ExperimentalEncodingApi::class)
actual object PlatformTokenCipher {
    private const val PREFIX = TokenCipherDefaults.TOKEN_ENCRYPTION_PREFIX
    private const val KEYCHAIN_SERVICE = "com.perol.pixez.miuix.token"
    private const val KEYCHAIN_ACCOUNT = TokenCipherDefaults.KEYSTORE_ALIAS
    private const val ENC_KEY_SIZE = 32
    private const val MAC_KEY_SIZE = 32
    private const val MASTER_KEY_SIZE = ENC_KEY_SIZE + MAC_KEY_SIZE
    private const val IV_SIZE = 16
    private const val MAC_SIZE = 32

    private val keyLock = PlatformLock()
    private var cachedMasterKey: ByteArray? = null

    actual fun encrypt(plainText: String): String {
        if (plainText.isBlank() || plainText.startsWith(PREFIX)) return plainText
        return try {
            val masterKey = getOrCreateMasterKey()
            val encKey = masterKey.copyOfRange(0, ENC_KEY_SIZE)
            val macKey = masterKey.copyOfRange(ENC_KEY_SIZE, MASTER_KEY_SIZE)
            val iv = secureRandomBytes(IV_SIZE)
            val plainBytes = plainText.encodeToByteArray()
            val cipherBytes = aesCbcCrypt(
                operation = kCCEncrypt,
                key = encKey,
                iv = iv,
                input = plainBytes,
            )
            val ivAndCipher = ByteArray(iv.size + cipherBytes.size)
            iv.copyInto(ivAndCipher, 0)
            cipherBytes.copyInto(ivAndCipher, iv.size)
            val mac = hmacSha256(macKey, ivAndCipher)
            val combined = ByteArray(ivAndCipher.size + mac.size)
            ivAndCipher.copyInto(combined, 0)
            mac.copyInto(combined, ivAndCipher.size)
            PREFIX + Base64.encode(combined)
        } catch (e: TokenCipherException) {
            throw e
        } catch (e: Throwable) {
            Napier.e("iOS Keychain 凭证加密失败（fail-fast）", e)
            throw TokenCipherException(TokenCipherException.STAGE_ENCRYPT, "iOS Keychain 凭证加密失败", e)
        }
    }

    actual fun decrypt(cipherText: String): String {
        if (!cipherText.startsWith(PREFIX)) return cipherText
        return try {
            val combined = Base64.decode(cipherText.removePrefix(PREFIX))
            if (combined.size <= IV_SIZE + MAC_SIZE) {
                throw TokenCipherException(
                    TokenCipherException.STAGE_DECRYPT,
                    "密文长度不足（${combined.size}），密文已损坏",
                )
            }
            val masterKey = getOrCreateMasterKey()
            val encKey = masterKey.copyOfRange(0, ENC_KEY_SIZE)
            val macKey = masterKey.copyOfRange(ENC_KEY_SIZE, MASTER_KEY_SIZE)

            val macOffset = combined.size - MAC_SIZE
            val ivAndCipher = combined.copyOfRange(0, macOffset)
            val storedMac = combined.copyOfRange(macOffset, combined.size)
            val expectedMac = hmacSha256(macKey, ivAndCipher)
            if (!constantTimeEquals(storedMac, expectedMac)) {
                throw TokenCipherException(TokenCipherException.STAGE_DECRYPT, "密文 MAC 校验失败")
            }

            val iv = ivAndCipher.copyOfRange(0, IV_SIZE)
            val cipherBytes = ivAndCipher.copyOfRange(IV_SIZE, ivAndCipher.size)
            val plainBytes = aesCbcCrypt(
                operation = kCCDecrypt,
                key = encKey,
                iv = iv,
                input = cipherBytes,
            )
            plainBytes.decodeToString()
        } catch (e: TokenCipherException) {
            throw e
        } catch (e: Throwable) {
            Napier.e("iOS Keychain 凭证解密失败（fail-fast）", e)
            throw TokenCipherException(TokenCipherException.STAGE_DECRYPT, "iOS Keychain 凭证解密失败", e)
        }
    }

    private fun getOrCreateMasterKey(): ByteArray {
        cachedMasterKey?.let { return it }
        return withPlatformLock(keyLock) {
            cachedMasterKey?.let { return@withPlatformLock it }
            val loaded = readKeyFromKeychain()
            if (loaded != null && loaded.size == MASTER_KEY_SIZE) {
                cachedMasterKey = loaded
                return@withPlatformLock loaded
            }
            val generated = secureRandomBytes(MASTER_KEY_SIZE)
            saveKeyToKeychain(generated)
            cachedMasterKey = generated
            generated
        }
    }

    private fun readKeyFromKeychain(): ByteArray? = memScoped {
        val query = CFDictionaryCreateMutable(null, 5, null, null)
            ?: throw IllegalStateException("CFDictionaryCreateMutable failed")
        val serviceRef = CFBridgingRetain(KEYCHAIN_SERVICE)
        val accountRef = CFBridgingRetain(KEYCHAIN_ACCOUNT)
        try {
            CFDictionaryAddValue(query, kSecClass, kSecClassGenericPassword)
            CFDictionaryAddValue(query, kSecAttrService, serviceRef)
            CFDictionaryAddValue(query, kSecAttrAccount, accountRef)
            CFDictionaryAddValue(query, kSecReturnData, kCFBooleanTrue)
            CFDictionaryAddValue(query, kSecMatchLimit, kSecMatchLimitOne)

            val resultPtr = alloc<CFTypeRefVar>()
            val status = SecItemCopyMatching(query, resultPtr.ptr)
            when (status) {
                errSecItemNotFound -> null
                errSecSuccess -> {
                    val data = CFBridgingRelease(resultPtr.value) as? NSData ?: return null
                    data.toByteArray()
                }
                else -> throw IllegalStateException("SecItemCopyMatching failed: status=$status")
            }
        } finally {
            if (serviceRef != null) CFRelease(serviceRef)
            if (accountRef != null) CFRelease(accountRef)
            CFRelease(query)
        }
    }

    private fun saveKeyToKeychain(key: ByteArray) {
        val query = CFDictionaryCreateMutable(null, 5, null, null)
            ?: throw IllegalStateException("CFDictionaryCreateMutable failed")
        val serviceRef = CFBridgingRetain(KEYCHAIN_SERVICE)
        val accountRef = CFBridgingRetain(KEYCHAIN_ACCOUNT)
        val dataRef = CFBridgingRetain(key.toNSData())
        try {
            CFDictionaryAddValue(query, kSecClass, kSecClassGenericPassword)
            CFDictionaryAddValue(query, kSecAttrService, serviceRef)
            CFDictionaryAddValue(query, kSecAttrAccount, accountRef)
            CFDictionaryAddValue(query, kSecAttrAccessible, kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly)
            CFDictionaryAddValue(query, kSecValueData, dataRef)

            val status = SecItemAdd(query, null)
            if (status != errSecSuccess && status != errSecDuplicateItem) {
                throw IllegalStateException("SecItemAdd failed: status=$status")
            }
        } finally {
            if (serviceRef != null) CFRelease(serviceRef)
            if (accountRef != null) CFRelease(accountRef)
            if (dataRef != null) CFRelease(dataRef)
            CFRelease(query)
        }
    }

    private fun NSData.toByteArray(): ByteArray {
        val len = length.toInt()
        if (len <= 0) return ByteArray(0)
        val out = ByteArray(len)
        out.usePinned { pinned ->
            memcpy(pinned.addressOf(0), bytes, length)
        }
        return out
    }

    private fun aesCbcCrypt(
        operation: UInt,
        key: ByteArray,
        iv: ByteArray,
        input: ByteArray,
    ): ByteArray = memScoped {
        val outCapacity = input.size + kCCBlockSizeAES128.toInt()
        val outBuffer = ByteArray(outCapacity)
        val outMoved = alloc<size_tVar>()
        val status = key.usePinned { keyPinned ->
            iv.usePinned { ivPinned ->
                outBuffer.usePinned { outPinned ->
                    if (input.isEmpty()) {
                        CCCrypt(
                            op = operation,
                            alg = kCCAlgorithmAES,
                            options = kCCOptionPKCS7Padding,
                            key = keyPinned.addressOf(0),
                            keyLength = kCCKeySizeAES256.convert(),
                            iv = ivPinned.addressOf(0),
                            dataIn = null,
                            dataInLength = 0u,
                            dataOut = outPinned.addressOf(0),
                            dataOutAvailable = outCapacity.convert(),
                            dataOutMoved = outMoved.ptr,
                        )
                    } else {
                        input.usePinned { inPinned ->
                            CCCrypt(
                                op = operation,
                                alg = kCCAlgorithmAES,
                                options = kCCOptionPKCS7Padding,
                                key = keyPinned.addressOf(0),
                                keyLength = kCCKeySizeAES256.convert(),
                                iv = ivPinned.addressOf(0),
                                dataIn = inPinned.addressOf(0),
                                dataInLength = input.size.convert(),
                                dataOut = outPinned.addressOf(0),
                                dataOutAvailable = outCapacity.convert(),
                                dataOutMoved = outMoved.ptr,
                            )
                        }
                    }
                }
            }
        }
        if (status != kCCSuccess) {
            throw IllegalStateException("CCCrypt failed: status=$status")
        }
        outBuffer.copyOf(outMoved.value.toInt())
    }

    private fun hmacSha256(key: ByteArray, data: ByteArray): ByteArray {
        val mac = ByteArray(MAC_SIZE)
        key.usePinned { keyPinned ->
            mac.usePinned { macPinned ->
                if (data.isEmpty()) {
                    CCHmac(
                        algorithm = kCCHmacAlgSHA256,
                        key = keyPinned.addressOf(0),
                        keyLength = key.size.convert(),
                        data = null,
                        dataLength = 0u,
                        macOut = macPinned.addressOf(0),
                    )
                } else {
                    data.usePinned { dataPinned ->
                        CCHmac(
                            algorithm = kCCHmacAlgSHA256,
                            key = keyPinned.addressOf(0),
                            keyLength = key.size.convert(),
                            data = dataPinned.addressOf(0),
                            dataLength = data.size.convert(),
                            macOut = macPinned.addressOf(0),
                        )
                    }
                }
            }
        }
        return mac
    }

    private fun constantTimeEquals(a: ByteArray, b: ByteArray): Boolean {
        if (a.size != b.size) return false
        var diff = 0
        for (i in a.indices) {
            diff = diff or (a[i].toInt() xor b[i].toInt())
        }
        return diff == 0
    }
}
