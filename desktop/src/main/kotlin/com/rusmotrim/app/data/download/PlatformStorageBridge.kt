package com.rusmotrim.app.data.download

import android.content.Context
import com.rusmotrim.app.DesktopPaths
import com.rusmotrim.app.data.model.AppInstallLaunchResult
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

    val isWindowsDesktop: Boolean = true

    fun openBundledActorsDbStream(context: Context): java.io.InputStream? {
        PlatformStorageBridge::class.java.classLoader?.getResourceAsStream("actors.db")?.let { return it }
        val devCandidates = listOf(
            File("app/src/main/assets/actors.db"),
            File("releases/actors.db"),
        )
        return devCandidates.firstOrNull { it.isFile }?.inputStream()
    }

    val isWindowsPortableInstall: Boolean
        get() {
            if (DesktopPaths.isPortable) return true
            val exe = currentExeFile() ?: return true
            val dir = exe.parentFile ?: return true
            if (File(dir, ".portable").exists()) return true
            val path = dir.absolutePath.lowercase()
            val isStandardMsi = path.contains("\\appdata\\local\\") || path.contains("\\program files")
            return !isStandardMsi
        }

    private fun currentExeFile(): File? {
        val cmd = runCatching { ProcessHandle.current().info().command().orElse(null) }.getOrNull()
            ?.takeIf { it.isNotBlank() } ?: return null
        val f = File(cmd)
        return if (f.exists() && f.name.equals("RuSmotrim.exe", ignoreCase = true)) f else null
    }

    fun launchDownloadedUpdateInstaller(
        context: Context,
        updateFile: File,
        onSeamlessDesktopExit: (() -> Unit)? = null,
    ): AppInstallLaunchResult {
        if (!updateFile.exists() || updateFile.length() <= 0L) {
            return AppInstallLaunchResult.Failed("Файл обновления не найден")
        }
        val exeFile = currentExeFile()
        val ext = updateFile.extension.lowercase()
        if (exeFile != null && (ext == "msi" || ext == "zip" || ext == "exe")) {
            return runCatching {
                launchSeamlessWindowsUpdateScript(
                    updateFile = updateFile,
                    currentExe = exeFile,
                    currentPid = ProcessHandle.current().pid(),
                )
                onSeamlessDesktopExit?.invoke()
                AppInstallLaunchResult.Launched
            }.getOrElse { err ->
                AppInstallLaunchResult.Failed(err.message ?: "Не удалось запустить обновление Windows")
            }
        }
        return try {
            if (Desktop.isDesktopSupported()) {
                val target = if (ext == "msi" || ext == "exe") updateFile else (updateFile.parentFile ?: updateFile)
                Desktop.getDesktop().open(target)
                AppInstallLaunchResult.Launched
            } else {
                AppInstallLaunchResult.Failed("Не удалось открыть проводник Windows")
            }
        } catch (t: Throwable) {
            AppInstallLaunchResult.Failed(t.message ?: "Ошибка открытия обновления")
        }
    }

    private fun launchSeamlessWindowsUpdateScript(
        updateFile: File,
        currentExe: File,
        currentPid: Long,
    ) {
        val tempDir = File(System.getProperty("java.io.tmpdir")).apply { mkdirs() }
        val scriptFile = File(tempDir, "rusmotrim_seamless_update_${System.currentTimeMillis()}.ps1")
        val ext = updateFile.extension.lowercase()
        val escapedUpdate = updateFile.absolutePath.replace("'", "''")
        val escapedExe = currentExe.absolutePath.replace("'", "''")
        val escapedAppDir = (currentExe.parentFile?.absolutePath ?: "").replace("'", "''")
        val escapedScript = scriptFile.absolutePath.replace("'", "''")

        val body = when (ext) {
            "msi" -> """
                |${'$'}ErrorActionPreference = 'SilentlyContinue'
                |try { Wait-Process -Id $currentPid -Timeout 15 } catch {}
                |Start-Sleep -Milliseconds 600
                |Start-Process -FilePath 'msiexec.exe' -ArgumentList '/i "$escapedUpdate" /passive /norestart' -Wait
                |Start-Sleep -Milliseconds 500
                |if (Test-Path '$escapedExe') { Start-Process -FilePath '$escapedExe' }
                |Remove-Item -Path '$escapedScript' -Force -ErrorAction SilentlyContinue
            """.trimMargin()
            "zip" -> """
                |${'$'}ErrorActionPreference = 'SilentlyContinue'
                |try { Wait-Process -Id $currentPid -Timeout 15 } catch {}
                |Start-Sleep -Milliseconds 700
                |${'$'}stage = Join-Path ${'$'}env:TEMP ('rusmotrim_upd_' + [guid]::NewGuid().ToString('N'))
                |New-Item -ItemType Directory -Force -Path ${'$'}stage | Out-Null
                |Expand-Archive -Path '$escapedUpdate' -DestinationPath ${'$'}stage -Force
                |${'$'}src = if (Test-Path (Join-Path ${'$'}stage 'RuSmotrim\RuSmotrim.exe')) { Join-Path ${'$'}stage 'RuSmotrim' } else { ${'$'}stage }
                |if (Test-Path (Join-Path ${'$'}src 'RuSmotrim.exe')) {
                |    Get-ChildItem -Path '$escapedAppDir' -Force -ErrorAction SilentlyContinue | Where-Object { ${'$'}_.Name -ne 'data' -and ${'$'}_.Name -ne '.portable' } | Remove-Item -Recurse -Force -ErrorAction SilentlyContinue
                |    Copy-Item -Path (Join-Path ${'$'}src '*') -Destination '$escapedAppDir' -Recurse -Force
                |}
                |Remove-Item -Path ${'$'}stage -Recurse -Force -ErrorAction SilentlyContinue
                |Start-Sleep -Milliseconds 400
                |if (Test-Path '$escapedExe') { Start-Process -FilePath '$escapedExe' }
                |Remove-Item -Path '$escapedScript' -Force -ErrorAction SilentlyContinue
            """.trimMargin()
            else -> """
                |${'$'}ErrorActionPreference = 'SilentlyContinue'
                |try { Wait-Process -Id $currentPid -Timeout 15 } catch {}
                |Start-Sleep -Milliseconds 600
                |Start-Process -FilePath '$escapedUpdate' -Wait
                |if (Test-Path '$escapedExe') { Start-Process -FilePath '$escapedExe' }
                |Remove-Item -Path '$escapedScript' -Force -ErrorAction SilentlyContinue
            """.trimMargin()
        }

        val bom = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())
        scriptFile.writeBytes(bom + body.toByteArray(Charsets.UTF_8))

        ProcessBuilder(
            "powershell.exe",
            "-NoProfile",
            "-ExecutionPolicy", "Bypass",
            "-WindowStyle", "Hidden",
            "-File", scriptFile.absolutePath,
        ).start()
    }
}
