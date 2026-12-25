package com.perol.pixez.shared.network

/**
 * 密码学安全随机字节生成。
 */
expect fun secureRandomBytes(count: Int): ByteArray
