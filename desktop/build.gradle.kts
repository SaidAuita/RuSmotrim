import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("org.jetbrains.compose")
}

kotlin {
    jvmToolchain(25)
    compilerOptions {
        freeCompilerArgs.addAll(
            "-Xskip-metadata-version-check",
        )
    }
}

val excludedAndroidOnlyFiles = setOf(
    "MainActivity.kt",
    "RuSmotrimApp.kt",
    "VideoPlayerActivity.kt",
    "PlatformStorageBridge.kt",
    "ExternalPlayerBridge.kt",
)

val desktopCodeReplacements = listOf(
    "ImageRequest.Builder(ctx)" to "ImageRequest.Builder(coil3.PlatformContext.INSTANCE)",
    "decorFitsSystemWindows = false," to "",
    "ev.nativeKeyEvent.action" to "android.view.DesktopKeyEventBridge.actionOf(ev.nativeKeyEvent)",
    "ev.nativeKeyEvent.keyCode" to "android.view.DesktopKeyEventBridge.keyCodeOf(ev.nativeKeyEvent)",
)

val syncSharedAppSources by tasks.registering {
    val srcRoot = rootProject.file("app/src/main/kotlin")
    val outRoot = layout.buildDirectory.dir("generated/sharedAppKotlin")
    inputs.dir(srcRoot)
    inputs.property("replacementsHash", desktopCodeReplacements.hashCode())
    outputs.dir(outRoot)

    doLast {
        val targetRoot = outRoot.get().asFile
        if (targetRoot.exists()) {
            targetRoot.deleteRecursively()
        }
        srcRoot.walkTopDown()
            .filter { it.isFile && it.extension == "kt" && it.name !in excludedAndroidOnlyFiles }
            .forEach { srcFile ->
                val relPath = srcFile.relativeTo(srcRoot).path
                val dstFile = File(targetRoot, relPath)
                dstFile.parentFile?.mkdirs()
                var content = srcFile.readText(Charsets.UTF_8).replace("\r\n", "\n")
                for ((from, to) in desktopCodeReplacements) {
                    if (content.contains(from)) {
                        content = content.replace(from, to)
                    }
                }
                dstFile.writeText(content, Charsets.UTF_8)
            }
        val bundledActors = rootProject.file("app/src/main/assets/actors.db")
        val desktopActorsRes = project.file("src/main/resources/actors.db")
        if (bundledActors.isFile && (!desktopActorsRes.isFile || desktopActorsRes.length() != bundledActors.length())) {
            desktopActorsRes.parentFile?.mkdirs()
            bundledActors.copyTo(desktopActorsRes, overwrite = true)
        }
    }
}

sourceSets {
    main {
        kotlin {
            srcDir("src/main/kotlin")
            srcDir(syncSharedAppSources)
        }
    }
}

tasks.withType<Copy>().configureEach {
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
}

dependencies {
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation(compose.materialIconsExtended)

    implementation("org.jetbrains.androidx.lifecycle:lifecycle-runtime-compose:2.11.0")
    implementation("org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-compose:2.11.0")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.11.0")
    implementation(libs.kotlinx.serialization.json)

    implementation("androidx.datastore:datastore-preferences-core:1.2.1")

    // Coil 3 Image Loading (JVM Desktop)
    implementation(libs.coil3.compose)
    implementation(libs.coil3.network.okhttp)

    // OkHttp
    implementation(libs.okhttp)
    implementation(libs.slf4j.simple)

    // SQLite JDBC for SmotrimUserDatabase
    implementation("org.xerial:sqlite-jdbc:3.55.0.0")

    // JNA for Windows 11 DWM dark titlebar & PotPlayer IPC
    implementation("net.java.dev.jna:jna:5.17.0")
    implementation("net.java.dev.jna:jna-platform:5.17.0")

    testImplementation(libs.junit)
}

compose.desktop {
    application {
        mainClass = "com.rusmotrim.app.DesktopMainKt"

        jvmArgs += listOf(
            "-Xmx1g",
            "-Dfile.encoding=UTF-8",
            "--enable-native-access=ALL-UNNAMED",
        )

        nativeDistributions {
            targetFormats(TargetFormat.Exe, TargetFormat.Msi)
            packageName = "RuSmotrim"
            packageVersion = "1.08.0"
            description = "RuSmotrim — Global Search, Live TV, 12-Day Archive, Movies, Series, Radio & Offline Downloader for Smotrim"
            vendor = "RuSmotrim"
            copyright = "Copyright (c) 2026 RuSmotrim"

            modules(
                "java.datatransfer",
                "java.desktop",
                "java.logging",
                "java.management",
                "java.naming",
                "java.net.http",
                "java.prefs",
                "java.scripting",
                "java.security.jgss",
                "java.security.sasl",
                "java.sql",
                "java.xml",
                "jdk.charsets",
                "jdk.crypto.cryptoki",
                "jdk.crypto.ec",
                "jdk.crypto.mscapi",
                "jdk.httpserver",
                "jdk.localedata",
                "jdk.unsupported",
                "jdk.unsupported.desktop",
                "jdk.zipfs",
            )

            windows {
                iconFile.set(rootProject.file("ico/rusmotrim.ico"))
                menuGroup = "RuSmotrim"
                shortcut = true
                dirChooser = true
                perUserInstall = true
                upgradeUuid = "3a92d8f4-4c88-47b1-9f63-58e7a140c912"
            }
        }

        buildTypes.release.proguard {
            isEnabled.set(false)
        }
    }
}
