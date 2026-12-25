package com.perol.pixez.shared.ui.screens

import com.perol.pixez.shared.platform.BrowserLauncherContext
import com.perol.pixez.shared.utils.runCatchingNonCancel
import java.io.File
import java.io.IOException

internal actual fun writeExportFile(path: String, content: String): Result<Unit> =
    runCatchingNonCancel {
        val safePath = validateExportPath(path)
        try {
            File(safePath).apply { parentFile?.mkdirs() }.writeText(content, Charsets.UTF_8)
        } catch (e: IOException) {
            throw DataExportException(DataExportErrorCode.IoFailure, "path=$safePath", e)
        }
    }

internal actual fun readExportFile(path: String): Result<String> = runCatchingNonCancel {
    val safePath = validateExportPath(path)
    val file = File(safePath)
    val size = file.length()
    if (size > MAX_IMPORT_FILE_BYTES) {
        throw DataExportException(
            DataExportErrorCode.ImportFileTooLarge,
            "size=$size limit=$MAX_IMPORT_FILE_BYTES",
        )
    }
    try {
        file.readText(Charsets.UTF_8)
    } catch (e: IOException) {
        throw DataExportException(DataExportErrorCode.IoFailure, "path=$safePath", e)
    }
}

internal actual fun getExportBaseDirectory(): String {
    val context = BrowserLauncherContext.applicationContext
        ?: throw DataExportException(DataExportErrorCode.BaseDirUnavailable, "BrowserLauncherContext")
    return context.getExternalFilesDir("export")?.absolutePath
        ?: File(context.filesDir, "export").absolutePath
}

private fun validateExportPath(path: String): String {
    if (path.isBlank()) throw DataExportException(DataExportErrorCode.PathBlank)
    if (!path.endsWith(".json", ignoreCase = true)) {
        throw DataExportException(DataExportErrorCode.PathUnsupportedExtension, path)
    }
    val baseDir = File(getExportBaseDirectory()).canonicalPath
    val targetFile = File(baseDir, path).canonicalFile
    val targetPath = targetFile.canonicalPath
    if (!(targetPath.startsWith(baseDir + File.separator) || targetPath == baseDir)) {
        throw DataExportException(DataExportErrorCode.PathOutsideExportDir, path)
    }
    return targetPath
}
