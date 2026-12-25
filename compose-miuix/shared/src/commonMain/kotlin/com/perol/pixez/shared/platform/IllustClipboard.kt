package com.perol.pixez.shared.platform

expect class IllustClipboard() {
    fun copy(text: String)
    fun copyImage(imageBytes: ByteArray)
    fun getText(): String?
}
