package com.perol.pixez.shared.platform

import com.perol.pixez.shared.data.model.Illust
import okio.FileSystem
import okio.Path
import okio.SYSTEM

actual object LocalIllustResolver {
    actual fun findDownloadedFileUri(
        illust: Illust,
        pageIndex: Int,
        customBasePath: String?,
    ): String? = runCatching {
        val fs = FileSystem.SYSTEM
        val rootDir = iosDocumentsDirectory() / "PixEz"
        if (!fs.exists(rootDir)) return@runCatching null

        val authorSubDirName = "${FileNamePolicy.sanitizeSegment(illust.user.name)}_${illust.user.id}"
        val searchDirs = buildList<Path> {
            add(rootDir)
            listOf(authorSubDirName, "NSFW_$authorSubDirName", "NSFW").forEach { sub ->
                val candidate = rootDir / sub
                if (fs.metadataOrNull(candidate)?.isDirectory == true) add(candidate)
            }
        }

        val extensions = listOf("png", "jpg", "jpeg", "gif", "webp")
        val candidateNames = buildList {
            for (ext in extensions) {
                add("${illust.id}_p$pageIndex.$ext")
                if (pageIndex == 0) add("${illust.id}.$ext")
            }
        }

        for (dir in searchDirs) {
            for (name in candidateNames) {
                val file = dir / name
                val meta = fs.metadataOrNull(file)
                if (meta?.isRegularFile == true && (meta.size ?: 0L) > 0L) {
                    return@runCatching "file://$file"
                }
            }
            val entries = runCatching { fs.list(dir) }.getOrDefault(emptyList())
            val idStr = illust.id.toString()
            val pageMarker = "_p$pageIndex."
            for (file in entries) {
                val meta = fs.metadataOrNull(file)
                if (meta?.isRegularFile == true && (meta.size ?: 0L) > 0L) {
                    val name = file.name
                    if (containsExactIllustId(name, idStr)) {
                        if (name.contains(pageMarker) || (pageIndex == 0 && !name.contains("_p"))) {
                            return@runCatching "file://$file"
                        }
                    }
                }
            }
        }
        null
    }.getOrNull()
}
