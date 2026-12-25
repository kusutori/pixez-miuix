package com.perol.pixez.shared.platform

expect class AppInstaller() {
    fun install(filePath: String): Boolean
    fun getUpdateSaveDir(): String
}
