package com.perol.pixez.shared.data.local

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlSchema
import app.cash.sqldelight.driver.native.NativeSqliteDriver

/**
 * iOS 平台的 SQLDelight 驱动工厂，基于 SQLDelight NativeSqliteDriver。
 */
class IosDriverFactory : SqlDriverFactory {
    override fun createDriver(schema: SqlSchema<QueryResult.Value<Unit>>, fileName: String): SqlDriver =
        NativeSqliteDriver(schema = schema, name = fileName)

    override fun resolveDatabaseFileName(database: LocalDatabase): String = database.fileName

    override fun closeDriver(driver: SqlDriver) {
        driver.close()
    }
}
