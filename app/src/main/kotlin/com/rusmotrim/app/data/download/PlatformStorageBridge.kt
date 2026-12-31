package com.rusmotrim.app.data.download

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.documentfile.provider.DocumentFile
import com.rusmotrim.app.data.model.AppInstallLaunchResult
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

    val isWindowsDesktop: Boolean = false
    val isWindowsPortableInstall: Boolean = false

    fun openBundledActorsDbStream(context: Context): java.io.InputStream? =
        runCatching { context.assets.open("actors.db") }.getOrNull()

    fun launchDownloadedUpdateInstaller(
        context: Context,
        updateFile: File,
        onSeamlessDesktopExit: (() -> Unit)? = null,
    ): AppInstallLaunchResult {
        if (!updateFile.exists() || updateFile.length() <= 0L) {
            return AppInstallLaunchResult.Failed("Файл обновления APK не найден")
        }
        runCatching { exportApkCopyToPublicDownloads(context, updateFile) }
        return try {
            if (!context.packageManager.canRequestPackageInstalls()) {
                val permIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}"),
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(permIntent)
                AppInstallLaunchResult.NeedsInstallPermission
            } else {
                val contentUri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    updateFile,
                )
                val installIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(contentUri, "application/vnd.android.package-archive")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(installIntent)
                AppInstallLaunchResult.Launched
            }
        } catch (t: Throwable) {
            AppInstallLaunchResult.Failed(t.message ?: "Не удалось открыть установщик APK")
        }
    }

    private fun exportApkCopyToPublicDownloads(context: Context, apkFile: File) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            runCatching {
                resolver.delete(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    "${MediaStore.MediaColumns.DISPLAY_NAME} = ?",
                    arrayOf(apkFile.name),
                )
            }
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, apkFile.name)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/vnd.android.package-archive")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return
            resolver.openOutputStream(uri)?.use { out ->
                apkFile.inputStream().use { inp -> inp.copyTo(out) }
            }
            values.clear()
            values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        }
    }
}
