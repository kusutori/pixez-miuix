package com.perol.pixez.shared.platform

import androidx.compose.runtime.Composable
import com.perol.pixez.shared.data.settings.SettingsRepository
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * SAF 目录授权状态读写。
 *
 * 持久化键名固定为 [KEY_SAF_TREE_URI]，只用 [SettingsRepository] 已有的通用 API（getString/setString），
 * 不新增设置属性，也不改 SettingsRepository 本身。
 */
interface SafTreeUriStore {
    /** 当前持久化的 tree URI；未授权或已清空时返回 null。 */
    fun readTreeUri(): String?

    /** 写入（null/空串表示清除授权）。 */
    fun writeTreeUri(treeUri: String?)
}

/** 基于 [SettingsRepository] 通用键值 API 的默认实现。 */
class SettingsSafTreeUriStore(
    private val settingsRepository: SettingsRepository,
) : SafTreeUriStore {
    override fun readTreeUri(): String? =
        settingsRepository.getString(KEY_SAF_TREE_URI)?.takeIf { it.isNotBlank() }

    override fun writeTreeUri(treeUri: String?) {
        // setString 的可空入参在底层 Settings 上行为不一致，统一写空串表示「无授权」。
        settingsRepository.setString(KEY_SAF_TREE_URI, treeUri.orEmpty())
    }

    companion object {
        const val KEY_SAF_TREE_URI = "saf_tree_uri"
    }
}

/**
 * SAF 目录选择器：拉起 ACTION_OPEN_DOCUMENT_TREE 并等待用户结果。
 *
 * 取消或无法拉起时返回 null；调用方据此判定「本次保存失败」。
 */
interface SafTreePicker {
    suspend fun pickTreeUri(): String?
}

/** SAF 目录未授权（既无持久化授权，也无法在本次保存中取得）。 */
class SafTreeNotAuthorizedException(
    message: String = "SAF 目录未授权",
) : IllegalStateException(message)

/** 用户在目录选择器中取消：本次保存失败。 */
class SafDirectorySelectionCancelledException : IllegalStateException("用户取消 SAF 目录选择")

/**
 * 保存方式路由：按 [SaveMode] 在 MediaStore 保存器与 SAF 保存器之间二选一。
 *
 * SAF 分支在未授权时先拉起目录选择（[SafTreePicker]），成功后持久化授权再落盘；
 * 用户取消或无法拉起时抛 [SafDirectorySelectionCancelledException]，本次保存按失败处理。
 */
class SaveModeSaver(
    private val modeProvider: () -> SaveMode,
    private val mediaStoreSaver: IllustFileSaver,
    private val safSaver: IllustFileSaver,
    private val treeUriStore: SafTreeUriStore,
    private val treePicker: SafTreePicker,
) : IllustFileSaver {

    /** 授权补齐锁：并发多页下载时只拉起一次目录选择，其余协程复用已写入的授权。 */
    private val authorizationLock = Mutex()

    override suspend fun save(
        fileName: String,
        bytes: ByteArray,
        subDir: String?,
        customBasePath: String?,
    ): String = route { saver ->
        saver.save(fileName, bytes, subDir = subDir, customBasePath = customBasePath)
    }

    override suspend fun saveFromTempFile(
        fileName: String,
        tempFilePath: okio.Path,
        subDir: String?,
        customBasePath: String?,
    ): String = route { saver ->
        saver.saveFromTempFile(fileName, tempFilePath, subDir = subDir, customBasePath = customBasePath)
    }

    private suspend fun route(block: suspend (IllustFileSaver) -> String): String {
        if (modeProvider() != SaveMode.SAF) return block(mediaStoreSaver)
        ensureTreeUri()
        return block(safSaver)
    }

    private suspend fun ensureTreeUri() {
        if (!treeUriStore.readTreeUri().isNullOrBlank()) return
        authorizationLock.withLock {
            if (!treeUriStore.readTreeUri().isNullOrBlank()) return@withLock
            val picked = treePicker.pickTreeUri()
                ?: throw SafDirectorySelectionCancelledException()
            treeUriStore.writeTreeUri(picked)
        }
    }
}

internal expect fun defaultSafTreePicker(): SafTreePicker

internal expect fun defaultSafSaverFactory(): (SafTreeUriStore) -> IllustFileSaver

@Composable
expect fun rememberSafTreePicker(onResult: (String?) -> Unit): () -> Unit
