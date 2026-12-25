package com.perol.pixez.shared.data.local

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlSchema
import app.cash.sqldelight.driver.android.AndroidSqliteDriver

/**
 * Android 平台的 SQLDelight 驱动工厂。
 * 每个旧 .db 文件通过 [fileName] 单独打开，保持与旧 Flutter 应用文件路径兼容。
 */
class DriverFactory(private val context: Context) : SqlDriverFactory {
    override fun createDriver(schema: SqlSchema<QueryResult.Value<Unit>>, fileName: String): SqlDriver {
        return AndroidSqliteDriver(
            schema,
            context,
            fileName,
            callback = object : AndroidSqliteDriver.Callback(schema) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    if (db.hasLegacyTables()) {
                        migrateLegacy(db)
                        return
                    }
                    super.onCreate(db)
                }

                override fun onUpgrade(
                    db: SupportSQLiteDatabase,
                    oldVersion: Int,
                    newVersion: Int,
                ) {
                    if (oldVersion == 0 && db.hasLegacyTables()) {
                        migrateLegacy(db)
                        return
                    }
                    super.onUpgrade(db, oldVersion, newVersion)
                }

                private fun migrateLegacy(db: SupportSQLiteDatabase) {
                    LegacyDatabaseMigrations.migrateLegacyDatabase(
                        fileName,
                        LegacyDatabaseMigrations.LegacyColumnMigrator(
                            execute = { sql -> db.execSQL(sql) },
                            queryStringList = { sql ->
                                db.query(sql).use { cursor ->
                                    buildList {
                                        while (cursor.moveToNext()) add(cursor.getString(1))
                                    }
                                }
                            },
                        ),
                    )
                }
            },
        )
    }

    override fun resolveDatabaseFileName(database: LocalDatabase): String =
        database.candidateFileNames.firstOrNull { context.getDatabasePath(it).exists() } ?: database.fileName

    override fun closeDriver(driver: SqlDriver) {
        driver.close()
    }

    private fun SupportSQLiteDatabase.hasLegacyTables(): Boolean {
        query("SELECT name FROM sqlite_master WHERE type='table'").use { cursor ->
            val tableNames = buildList {
                while (cursor.moveToNext()) add(cursor.getString(0).orEmpty())
            }
            return LegacyDatabaseMigrations.hasLegacyUserTables(tableNames)
        }
    }
}
