package com.perol.pixez.shared.network

/**
 * 哈希工具：生成 Pixiv 请求头所需的 MD5 摘要，以及 OAuth PKCE 的 SHA256 摘要。
 */
expect fun md5(input: ByteArray): ByteArray

expect fun sha256(input: ByteArray): ByteArray
