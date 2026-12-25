import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidKmpLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.sqldelight)
}

kotlin {
    @Suppress("UnstableApiUsage")
    android {
        namespace = "com.perol.pixez.shared"
        compileSdk {
            version = release(37) {
                minorApiLevel = 2
            }
        }
        minSdk = 31

        withJava()

        androidResources {
            enable = true
        }

        withHostTestBuilder {
        }.configure {
            isReturnDefaultValues = true
        }

        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    listOf(
        iosArm64(),
        iosSimulatorArm64(),
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "Shared"
            isStatic = true
            linkerOpts("-lsqlite3")
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)

            // MIUIX
            implementation(libs.miuix.ui)
            implementation(libs.miuix.preference)
            implementation(libs.miuix.icons.symbol)
            implementation(libs.miuix.blur)
            implementation(libs.miuix.material)
            implementation(libs.miuix.glass)

            implementation(libs.zoomable)

            // Ktor
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.serialization.kotlinx.json)
            implementation(libs.ktor.client.logging)

            // Kotlinx / Okio
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.datetime)
            api(libs.okio)

            // Navigation / Logging
            api(libs.decompose)
            api(libs.decompose.compose)
            implementation(libs.navigationevent.compose)
            implementation(libs.napier)

            // Settings
            api(libs.multiplatform.settings)

            // SQLDelight
            api(libs.sqldelight.runtime)

            // Coil
            implementation(libs.coil.compose)
            implementation(libs.coil.network.ktor3)
        }

        androidMain.dependencies {
            compileOnly(projects.systemAnimationStubs)
            implementation(libs.sharedview.kit)

            // COUI（ColorOS 皮肤，仅 Android）
            implementation(libs.androidx.core.ktx)
            implementation(libs.coui)

            // Ktor OkHttp + DoH
            implementation(libs.ktor.client.okhttp)
            implementation(libs.okhttp.dnsoverhttps)

            // SQLDelight Android Driver
            implementation(libs.sqldelight.android.driver)

            // AndroidX Lifecycle / Activity
            implementation(libs.androidx.activity.compose)
            implementation(libs.androidx.lifecycle.viewmodel)
            implementation(libs.androidx.lifecycle.runtime.compose)

            // Coil GIF (Android ImageDecoder)
            implementation(libs.coil.gif)
        }

        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
            implementation(libs.sqldelight.native.driver)
        }

        getByName("androidHostTest").dependencies {
            implementation(kotlin("test-junit"))
            implementation(libs.junit)
            implementation(libs.ktor.client.mock)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.sqldelight.sqlite.driver)
        }
    }
}

compose.resources {
    packageOfResClass = "com.perol.pixez.shared.generated.resources"
}

tasks.withType<app.cash.sqldelight.gradle.VerifyMigrationTask>().configureEach {
    onlyIf {
        val skip = project.findProperty("skipVerifyMigrations")?.toString()?.toBoolean() ?: false
        !skip && !System.getProperty("os.name").orEmpty().lowercase().contains("win")
    }
}

sqldelight {
    databases {
        create("AccountDatabase") {
            packageName.set("com.perol.pixez.shared.data.local.account")
            srcDirs.setFrom("src/commonMain/sqldelight/account")
        }
        create("GlanceIllustPersistDatabase") {
            packageName.set("com.perol.pixez.shared.data.local.glanceillustpersist")
            srcDirs.setFrom("src/commonMain/sqldelight/glanceillustpersist")
        }
        create("TaskDatabase") {
            packageName.set("com.perol.pixez.shared.data.local.task")
            srcDirs.setFrom("src/commonMain/sqldelight/task")
        }
        create("KVPairDatabase") {
            packageName.set("com.perol.pixez.shared.data.local.kvpair")
            srcDirs.setFrom("src/commonMain/sqldelight/kvpair")
        }
        create("BanIllustIdDatabase") {
            packageName.set("com.perol.pixez.shared.data.local.banillustid")
            srcDirs.setFrom("src/commonMain/sqldelight/banillustid")
        }
        create("BanUserIdDatabase") {
            packageName.set("com.perol.pixez.shared.data.local.banuserid")
            srcDirs.setFrom("src/commonMain/sqldelight/banuserid")
        }
        create("BanTagDatabase") {
            packageName.set("com.perol.pixez.shared.data.local.bantag")
            srcDirs.setFrom("src/commonMain/sqldelight/bantag")
        }
        create("IllustPersistDatabase") {
            packageName.set("com.perol.pixez.shared.data.local.illustpersist")
            srcDirs.setFrom("src/commonMain/sqldelight/illustpersist")
        }
        create("NovelPersistDatabase") {
            packageName.set("com.perol.pixez.shared.data.local.novelpersist")
            srcDirs.setFrom("src/commonMain/sqldelight/novelpersist")
        }
    }
}
