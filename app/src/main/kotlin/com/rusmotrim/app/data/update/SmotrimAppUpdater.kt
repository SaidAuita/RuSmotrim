package com.rusmotrim.app.data.update

import android.content.Context
import com.rusmotrim.app.BuildConfig
import com.rusmotrim.app.data.download.PlatformStorageBridge
import com.rusmotrim.app.data.model.AppInstallLaunchResult
import com.rusmotrim.app.data.model.AppUpdateSourceMode
import com.rusmotrim.app.data.model.SmotrimAppUpdateState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

internal data class RemoteReleaseCandidate(
    val tagName: String,
    val assetName: String,
    val downloadUrl: String,
    val sizeBytes: Long,
    val releaseNotes: String,
    val sourceLabel: String,
)

/**
 * Dual-source self-updater for RuSmotrim (analogous to RuBooks & RuCinema):
 * 1) GitHub Releases (`SaidAuita/RuSmotrim`)
 * 2) Hugging Face Dataset mirror (`SaidAuitaKlg/RuSmotrim-Releases/app/app_manifest.json`)
 *
 * Supports Android / Android TV (`.apk` via FileProvider) and Windows 11 (`Win11-Portable.zip` / `.msi`).
 */
class SmotrimAppUpdater(
    private val context: Context,
) {
    private val json = Json { ignoreUnknownKeys = true }

    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun checkForUpdate(
        sourceMode: AppUpdateSourceMode,
        currentVersion: String = BuildConfig.VERSION_NAME,
    ): SmotrimAppUpdateState = withContext(Dispatchers.IO) {
        val isWin = PlatformStorageBridge.isWindowsDesktop
        val preferWinPortable = PlatformStorageBridge.isWindowsPortableInstall

        val (primary, secondary, errors) = coroutineScope {
            when (sourceMode) {
                AppUpdateSourceMode.GITHUB_ONLY -> {
                    val gh = runCatching { fetchFromGitHub(isWin, preferWinPortable) }
                    Triple(gh.getOrNull(), null, listOfNotNull(gh.exceptionOrNull()?.message?.let { "GitHub: $it" }))
                }
                AppUpdateSourceMode.HUGGING_FACE_ONLY -> {
                    val hf = runCatching { fetchFromHuggingFace(isWin, preferWinPortable) }
                    Triple(hf.getOrNull(), null, listOfNotNull(hf.exceptionOrNull()?.message?.let { "Hugging Face: $it" }))
                }
                AppUpdateSourceMode.AUTO -> {
                    val ghDeferred = async { runCatching { fetchFromGitHub(isWin, preferWinPortable) } }
                    val hfDeferred = async { runCatching { fetchFromHuggingFace(isWin, preferWinPortable) } }
                    val ghRes = ghDeferred.await()
                    val hfRes = hfDeferred.await()
                    val ghCand = ghRes.getOrNull()
                    val hfCand = hfRes.getOrNull()

                    val errs = buildList {
                        ghRes.exceptionOrNull()?.message?.let { add("GitHub: $it") }
                        hfRes.exceptionOrNull()?.message?.let { add("Hugging Face: $it") }
                    }

                    when {
                        ghCand != null && hfCand != null -> {
                            // Pick whichever source has the higher version; when equal, GitHub is primary and HF is fallback mirror
                            if (isRemoteVersionNewer(ghCand.tagName, hfCand.tagName)) {
                                Triple(hfCand, ghCand, errs)
                            } else {
                                Triple(ghCand, hfCand, errs)
                            }
                        }
                        ghCand != null -> Triple(ghCand, null, errs)
                        hfCand != null -> Triple(hfCand, null, errs)
                        else -> Triple(null, null, errs)
                    }
                }
            }
        }

        if (primary == null) {
            return@withContext if (errors.isNotEmpty()) {
                SmotrimAppUpdateState(
                    errorMessage = "Не удалось проверить обновления (${errors.joinToString("; ")})",
                )
            } else {
                SmotrimAppUpdateState(
                    hasUpdate = false,
                    statusMessage = "Установлена актуальная версия RuSmotrim v$currentVersion",
                )
            }
        }

        val hasNewer = primary.downloadUrl.isNotBlank() && isRemoteVersionNewer(currentVersion, primary.tagName)
        val fallbackUrl = secondary
            ?.takeIf { !isRemoteVersionNewer(it.tagName, primary.tagName) && it.downloadUrl != primary.downloadUrl }
            ?.downloadUrl
            .orEmpty()

        val cachedFile = resolveCachedUpdateFile(primary.assetName, primary.sizeBytes)

        SmotrimAppUpdateState(
            hasUpdate = hasNewer,
            latestTag = primary.tagName,
            latestAssetName = primary.assetName,
            latestDownloadUrl = primary.downloadUrl,
            fallbackDownloadUrl = fallbackUrl,
            latestSizeBytes = primary.sizeBytes,
            sourceLabel = if (fallbackUrl.isNotBlank()) "${primary.sourceLabel} + резерв ${secondary?.sourceLabel}" else primary.sourceLabel,
            releaseNotes = primary.releaseNotes,
            downloadedFilePath = if (hasNewer) cachedFile?.absolutePath else null,
            statusMessage = if (hasNewer) {
                "Доступно обновление RuSmotrim ${primary.tagName} (${primary.sourceLabel})"
            } else {
                "Установлена актуальная версия RuSmotrim v$currentVersion (проверено: ${primary.sourceLabel})"
            },
        )
    }

    suspend fun downloadUpdate(
        state: SmotrimAppUpdateState,
        onProgress: (progress: Float, speedBytesPerSec: Long) -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            require(state.latestDownloadUrl.isNotBlank()) { "Ссылка на обновление пуста" }
            val updatesDir = File(context.cacheDir, "apk_updates").apply { mkdirs() }
            val safeName = sanitizeAssetFileName(
                state.latestAssetName,
                isWin = PlatformStorageBridge.isWindowsDesktop,
            )
            updatesDir.listFiles()?.forEach { f ->
                if (f.name != safeName) runCatching { f.delete() }
            }
            val destFile = File(updatesDir, safeName)
            if (destFile.exists() && state.latestSizeBytes > 0L && destFile.length() == state.latestSizeBytes) {
                onProgress(1f, 0L)
                return@runCatching destFile
            }

            val urlsToTry = buildList {
                add(state.latestDownloadUrl)
                if (state.fallbackDownloadUrl.isNotBlank()) add(state.fallbackDownloadUrl)
            }

            var lastError: Throwable? = null
            for (url in urlsToTry) {
                val attempt = runCatching {
                    downloadFromUrlToFile(
                        url = url,
                        destFile = destFile,
                        expectedSize = state.latestSizeBytes,
                        onProgress = onProgress,
                    )
                }
                if (attempt.isSuccess) return@runCatching destFile
                lastError = attempt.exceptionOrNull()
            }
            throw (lastError ?: IllegalStateException("Не удалось скачать обновление"))
        }
    }

    fun launchInstaller(
        updateFile: File,
        onSeamlessDesktopExit: (() -> Unit)? = null,
    ): AppInstallLaunchResult =
        PlatformStorageBridge.launchDownloadedUpdateInstaller(
            context = context,
            updateFile = updateFile,
            onSeamlessDesktopExit = onSeamlessDesktopExit,
        )

    private fun resolveCachedUpdateFile(assetName: String, expectedSize: Long): File? {
        if (assetName.isBlank() || expectedSize <= 0L) return null
        val safeName = sanitizeAssetFileName(assetName, PlatformStorageBridge.isWindowsDesktop)
        val file = File(File(context.cacheDir, "apk_updates"), safeName)
        return file.takeIf { it.isFile && it.length() == expectedSize }
    }

    private fun downloadFromUrlToFile(
        url: String,
        destFile: File,
        expectedSize: Long,
        onProgress: (Float, Long) -> Unit,
    ) {
        val tmpFile = File(destFile.parentFile, "${destFile.name}.dl.tmp")
        if (tmpFile.exists()) tmpFile.delete()

        val req = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .build()

        http.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            val body = resp.body ?: error("Пустой ответ сервера")
            val total = body.contentLength().takeIf { it > 0L } ?: expectedSize.coerceAtLeast(1L)
            val buf = ByteArray(64 * 1024)
            var downloaded = 0L
            var lastReportMs = System.currentTimeMillis()
            var lastBytes = 0L
            var speed = 0L

            FileOutputStream(tmpFile).use { out ->
                body.byteStream().use { inp ->
                    while (true) {
                        val n = inp.read(buf)
                        if (n <= 0) break
                        out.write(buf, 0, n)
                        downloaded += n
                        val now = System.currentTimeMillis()
                        val dt = now - lastReportMs
                        if (dt >= 300L || downloaded >= total) {
                            speed = if (dt > 0L) ((downloaded - lastBytes) * 1000L) / dt else speed
                            lastReportMs = now
                            lastBytes = downloaded
                            onProgress((downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f), speed)
                        }
                    }
                }
            }
            if (downloaded < 512L * 1024L) {
                tmpFile.delete()
                error("Скачанный файл обновления повреждён ($downloaded байт)")
            }
            if (destFile.exists()) destFile.delete()
            if (!tmpFile.renameTo(destFile)) {
                tmpFile.copyTo(destFile, overwrite = true)
                tmpFile.delete()
            }
            onProgress(1f, speed)
        }
    }

    private fun fetchFromGitHub(
        isWindowsDesktop: Boolean,
        preferWindowsPortable: Boolean,
    ): RemoteReleaseCandidate? {
        val latestObj = runCatching { fetchText(GITHUB_LATEST_RELEASE_URL, acceptGitHubJson = true) }
            .getOrNull()
            ?.let { runCatching { json.parseToJsonElement(it).jsonObject }.getOrNull() }
            ?.let { parseGitHubReleaseObject(it, isWindowsDesktop, preferWindowsPortable) }
        if (latestObj != null) return latestObj

        val listText = fetchText(GITHUB_RELEASES_LIST_URL, acceptGitHubJson = true)
        val arr = json.parseToJsonElement(listText).jsonArray
        return arr.asSequence()
            .mapNotNull { runCatching { it.jsonObject }.getOrNull() }
            .filter { obj ->
                val draft = obj["draft"]?.jsonPrimitive?.booleanOrNull == true
                val pre = obj["prerelease"]?.jsonPrimitive?.booleanOrNull == true
                !draft && !pre
            }
            .mapNotNull { parseGitHubReleaseObject(it, isWindowsDesktop, preferWindowsPortable) }
            .maxWithOrNull { a, b -> compareVersionStrings(a.tagName, b.tagName) }
    }

    private fun fetchFromHuggingFace(
        isWindowsDesktop: Boolean,
        preferWindowsPortable: Boolean,
    ): RemoteReleaseCandidate? {
        val req = Request.Builder()
            .url(HF_APP_MANIFEST_URL)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "application/json")
            .header("Cache-Control", "no-cache")
            .build()
        http.newCall(req).execute().use { resp ->
            if (resp.code == 404) return null
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            val text = resp.body?.string().orEmpty()
            val obj = json.parseToJsonElement(text).jsonObject
            return parseHuggingFaceManifestObject(obj, isWindowsDesktop, preferWindowsPortable)
        }
    }

    private fun fetchText(url: String, acceptGitHubJson: Boolean = false): String {
        val builder = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Cache-Control", "no-cache")
        if (acceptGitHubJson) {
            builder.header("Accept", "application/vnd.github+json")
        }
        http.newCall(builder.build()).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            return resp.body?.string().orEmpty()
        }
    }

    companion object {
        const val GITHUB_REPO_SLUG = "SaidAuita/RuSmotrim"
        const val HF_DATASET_REPO_ID = "SaidAuitaKlg/RuSmotrim-Releases"

        private const val USER_AGENT = "RuSmotrim-Updater"
        private const val GITHUB_LATEST_RELEASE_URL =
            "https://api.github.com/repos/$GITHUB_REPO_SLUG/releases/latest"
        private const val GITHUB_RELEASES_LIST_URL =
            "https://api.github.com/repos/$GITHUB_REPO_SLUG/releases?per_page=10"

        const val HF_DATASET_BASE_URL =
            "https://huggingface.co/datasets/$HF_DATASET_REPO_ID/resolve/main"
        const val HF_APP_MANIFEST_URL = "$HF_DATASET_BASE_URL/app/app_manifest.json"

        internal fun sanitizeAssetFileName(name: String, isWin: Boolean): String {
            val clean = name.trim().replace(Regex("[^A-Za-z0-9._-]"), "_")
            if (clean.isNotBlank()) return clean
            return if (isWin) "RuSmotrim-Win11-Portable.zip" else "RuSmotrim-update.apk"
        }

        internal fun compareVersionStrings(a: String, b: String): Int {
            fun parts(raw: String): List<Int> =
                Regex("\\d+").findAll(raw).mapNotNull { it.value.toIntOrNull() }.toList()
            val pa = parts(a)
            val pb = parts(b)
            val maxLen = maxOf(pa.size, pb.size)
            for (i in 0 until maxLen) {
                val va = pa.getOrElse(i) { 0 }
                val vb = pb.getOrElse(i) { 0 }
                if (va != vb) return va.compareTo(vb)
            }
            return 0
        }

        internal fun isRemoteVersionNewer(currentVersion: String, remoteTag: String): Boolean {
            if (remoteTag.isBlank()) return false
            val remDigits = Regex("\\d+").findAll(remoteTag).count()
            if (remDigits == 0) return false
            return compareVersionStrings(remoteTag, currentVersion) > 0
        }

        internal fun parseGitHubReleaseObject(
            obj: JsonObject,
            isWindowsDesktop: Boolean,
            preferWindowsPortable: Boolean,
        ): RemoteReleaseCandidate? {
            val tag = obj["tag_name"]?.jsonPrimitive?.contentOrNull.orEmpty().trim()
            if (tag.isEmpty()) return null
            val assets = obj["assets"]?.jsonArray ?: return null
            val assetObjs = assets.mapNotNull { runCatching { it.jsonObject }.getOrNull() }

            val chosen = if (!isWindowsDesktop) {
                assetObjs.firstOrNull { a ->
                    a["name"]?.jsonPrimitive?.contentOrNull.orEmpty().endsWith(".apk", ignoreCase = true)
                }
            } else {
                val zipAsset = assetObjs.firstOrNull { a ->
                    val n = a["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    n.contains("win", ignoreCase = true) && n.endsWith(".zip", ignoreCase = true)
                }
                val msiAsset = assetObjs.firstOrNull { a ->
                    a["name"]?.jsonPrimitive?.contentOrNull.orEmpty().endsWith(".msi", ignoreCase = true)
                }
                val exeAsset = assetObjs.firstOrNull { a ->
                    a["name"]?.jsonPrimitive?.contentOrNull.orEmpty().endsWith(".exe", ignoreCase = true)
                }
                if (preferWindowsPortable) {
                    zipAsset ?: msiAsset ?: exeAsset
                } else {
                    msiAsset ?: exeAsset ?: zipAsset
                }
            } ?: return null

            val url = chosen["browser_download_url"]?.jsonPrimitive?.contentOrNull.orEmpty().trim()
            if (url.isEmpty()) return null
            val name = chosen["name"]?.jsonPrimitive?.contentOrNull.orEmpty().trim()
            val size = chosen["size"]?.jsonPrimitive?.longOrNull ?: 0L
            val notes = obj["body"]?.jsonPrimitive?.contentOrNull.orEmpty().trim()

            return RemoteReleaseCandidate(
                tagName = tag,
                assetName = name,
                downloadUrl = url,
                sizeBytes = size,
                releaseNotes = notes,
                sourceLabel = "GitHub",
            )
        }

        internal fun parseHuggingFaceManifestObject(
            obj: JsonObject,
            isWindowsDesktop: Boolean,
            preferWindowsPortable: Boolean,
        ): RemoteReleaseCandidate? {
            val tag = obj["tag_name"]?.jsonPrimitive?.contentOrNull.orEmpty().trim()
            if (tag.isEmpty()) return null
            val notes = obj["release_notes"]?.jsonPrimitive?.contentOrNull.orEmpty().trim()

            if (!isWindowsDesktop) {
                val apkName = obj["apk_name"]?.jsonPrimitive?.contentOrNull.orEmpty().trim()
                val size = obj["size_bytes"]?.jsonPrimitive?.longOrNull ?: 0L
                val url = obj["download_url"]?.jsonPrimitive?.contentOrNull?.trim()
                    ?.takeIf { it.isNotBlank() }
                    ?: if (apkName.isNotBlank()) "$HF_DATASET_BASE_URL/app/$apkName" else ""
                if (url.isEmpty()) return null
                return RemoteReleaseCandidate(
                    tagName = tag,
                    assetName = apkName.ifBlank { "RuSmotrim-$tag.apk" },
                    downloadUrl = url,
                    sizeBytes = size,
                    releaseNotes = notes,
                    sourceLabel = "Hugging Face",
                )
            } else {
                val portName = obj["win_portable_name"]?.jsonPrimitive?.contentOrNull.orEmpty().trim()
                val portSize = obj["win_portable_size_bytes"]?.jsonPrimitive?.longOrNull ?: 0L
                val portUrl = obj["win_portable_url"]?.jsonPrimitive?.contentOrNull?.trim()
                    ?.takeIf { it.isNotBlank() }
                    ?: if (portName.isNotBlank()) "$HF_DATASET_BASE_URL/app/$portName" else ""

                val msiName = obj["win_msi_name"]?.jsonPrimitive?.contentOrNull.orEmpty().trim()
                val msiSize = obj["win_msi_size_bytes"]?.jsonPrimitive?.longOrNull ?: 0L
                val msiUrl = obj["win_msi_url"]?.jsonPrimitive?.contentOrNull?.trim()
                    ?.takeIf { it.isNotBlank() }
                    ?: if (msiName.isNotBlank()) "$HF_DATASET_BASE_URL/app/$msiName" else ""

                val usePortable = preferWindowsPortable || msiUrl.isEmpty()
                val finalUrl = if (usePortable) portUrl.ifBlank { msiUrl } else msiUrl.ifBlank { portUrl }
                if (finalUrl.isEmpty()) return null
                val finalName = if (usePortable && portUrl.isNotBlank()) portName else msiName.ifBlank { portName }
                val finalSize = if (usePortable && portUrl.isNotBlank()) portSize else if (msiSize > 0L) msiSize else portSize

                return RemoteReleaseCandidate(
                    tagName = tag,
                    assetName = finalName.ifBlank { "RuSmotrim-$tag-Win11-Portable.zip" },
                    downloadUrl = finalUrl,
                    sizeBytes = finalSize,
                    releaseNotes = notes,
                    sourceLabel = "Hugging Face",
                )
            }
        }
    }
}
