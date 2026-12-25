package com.perol.pixez.shared.platform

import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath
import okio.SYSTEM
import okio.openZip
import okio.use

internal actual fun extractUgoiraFramesPlatform(
    zipPath: Path,
    framesDir: Path,
    onEntryExtracted: ((extractedCount: Int) -> Unit)?,
): List<Path> {
    val fs = FileSystem.SYSTEM
    fs.createDirectories(framesDir, mustCreate = false)
    val zipFs = fs.openZip(zipPath)
    val extracted = mutableListOf<Path>()
    val seenNames = HashSet<String>()

    fun walk(dir: Path) {
        val children = runCatching { zipFs.list(dir) }.getOrDefault(emptyList())
        for (entry in children) {
            val meta = zipFs.metadataOrNull(entry) ?: continue
            if (meta.isDirectory) {
                walk(entry)
            } else if (meta.isRegularFile) {
                val baseName = entry.name.trim()
                if (baseName.isEmpty() || baseName == "." || baseName == ".." || baseName.contains('/') || baseName.contains('\\')) {
                    continue
                }
                if (!seenNames.add(baseName)) continue
                val target = framesDir / baseName
                zipFs.source(entry).use { source ->
                    fs.sink(target).use { sink ->
                        val buffer = okio.Buffer()
                        while (true) {
                            val read = source.read(buffer, 64L * 1024L)
                            if (read == -1L) break
                            sink.write(buffer, read)
                        }
                    }
                }
                extracted.add(target)
                onEntryExtracted?.invoke(extracted.size)
            }
        }
    }

    walk("/".toPath())
    return extracted
}
