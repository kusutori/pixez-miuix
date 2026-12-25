package com.perol.pixez.shared.data.repository

import com.perol.pixez.shared.data.model.DownloadStatus
import com.perol.pixez.shared.data.model.DownloadTaskHistory
import io.github.aakira.napier.Napier
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okio.Buffer
import okio.FileSystem
import okio.IOException
import okio.Path
import okio.SYSTEM
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

internal data class DownloadCompletionReplayResult(
    val protectedIds: Set<Long>,
    val hasUnidentifiedTarget: Boolean,
)

private class JournalIdentityMismatchException(
    val payloadId: Long,
    fileName: String,
) : IOException("下载完成日志 ID 与文件名不匹配: $fileName")

/**
 * Durable compensation records for files that were saved before their history reached Success.
 *
 * Cross-platform implementation backed by Okio [FileSystem.SYSTEM] with big-endian binary framing
 * and IEEE 802.3 CRC32 trailer checksum (byte-compatible with the original JVM format).
 */
internal class DownloadCompletionJournal(
    private val directory: Path?,
) {
    private val mutex = Mutex()
    private val fs = FileSystem.SYSTEM

    @OptIn(ExperimentalUuidApi::class)
    internal suspend fun recordCompletedTask(task: DownloadTaskHistory) = withContext(Dispatchers.IO) {
        require(task.id > 0L) { "完成历史必须有有效 ID" }
        require(task.status == DownloadStatus.Success) { "日志只接受成功历史" }

        mutex.withLock {
            val journalDirectory = requireWritableDirectory()
            val pending = journalDirectory / "${task.id}.${Uuid.random()}.pending"
            val target = journalDirectory / "${task.id}.completion"
            val bytes = encode(task)
            fs.write(pending) {
                write(bytes)
                flush()
            }
            fs.atomicMove(pending, target)
        }
    }

    internal suspend fun removeCompletedTask(id: Long) = withContext(Dispatchers.IO) {
        val journalDirectory = directory ?: return@withContext
        mutex.withLock {
            if (!fs.exists(journalDirectory)) return@withLock
            val prefix = "$id."
            val files = fs.list(journalDirectory)
            files.filter { path ->
                val meta = fs.metadataOrNull(path)
                val name = path.name
                meta?.isRegularFile == true &&
                    name.startsWith(prefix) &&
                    (name.endsWith(".completion") || name.endsWith(".pending"))
            }.forEach { file ->
                fs.delete(file, mustExist = false)
                if (fs.exists(file)) {
                    throw IOException("无法删除下载完成日志: ${file.name}")
                }
            }
        }
    }

    internal suspend fun replay(historyRepository: DownloadHistoryRepository): DownloadCompletionReplayResult =
        withContext(Dispatchers.IO) {
            val journalDirectory = directory
                ?: throw IOException("下载完成日志目录不可用")
            mutex.withLock {
                if (!fs.exists(journalDirectory)) {
                    return@withLock DownloadCompletionReplayResult(emptySet(), hasUnidentifiedTarget = false)
                }
                val dirMeta = fs.metadataOrNull(journalDirectory)
                if (dirMeta?.isDirectory != true) {
                    throw IOException("下载完成日志路径不是目录")
                }
                val files = fs.list(journalDirectory)
                val protectedIds = mutableSetOf<Long>()
                var hasUnidentifiedTarget = false
                files
                    .filter { path ->
                        val meta = fs.metadataOrNull(path)
                        val name = path.name
                        meta?.isRegularFile == true &&
                            (name.endsWith(".completion") || name.endsWith(".pending"))
                    }
                    .sortedBy { it.name }
                    .forEach { file ->
                        val fileId = journalFileId(file)
                        if (fileId == null) {
                            hasUnidentifiedTarget = true
                            Napier.w("下载完成日志文件名无法识别历史 ID，保留日志并跳过中断对账: ${file.name}")
                            return@forEach
                        }
                        try {
                            val task = decode(file)
                            historyRepository.saveTask(task)
                            fs.delete(file, mustExist = false)
                            if (fs.exists(file)) {
                                throw IOException("无法删除已回放的下载完成日志: ${file.name}")
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: JournalIdentityMismatchException) {
                            protectedIds += fileId
                            protectedIds += e.payloadId
                            Napier.w("下载完成日志 ID 与文件名不匹配，暂不对账两个可能的历史 ID: $fileId, ${e.payloadId}", e)
                        } catch (e: Exception) {
                            protectedIds += fileId
                            Napier.w("下载完成日志回放失败，暂不对账该历史 ID: $fileId", e)
                        }
                    }
                DownloadCompletionReplayResult(protectedIds, hasUnidentifiedTarget)
            }
        }

    private fun requireWritableDirectory(): Path {
        val target = directory ?: throw IOException("下载完成日志目录不可用")
        if (!fs.exists(target)) {
            fs.createDirectories(target, mustCreate = false)
        }
        val meta = fs.metadataOrNull(target)
        if (meta?.isDirectory != true) {
            throw IOException("下载完成日志路径不是目录")
        }
        return target
    }

    private fun encode(task: DownloadTaskHistory): ByteArray {
        val payload = Buffer()
        payload.writeInt(MAGIC)
        payload.writeInt(VERSION)
        payload.writeLong(task.id)
        payload.writeLong(task.illustId)
        payload.writeInt(task.pageIndex)
        payload.writeFramedString(task.title)
        payload.writeFramedString(task.userName)
        payload.writeFramedString(task.remoteUrl)
        payload.writeFramedString(task.fileName)
        payload.writeByte(if (task.sanityLevel != null) 1 else 0)
        task.sanityLevel?.let { payload.writeInt(it) }
        payload.writeLong(task.userId)
        payload.writeByte(if (task.medium != null) 1 else 0)
        task.medium?.let { payload.writeFramedString(it) }

        val content = payload.readByteArray()
        if (content.size > MAX_RECORD_BYTES - CHECKSUM_BYTES) {
            throw IOException("下载完成日志记录过大")
        }
        val checksum = crc32(content, 0, content.size)
        return Buffer().apply {
            write(content)
            writeInt(checksum)
        }.readByteArray()
    }

    private fun decode(file: Path): DownloadTaskHistory {
        val size = fs.metadataOrNull(file)?.size ?: -1L
        if (size < MIN_RECORD_BYTES || size > MAX_RECORD_BYTES) {
            throw IOException("下载完成日志长度无效: ${file.name}")
        }
        val bytes = fs.read(file) { readByteArray() }
        if (bytes.size < MIN_RECORD_BYTES || bytes.size > MAX_RECORD_BYTES) {
            throw IOException("下载完成日志长度无效: ${file.name}")
        }
        val contentSize = bytes.size - CHECKSUM_BYTES
        val storedChecksum = ((bytes[contentSize].toInt() and 0xFF) shl 24) or
            ((bytes[contentSize + 1].toInt() and 0xFF) shl 16) or
            ((bytes[contentSize + 2].toInt() and 0xFF) shl 8) or
            (bytes[contentSize + 3].toInt() and 0xFF)
        val actualChecksum = crc32(bytes, 0, contentSize)
        if (storedChecksum != actualChecksum) {
            throw IOException("下载完成日志校验失败: ${file.name}")
        }

        val input = Buffer().apply { write(bytes, 0, contentSize) }
        val magic = input.readInt()
        val version = input.readInt()
        val id = input.readLong()
        val task = DownloadTaskHistory(
            id = id,
            illustId = input.readLong(),
            pageIndex = input.readInt(),
            title = input.readFramedString(),
            userName = input.readFramedString(),
            remoteUrl = input.readFramedString(),
            fileName = input.readFramedString(),
            status = DownloadStatus.Success,
            sanityLevel = if (input.readByte().toInt() != 0) input.readInt() else null,
            userId = input.readLong(),
            medium = if (input.readByte().toInt() != 0) input.readFramedString() else null,
        )
        if (magic != MAGIC || version != VERSION || id <= 0L || !input.exhausted()) {
            throw IOException("下载完成日志格式无效: ${file.name}")
        }
        val fileId = file.name.substringBefore('.').toLongOrNull()
        if (fileId != id) {
            throw JournalIdentityMismatchException(id, file.name)
        }
        return task
    }

    private fun journalFileId(file: Path): Long? =
        file.name.substringBefore('.').toLongOrNull()?.takeIf { it > 0L }

    private fun Buffer.writeFramedString(value: String) {
        val bytes = value.encodeToByteArray()
        if (bytes.size > MAX_STRING_BYTES) {
            throw IOException("下载完成日志字段过大")
        }
        writeInt(bytes.size)
        write(bytes)
    }

    private fun Buffer.readFramedString(): String {
        val size = readInt()
        if (size < 0 || size > MAX_STRING_BYTES || size.toLong() > this.size) {
            throw IOException("下载完成日志字段长度无效")
        }
        return readByteArray(size.toLong()).decodeToString()
    }

    private companion object {
        const val MAGIC = 0x50585A44
        const val VERSION = 1
        const val CHECKSUM_BYTES = Int.SIZE_BYTES
        const val MIN_RECORD_BYTES = 8 + 8 + 8 + 4 + (4 * 4) + 2 + 8 + CHECKSUM_BYTES
        const val MAX_STRING_BYTES = 1 shl 20
        const val MAX_RECORD_BYTES = 4 shl 20

        private val CRC32_TABLE = IntArray(256) { index ->
            var crc = index
            repeat(8) {
                crc = if ((crc and 1) != 0) {
                    (crc ushr 1) xor 0xEDB88320.toInt()
                } else {
                    crc ushr 1
                }
            }
            crc
        }

        private fun crc32(bytes: ByteArray, offset: Int, length: Int): Int {
            var crc = -1
            for (i in offset until (offset + length)) {
                val idx = (crc xor (bytes[i].toInt() and 0xFF)) and 0xFF
                crc = (crc ushr 8) xor CRC32_TABLE[idx]
            }
            return crc.inv()
        }
    }
}
