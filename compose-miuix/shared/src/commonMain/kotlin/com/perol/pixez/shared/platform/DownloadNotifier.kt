package com.perol.pixez.shared.platform

/**
 * 下载状态通知的边界；通知属于尽力而为的系统副作用，失败不应改变下载任务终态。
 */
interface DownloadNotificationSink {
    fun notifyProgress(id: Long, title: String, current: Int, total: Int)
    fun notifyFinished(id: Long, title: String, successCount: Int, failedCount: Int)
    fun cancel(id: Long)
}

expect class DownloadNotifier() : DownloadNotificationSink {
    override fun notifyProgress(id: Long, title: String, current: Int, total: Int)
    override fun notifyFinished(id: Long, title: String, successCount: Int, failedCount: Int)
    override fun cancel(id: Long)
}
