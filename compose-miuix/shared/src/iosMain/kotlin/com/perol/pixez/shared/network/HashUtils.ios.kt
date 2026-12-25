package com.perol.pixez.shared.network

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.usePinned
import platform.CoreCrypto.CC_MD5
import platform.CoreCrypto.CC_MD5_DIGEST_LENGTH
import platform.CoreCrypto.CC_SHA256
import platform.CoreCrypto.CC_SHA256_DIGEST_LENGTH

@OptIn(ExperimentalForeignApi::class, ExperimentalUnsignedTypes::class)
actual fun md5(input: ByteArray): ByteArray {
    val digest = UByteArray(CC_MD5_DIGEST_LENGTH)
    digest.usePinned { digestPinned ->
        if (input.isEmpty()) {
            CC_MD5(null, 0u, digestPinned.addressOf(0))
        } else {
            input.usePinned { inputPinned ->
                CC_MD5(inputPinned.addressOf(0), input.size.convert(), digestPinned.addressOf(0))
            }
        }
    }
    return digest.asByteArray()
}

@OptIn(ExperimentalForeignApi::class, ExperimentalUnsignedTypes::class)
actual fun sha256(input: ByteArray): ByteArray {
    val digest = UByteArray(CC_SHA256_DIGEST_LENGTH)
    digest.usePinned { digestPinned ->
        if (input.isEmpty()) {
            CC_SHA256(null, 0u, digestPinned.addressOf(0))
        } else {
            input.usePinned { inputPinned ->
                CC_SHA256(inputPinned.addressOf(0), input.size.convert(), digestPinned.addressOf(0))
            }
        }
    }
    return digest.asByteArray()
}
