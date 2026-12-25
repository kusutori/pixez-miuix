package com.perol.pixez.shared.platform

import okio.Path

internal expect fun extractUgoiraFramesPlatform(
    zipPath: Path,
    framesDir: Path,
    onEntryExtracted: ((extractedCount: Int) -> Unit)? = null,
): List<Path>

/**
 * 动图 Zip 包解压与帧提取器。
 */
class UgoiraZipExtractor {
    fun extractFrames(
        zipPath: Path,
        framesDir: Path,
        onEntryExtracted: ((extractedCount: Int) -> Unit)? = null,
    ): List<Path> =
        extractUgoiraFramesPlatform(zipPath, framesDir, onEntryExtracted)
}
