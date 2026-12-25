package com.perol.pixez.shared.platform

internal actual suspend fun scanUpdateDirectory(): List<UpdateFileEntry> = scanUpdateDirectoryJvm()

internal actual suspend fun downloadUpdateFile(
    downloadUrl: String,
    fileName: String,
    onProgress: (downloaded: Long, total: Long) -> Unit,
): Result<String> = downloadUpdateFileJvm(
    downloadUrl = downloadUrl,
    fileName = fileName,
    onProgress = onProgress,
    moveAtomically = ::moveUpdateFileAtomically,
)
