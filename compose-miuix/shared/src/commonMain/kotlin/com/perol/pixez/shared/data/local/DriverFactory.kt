package com.perol.pixez.shared.data.local

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlSchema

/**
 * SQLDelight 驱动工厂接口，供生产平台实现与 JVM 测试替身共用。
 */
interface SqlDriverFactory {
    fun createDriver(schema: SqlSchema<QueryResult.Value<Unit>>, fileName: String): SqlDriver

    fun resolveDatabaseFileName(database: LocalDatabase): String

    fun closeDriver(driver: SqlDriver)
}
