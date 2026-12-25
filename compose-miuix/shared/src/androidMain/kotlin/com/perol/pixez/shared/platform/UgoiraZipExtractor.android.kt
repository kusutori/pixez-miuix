package com.perol.pixez.shared.platform

import okio.Path

internal actual fun extractUgoiraFramesPlatform(
    zipPath: Path,
    framesDir: Path,
    onEntryExtracted: ((extractedCount: Int) -> Unit)?,
): List<Path> = extractUgoiraFramesJvm(zipPath, framesDir, onEntryExtracted)
