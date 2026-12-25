package com.perol.pixez.shared.platform

expect class FileLocator() {
    fun showInFileManager(filePath: String): Boolean
}
