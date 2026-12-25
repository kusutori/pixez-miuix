package com.perol.pixez.shared.data.settings

import com.russhwolf.settings.NSUserDefaultsSettings
import com.russhwolf.settings.Settings
import platform.Foundation.NSUserDefaults

/**
 * iOS 平台的 [Settings] 工厂，基于 NSUserDefaults。
 */
class IosSettingsFactory : SettingsProvider {
    override fun createSettings(): Settings = NSUserDefaultsSettings(NSUserDefaults.standardUserDefaults)

    override suspend fun migrateIfNeeded() {
        // iOS 直接使用 NSUserDefaults，无需迁移。
    }
}
