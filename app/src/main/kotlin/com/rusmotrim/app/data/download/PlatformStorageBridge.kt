package com.rusmotrim.app.data.download

import android.content.Context
import android.net.Uri
import android.os.Environment
import androidx.documentfile.provider.DocumentFile
import com.rusmotrim.app.data.settings.SmotrimSettings
import java.io.File
import java.io.OutputStream

object PlatformStorageBridge {

    fun defaultDownloadDirectory(context: Context): File {
        val publicMovies = runCatching {
            val pub = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES)
            File(pub, "RuSmotrim").takeIf { it.exists() || it.mkdirs() }
        }.getOrNull()
        if (publicMovies != null && publicMovies.canWrite()) {
            return publicMovies
        }
        val appExt = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES)
            ?: File(context.filesDir, "Downloads")
        return File(appExt, "RuSmotrim").apply { mkdirs() }
    }

    fun resolvedDownloadDirectoryLabel(context: Context, settings: SmotrimSettings): String {
        if (settings.customDownloadTreeUri.isNotBlank()) {
            val docName = runCatching {
                val tree = DocumentFile.fromTreeUri(context, Uri.parse(settings.customDownloadTreeUri))
                tree?.name
            }.getOrNull()
            return if (!docName.isNullOrBlank()) "Папка носителя: $docName" else settings.customDownloadTreeUri
        }
        if (settings.customDownloadDirectoryPath.isNotBlank()) {
            return settings.customDownloadDirectoryPath
        }
        return defaultDownloadDirectory(context).absolutePath
    }

    fun resolveTargetFile(
        context: Context,
        settings: SmotrimSettings,
        subFolder: String?,
        fileName: String,
    ): File {
        val base = settings.customDownloadDirectoryPath
            .takeIf { it.isNotBlank() }
            ?.let(::File)
            ?.takeIf { (it.exists() || it.mkdirs()) && it.canWrite() }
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
    ): String? {
        val treeUriStr = settings.customDownloadTreeUri.takeIf { it.isNotBlank() } ?: return null
        val tree = DocumentFile.fromTreeUri(context, Uri.parse(treeUriStr)) ?: return null
        if (!tree.canWrite()) return null
        val targetDir = if (!subFolder.isNullOrBlank()) {
            tree.findFile(subFolder)?.takeIf { it.isDirectory }
                ?: tree.createDirectory(subFolder)
                ?: tree
        } else {
            tree
        }
        targetDir.findFile(fileName)?.delete()
        val created = targetDir.createFile(mimeType, fileName) ?: return null
        val out: OutputStream = context.contentResolver.openOutputStream(created.uri) ?: return null
        out.use { dst ->
            tempFile.inputStream().use { src ->
                src.copyTo(dst, 64 * 1024)
            }
        }
        return created.uri.toString()
    }

    fun deleteSafUriIfPresent(context: Context, safUriString: String) {
        if (safUriString.isBlank()) return
        runCatching {
            DocumentFile.fromSingleUri(context, Uri.parse(safUriString))?.delete()
        }
    }

    fun openContainingFolderIfSupported(filePath: String): Boolean = false
}
