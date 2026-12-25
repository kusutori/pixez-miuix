package com.perol.pixez.shared.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.decode.Decoder
import com.perol.pixez.shared.data.model.Illust
import io.github.aakira.napier.Napier
import okio.FileSystem
import okio.SYSTEM
import platform.UIKit.UIApplication
import platform.UIKit.UIBackgroundTaskIdentifier
import platform.UIKit.UIBackgroundTaskInvalid
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

actual class AppInstaller actual constructor() {
    actual fun install(filePath: String): Boolean = false

    actual fun getUpdateSaveDir(): String {
        val dir = iosCachesDirectory() / "updates"
        runCatching { FileSystem.SYSTEM.createDirectories(dir, mustCreate = false) }
        return dir.toString()
    }
}

actual fun getPlatformGifDecoderFactories(): List<Decoder.Factory> = emptyList()

@Composable
actual fun rememberDirectoryPicker(
    initialDirectory: String?,
    dialogTitle: String?,
    onResult: (String?) -> Unit,
): () -> Unit = { onResult(null) }

actual class DownloadNotifier actual constructor() : DownloadNotificationSink {
    actual override fun notifyProgress(id: Long, title: String, current: Int, total: Int) = Unit
    actual override fun notifyFinished(id: Long, title: String, successCount: Int, failedCount: Int) = Unit
    actual override fun cancel(id: Long) = Unit
}

@Composable
actual fun rememberDragBackGestureEnabled(): Boolean = true

actual class FileLocator actual constructor() {
    actual fun showInFileManager(filePath: String): Boolean = false
}

@Composable
actual fun Modifier.illustDragAndDropSource(illust: Illust, pageIndex: Int): Modifier = this

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) = Unit

actual object PlatformDownloadKeeper {
    private val lock = PlatformLock()
    private val activeTasks = HashMap<Long, Int>()
    private var bgTaskId: UIBackgroundTaskIdentifier = UIBackgroundTaskInvalid

    actual fun acquire(taskId: Long) {
        val shouldBegin = withPlatformLock(lock) {
            val wasEmpty = activeTasks.isEmpty()
            activeTasks[taskId] = (activeTasks[taskId] ?: 0) + 1
            wasEmpty
        }
        if (shouldBegin) {
            dispatch_async(dispatch_get_main_queue()) {
                val id = UIApplication.sharedApplication.beginBackgroundTaskWithName("PixEzDownload") {
                    endBackgroundTaskLocked()
                }
                withPlatformLock(lock) {
                    if (activeTasks.isNotEmpty()) {
                        bgTaskId = id
                    } else if (id != UIBackgroundTaskInvalid) {
                        UIApplication.sharedApplication.endBackgroundTask(id)
                    }
                }
            }
        }
    }

    actual fun release(taskId: Long) {
        val shouldEnd = withPlatformLock(lock) {
            val remaining = (activeTasks[taskId] ?: 0) - 1
            if (remaining > 0) {
                activeTasks[taskId] = remaining
                false
            } else {
                activeTasks.remove(taskId)
                activeTasks.isEmpty()
            }
        }
        if (shouldEnd) {
            dispatch_async(dispatch_get_main_queue()) {
                endBackgroundTaskLocked()
            }
        }
    }

    private fun endBackgroundTaskLocked() {
        val id = withPlatformLock(lock) {
            val current = bgTaskId
            bgTaskId = UIBackgroundTaskInvalid
            current
        }
        if (id != UIBackgroundTaskInvalid) {
            runCatching { UIApplication.sharedApplication.endBackgroundTask(id) }
                .onFailure { Napier.w("结束 iOS 后台任务失败", it) }
        }
    }
}

actual class PlatformPhotoPicker actual constructor() {
    actual fun pickPhoto(
        title: String,
        onResult: (byteArray: ByteArray?, fileName: String?) -> Unit,
    ) {
        onResult(null, null)
    }
}

internal actual fun defaultSafTreePicker(): SafTreePicker = object : SafTreePicker {
    override suspend fun pickTreeUri(): String? = null
}

internal actual fun defaultSafSaverFactory(): (SafTreeUriStore) -> IllustFileSaver = { _ ->
    IllustSaver()
}

@Composable
actual fun rememberSafTreePicker(onResult: (String?) -> Unit): () -> Unit = { onResult(null) }

@Composable
actual fun rememberScreenCornerRadius(): Dp = 39.dp
