package com.perol.pixez.shared.platform

import io.github.aakira.napier.Antilog
import io.github.aakira.napier.LogLevel
import io.github.aakira.napier.Napier
import kotlinx.datetime.Clock
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath
import okio.SYSTEM
import okio.use

actual fun errorLogDirectory(): String? = (iosDocumentsDirectory() / "logs").toString()

actual fun downloadCompletionJournalDirectory(): Path? =
    iosCachesDirectory() / "download-completion-journal"

actual fun installErrorLogAntilog() {
    val dir = errorLogDirectory() ?: return
    Napier.base(IosFileErrorAntilog(dir.toPath()))
}

internal fun writeIosCrashLog(throwable: Throwable) {
    val dir = errorLogDirectory()?.toPath() ?: return
    runCatching {
        val fs = FileSystem.SYSTEM
        fs.createDirectories(dir, mustCreate = false)
        val ts = Clock.System.now().toEpochMilliseconds()
        val file = dir / "crash-$ts.log"
        val body = ErrorLogSanitizer.sanitize(throwable.stackTraceToString()).orEmpty()
        fs.write(file) { writeUtf8(body) }
    }
}

private class IosFileErrorAntilog(
    private val directory: Path,
) : Antilog() {
    private val lock = PlatformLock()

    override fun performLog(priority: LogLevel, tag: String?, throwable: Throwable?, message: String?) {
        if (priority != LogLevel.WARNING && priority != LogLevel.ERROR && priority != LogLevel.ASSERT) return
        val sanitizedMsg = ErrorLogSanitizer.sanitize(message)
        val sanitizedErr = ErrorLogSanitizer.sanitize(throwable?.stackTraceToString())
        val ts = Clock.System.now().toEpochMilliseconds()
        val line = buildString {
            append(ts)
            append(' ')
            append(priority.name)
            if (!tag.isNullOrBlank()) append(" [$tag]")
            if (!sanitizedMsg.isNullOrBlank()) append(' ').append(sanitizedMsg)
            append('\n')
            if (!sanitizedErr.isNullOrBlank()) {
                append(sanitizedErr)
                append('\n')
            }
        }
        withPlatformLock(lock) {
            runCatching {
                val fs = FileSystem.SYSTEM
                fs.createDirectories(directory, mustCreate = false)
                val logFile = directory / "error.log"
                val size = fs.metadataOrNull(logFile)?.size ?: 0L
                if (size > 2L * 1024L * 1024L) {
                    val rotated = directory / "error.1.log"
                    fs.delete(rotated, mustExist = false)
                    fs.atomicMove(logFile, rotated)
                }
                fs.appendingSink(logFile).use { sink ->
                    val buf = okio.Buffer().writeUtf8(line)
                    sink.write(buf, buf.size)
                }
            }
        }
    }
}
