package com.perol.pixez.shared.ui.screens

import com.perol.pixez.shared.platform.iosDocumentsDirectory
import com.perol.pixez.shared.utils.runCatchingNonCancel
import okio.FileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath
import okio.SYSTEM

internal actual fun writeExportFile(path: String, content: String): Result<Unit> =
    runCatchingNonCancel {
        val target = validateIosExportPath(path)
        try {
            target.parent?.let { FileSystem.SYSTEM.createDirectories(it, mustCreate = false) }
            FileSystem.SYSTEM.write(target) { writeUtf8(content) }
        } catch (e: IOException) {
            throw DataExportException(DataExportErrorCode.IoFailure, "path=$target", e)
        }
    }

internal actual fun readExportFile(path: String): Result<String> = runCatchingNonCancel {
    val target = validateIosExportPath(path)
    val size = FileSystem.SYSTEM.metadataOrNull(target)?.size ?: 0L
    if (size > MAX_IMPORT_FILE_BYTES) {
        throw DataExportException(
            DataExportErrorCode.ImportFileTooLarge,
            "size=$size limit=$MAX_IMPORT_FILE_BYTES",
        )
    }
    try {
        FileSystem.SYSTEM.read(target) { readUtf8() }
    } catch (e: IOException) {
        throw DataExportException(DataExportErrorCode.IoFailure, "path=$target", e)
    }
}

internal actual fun getExportBaseDirectory(): String = (iosDocumentsDirectory() / "export").toString()

private fun validateIosExportPath(path: String): Path {
    if (path.isBlank()) throw DataExportException(DataExportErrorCode.PathBlank)
    if (!path.endsWith(".json", ignoreCase = true)) {
        throw DataExportException(DataExportErrorCode.PathUnsupportedExtension, path)
    }
    val base = getExportBaseDirectory().toPath().normalized()
    val raw = path.trim()
    val target = if (raw.startsWith("/")) raw.toPath().normalized() else (base / raw).normalized()
    val baseStr = base.toString()
    val targetStr = target.toString()
    if (!(targetStr == baseStr || targetStr.startsWith("$baseStr/"))) {
        throw DataExportException(DataExportErrorCode.PathOutsideExportDir, path)
    }
    return target
}
