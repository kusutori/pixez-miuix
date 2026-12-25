package com.perol.pixez.shared.platform

expect class IllustShare() {
    fun share(text: String, subject: String? = null)
}
