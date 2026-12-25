package com.perol.pixez.shared.data.settings

import android.content.Context
import com.russhwolf.settings.Settings
import com.russhwolf.settings.SharedPreferencesSettings

/**
 * Android 平台的 [Settings] 工厂，用于创建与旧 SharedPreferences 兼容的存储。
 */
class SettingsFactory(private val context: Context) : SettingsProvider {
    override fun createSettings(): Settings {
        val sharedPrefs = context.getSharedPreferences("FlutterSharedPreferences", Context.MODE_PRIVATE)
        return SharedPreferencesSettings(sharedPrefs)
    }

    override suspend fun migrateIfNeeded() {
        // Android 直接使用旧 SharedPreferences 文件，无需一次性导入。
    }
}
