package com.perol.pixez.shared.platform

import io.github.aakira.napier.Napier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path
import okio.SYSTEM
import platform.Photos.PHAssetCreationRequest
import platform.Photos.PHAssetResourceTypePhoto
import platform.Photos.PHAuthorizationStatusAuthorized
import platform.Photos.PHAuthorizationStatusLimited
import platform.Photos.PHPhotoLibrary
import kotlin.coroutines.resume

actual class IllustSaver actual constructor() : IllustFileSaver {
    actual override suspend fun save(
        fileName: String,
        bytes: ByteArray,
        subDir: String?,
        customBasePath: String?,
    ): String = withContext(Dispatchers.IO) {
        val safeName = FileNamePolicy.requireSafeBaseName(fileName)
        val targetPath = resolveTargetPath(safeName, subDir)
        val fs = FileSystem.SYSTEM
        targetPath.parent?.let { fs.createDirectories(it, mustCreate = false) }
        fs.write(targetPath) { write(bytes) }
        if (isPhotoLibraryImage(safeName)) {
            saveBytesToPhotoLibrary(bytes)
        }
        targetPath.toString()
    }

    actual override suspend fun saveFromTempFile(
        fileName: String,
        tempFilePath: Path,
        subDir: String?,
        customBasePath: String?,
    ): String = withContext(Dispatchers.IO) {
        val safeName = FileNamePolicy.requireSafeBaseName(fileName)
        val targetPath = resolveTargetPath(safeName, subDir)
        val fs = FileSystem.SYSTEM
        targetPath.parent?.let { fs.createDirectories(it, mustCreate = false) }
        val bytes = fs.read(tempFilePath) { readByteArray() }
        fs.write(targetPath) { write(bytes) }
        runCatching { fs.delete(tempFilePath, mustExist = false) }
        if (isPhotoLibraryImage(safeName)) {
            saveBytesToPhotoLibrary(bytes)
        }
        targetPath.toString()
    }

    private fun resolveTargetPath(safeName: String, subDir: String?): Path {
        var dir = iosDocumentsDirectory() / "PixEz"
        val cleanSub = subDir?.trim().orEmpty()
        if (cleanSub.isNotEmpty()) {
            cleanSub.split('/').filter { it.isNotBlank() }.forEach { seg ->
                dir /= FileNamePolicy.sanitizeSegment(seg)
            }
        }
        return dir / safeName
    }

    private fun isPhotoLibraryImage(fileName: String): Boolean {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        return ext in setOf("png", "jpg", "jpeg", "gif", "webp")
    }

    private suspend fun saveBytesToPhotoLibrary(bytes: ByteArray) {
        val granted = ensurePhotoLibraryAddPermission()
        if (!granted) {
            Napier.w("iOS 相册写入权限未授予，已仅保存到「文件 -> PixEz」目录", tag = "IllustSaver")
            return
        }
        val nsData = bytes.toNSData()
        suspendCancellableCoroutine<Unit> { cont ->
            PHPhotoLibrary.sharedPhotoLibrary().performChanges(
                changeBlock = {
                    val request = PHAssetCreationRequest.creationRequestForAsset()
                    request.addResourceWithType(PHAssetResourceTypePhoto, data = nsData, options = null)
                },
                completionHandler = { success, error ->
                    if (!success) {
                        Napier.w("写入 iOS 相册失败: ${error?.localizedDescription}", tag = "IllustSaver")
                    }
                    if (cont.isActive) cont.resume(Unit)
                },
            )
        }
    }

    private suspend fun ensurePhotoLibraryAddPermission(): Boolean =
        suspendCancellableCoroutine { cont ->
            val current = PHPhotoLibrary.authorizationStatus()
            if (current == PHAuthorizationStatusAuthorized || current == PHAuthorizationStatusLimited) {
                if (cont.isActive) cont.resume(true)
                return@suspendCancellableCoroutine
            }
            PHPhotoLibrary.requestAuthorization { status ->
                val ok = status == PHAuthorizationStatusAuthorized || status == PHAuthorizationStatusLimited
                if (cont.isActive) cont.resume(ok)
            }
        }
}
