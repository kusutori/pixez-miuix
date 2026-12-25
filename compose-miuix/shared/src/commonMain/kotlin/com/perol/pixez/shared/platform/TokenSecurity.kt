package com.perol.pixez.shared.platform

expect object PlatformTokenCipher {
    fun encrypt(plainText: String): String
    fun decrypt(cipherText: String): String
}
