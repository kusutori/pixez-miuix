package com.perol.pixez.shared.data.settings

import com.russhwolf.settings.Settings

/**
 * [Settings] 工厂接口，供生产平台实现与 JVM 测试替身共用。
 */
interface SettingsProvider {
    fun createSettings(): Settings

    suspend fun migrateIfNeeded()
}
