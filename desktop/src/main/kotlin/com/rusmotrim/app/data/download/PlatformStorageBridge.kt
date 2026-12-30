package com.rusmotrim.app.data.download

import android.content.Context
import com.rusmotrim.app.DesktopPaths
import com.rusmotrim.app.data.settings.SmotrimSettings
import java.awt.Desktop
import java.io.File

object PlatformStorageBridge {

    fun defaultDownloadDirectory(context: Context): File =
        DesktopPaths.publicVideosDir.apply { mkdirs() }

    fun resolvedDownloadDirectoryLabel(context: Context, settings: SmotrimSettings): String =
        settings.customDownloadDirectoryPath.ifBlank { defaultDownloadDirectory(context).absolutePath }

    fun resolveTargetFile(
        context: Context,
        settings: SmotrimSettings,
        subFolder: String?,
        fileName: String,
    ): File {
        val base = settings.customDownloadDirectoryPath
            .takeIf { it.isNotBlank() }
            ?.let(::File)
            ?.takeIf { it.exists() || it.mkdirs() }
            ?: defaultDownloadDirectory(context)
        val dir = if (!subFolder.isNullOrBlank()) File(base, subFolder).apply { mkdirs() } else base
        return File(dir, fileName)
    }

    fun copyCompletedTempToSafIfConfigured(
        context: Context,
        settings: SmotrimSettings,
        tempFile: File,
        subFolder: String?,
        fileName: String,
        mimeType: String,
    ): String? = null

    fun deleteSafUriIfPresent(context: Context, safUriString: String) {}

    fun openContainingFolderIfSupported(filePath: String): Boolean = runCatching {
        val file = File(filePath)
        val targetDir = if (file.isDirectory) file else file.parentFile
        if (targetDir != null && targetDir.exists()) {
            if (file.isFile) {
                ProcessBuilder("explorer.exe", "/select,${file.absolutePath}").start()
            } else {
                Desktop.getDesktop().open(targetDir)
            }
            true
        } else {
            false
        }
    }.getOrDefault(false)
}
