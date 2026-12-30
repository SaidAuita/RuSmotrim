package com.rusmotrim.app

import java.io.File

object DesktopPaths {
    val exeDirectory: File by lazy {
        val jpackageAppPath = System.getProperty("jpackage.app-path")
        if (!jpackageAppPath.isNullOrBlank()) {
            File(jpackageAppPath).parentFile ?: File(System.getProperty("user.dir"))
        } else {
            File(System.getProperty("user.dir"))
        }
    }

    val isPortable: Boolean by lazy {
        val prop = System.getProperty("rusmotrim.portable")?.equals("true", ignoreCase = true) == true
        prop ||
            File(exeDirectory, ".portable").exists() ||
            File(exeDirectory, "portable.txt").exists() ||
            File(exeDirectory, "data").isDirectory
    }

    val appDataRoot: File by lazy {
        val dir = if (isPortable) {
            File(exeDirectory, "data")
        } else {
            val roamingAppData = System.getenv("APPDATA")
                ?.takeIf { it.isNotBlank() }
                ?.let(::File)
                ?: File(System.getProperty("user.home"), "AppData/Roaming")
            File(roamingAppData, "RuSmotrim")
        }
        dir.apply { mkdirs() }
    }

    val filesDir: File by lazy { File(appDataRoot, "files").apply { mkdirs() } }
    val cacheDir: File by lazy { File(appDataRoot, "cache").apply { mkdirs() } }
    val databasesDir: File by lazy { File(appDataRoot, "databases").apply { mkdirs() } }
    val dataStoreDir: File by lazy { File(appDataRoot, "datastore").apply { mkdirs() } }
    val prefsDir: File by lazy { File(appDataRoot, "shared_prefs").apply { mkdirs() } }
    val userHomeDir: File by lazy { File(System.getProperty("user.home")) }

    val publicDownloadsDir: File by lazy {
        val dl = File(userHomeDir, "Downloads")
        if (dl.exists()) dl else userHomeDir
    }

    val publicVideosDir: File by lazy {
        if (isPortable) {
            File(appDataRoot, "Downloads").apply { mkdirs() }
        } else {
            val videos = File(userHomeDir, "Videos")
            val base = if (videos.exists()) videos else publicDownloadsDir
            File(base, "RuSmotrim").apply { mkdirs() }
        }
    }

    fun externalFilesDir(type: String?): File {
        if (type == null) return File(appDataRoot, "external").apply { mkdirs() }
        if (type.equals("Movies", ignoreCase = true)) return publicVideosDir
        return File(File(appDataRoot, "external"), type).apply { mkdirs() }
    }
}
