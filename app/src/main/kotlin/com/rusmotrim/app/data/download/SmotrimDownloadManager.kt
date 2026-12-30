package com.rusmotrim.app.data.download

import android.content.Context
import com.rusmotrim.app.data.api.SmotrimPlatformRepository
import com.rusmotrim.app.data.diagnostics.AppDebugLog
import com.rusmotrim.app.data.library.SmotrimUserDatabase
import com.rusmotrim.app.data.model.LocalDownloadRecord
import com.rusmotrim.app.data.model.LocalDownloadStatus
import com.rusmotrim.app.data.model.SmotrimDirectMediaLink
import com.rusmotrim.app.data.model.SmotrimVodStreams
import com.rusmotrim.app.data.settings.SmotrimSettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.RandomAccessFile
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Resumable HTTP Range download manager for saving Smotrim TV shows, movies, series episodes,
 * news plots, and downloadable audio programs to local storage (Phone, Android TV USB/Storage, Windows 11 disk).
 */
class SmotrimDownloadManager(
    private val context: Context,
    private val apiRepository: SmotrimPlatformRepository,
    private val userDatabase: SmotrimUserDatabase,
    private val settingsRepository: SmotrimSettingsRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val concurrencyLimiter = Semaphore(2)
    private val activeJobs = ConcurrentHashMap<String, Job>()

    private val downloadHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val _liveOverlayFlow = MutableStateFlow<Map<String, LocalDownloadRecord>>(emptyMap())
    val liveOverlayFlow: StateFlow<Map<String, LocalDownloadRecord>> = _liveOverlayFlow.asStateFlow()

    init {
        scope.launch {
            // Convert any interrupted DOWNLOADING/QUEUED records from previous app session into PAUSED
            for (rec in userDatabase.downloadsFlow.value) {
                if (rec.status == LocalDownloadStatus.DOWNLOADING || rec.status == LocalDownloadStatus.QUEUED) {
                    userDatabase.upsertDownloadSync(rec.copy(status = LocalDownloadStatus.PAUSED, speedBytesPerSec = 0L))
                }
            }
        }
    }

    fun sanitizeFileName(raw: String, maxLen: Int = 96): String {
        val cleaned = raw
            .replace(Regex("""[\\/:*?"<>|\u0000-\u001F]"""), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .trimEnd('.', ' ')
        return (if (cleaned.length > maxLen) cleaned.take(maxLen).trimEnd('.', ' ') else cleaned)
            .ifBlank { "Smotrim_Media" }
    }

    fun enqueueDownload(
        vod: SmotrimVodStreams,
        chosenLink: SmotrimDirectMediaLink,
        customEpisodeTitle: String = "",
        customImageUrl: String? = null,
    ): LocalDownloadRecord {
        val settings = settingsRepository.getSnapshot()
        val isAudio = chosenLink.isAudio || vod.isAudioOnly
        val ext = if (isAudio) "mp3" else "mp4"
        val qualityTag = if (isAudio) "MP3" else chosenLink.name.ifBlank { "${chosenLink.quality}p" }
        val downloadId = if (isAudio) "audio:${vod.publicId}" else "video:${vod.publicId}:${chosenLink.quality}"

        val existing = userDatabase.downloadsFlow.value.firstOrNull { it.downloadId == downloadId }
        if (existing != null && existing.status == LocalDownloadStatus.COMPLETED &&
            (File(existing.filePath).isFile || existing.safUriString.isNotBlank())
        ) {
            return existing
        }

        val brandTitle = vod.brandTitle.trim()
        val epTitle = customEpisodeTitle.ifBlank { vod.episodeTitle.ifBlank { vod.displayTitle } }.trim()
        val subFolder = if (settings.organizeDownloadsByBrandFolder && brandTitle.isNotBlank()) {
            sanitizeFileName(brandTitle, maxLen = 72)
        } else {
            null
        }
        val baseTitle = when {
            subFolder != null && epTitle.isNotBlank() -> sanitizeFileName(epTitle, maxLen = 96)
            brandTitle.isNotBlank() && epTitle.isNotBlank() && !epTitle.startsWith(brandTitle, true) ->
                sanitizeFileName("$brandTitle - $epTitle", maxLen = 104)
            else -> sanitizeFileName(epTitle.ifBlank { brandTitle }, maxLen = 104)
        }
        val fileName = "$baseTitle [$qualityTag].$ext"

        val useSafStaging = settings.customDownloadTreeUri.isNotBlank()
        val targetFile = if (useSafStaging) {
            val stagingDir = File(context.cacheDir, "download_staging").apply { mkdirs() }
            File(stagingDir, "${downloadId.replace(':', '_')}.$ext")
        } else {
            PlatformStorageBridge.resolveTargetFile(context, settings, subFolder, fileName)
        }

        val record = LocalDownloadRecord(
            downloadId = downloadId,
            publicId = vod.publicId,
            isAudio = isAudio,
            brandId = vod.brandId,
            brandTitle = brandTitle,
            episodeTitle = epTitle,
            qualityLabel = qualityTag,
            sourceUrl = chosenLink.url,
            filePath = targetFile.absolutePath,
            imageUrl = customImageUrl ?: vod.splashUrl ?: vod.brandPosterUrl,
            durationSec = vod.durationSec,
            downloadedBytes = existing?.downloadedBytes ?: 0L,
            totalBytes = existing?.totalBytes ?: 0L,
            status = LocalDownloadStatus.QUEUED,
            errorMessage = "",
            createdAtMs = existing?.createdAtMs ?: System.currentTimeMillis(),
            updatedAtMs = System.currentTimeMillis(),
        )
        userDatabase.upsertDownloadSync(record)
        startWorker(record, subFolder = subFolder, finalFileName = fileName)
        return record
    }

    fun pauseDownload(downloadId: String) {
        activeJobs.remove(downloadId)?.cancel()
        val cur = _liveOverlayFlow.value[downloadId]
            ?: userDatabase.downloadsFlow.value.firstOrNull { it.downloadId == downloadId }
            ?: return
        val paused = cur.copy(
            status = LocalDownloadStatus.PAUSED,
            speedBytesPerSec = 0L,
            updatedAtMs = System.currentTimeMillis(),
        )
        updateLiveOverlay(downloadId, null)
        userDatabase.upsertDownloadSync(paused)
    }

    fun resumeDownload(downloadId: String) {
        if (activeJobs[downloadId]?.isActive == true) return
        val cur = userDatabase.downloadsFlow.value.firstOrNull { it.downloadId == downloadId } ?: return
        val settings = settingsRepository.getSnapshot()
        val subFolder = if (settings.organizeDownloadsByBrandFolder && cur.brandTitle.isNotBlank()) {
            sanitizeFileName(cur.brandTitle, maxLen = 72)
        } else {
            null
        }
        val finalFileName = File(cur.filePath).name.ifBlank { "${sanitizeFileName(cur.displayTitle)}.mp4" }
        val queued = cur.copy(status = LocalDownloadStatus.QUEUED, errorMessage = "", updatedAtMs = System.currentTimeMillis())
        userDatabase.upsertDownloadSync(queued)
        startWorker(queued, subFolder = subFolder, finalFileName = finalFileName)
    }

    fun deleteDownload(downloadId: String, deleteFileFromDisk: Boolean = true) {
        activeJobs.remove(downloadId)?.cancel()
        updateLiveOverlay(downloadId, null)
        val cur = userDatabase.downloadsFlow.value.firstOrNull { it.downloadId == downloadId }
        if (cur != null && deleteFileFromDisk) {
            runCatching {
                val f = File(cur.filePath)
                val part = File("${cur.filePath}.part")
                if (f.exists()) f.delete()
                if (part.exists()) part.delete()
                PlatformStorageBridge.deleteSafUriIfPresent(context, cur.safUriString)
            }
        }
        userDatabase.deleteDownloadRecordSync(downloadId)
    }

    private fun updateLiveOverlay(downloadId: String, record: LocalDownloadRecord?) {
        val next = _liveOverlayFlow.value.toMutableMap()
        if (record == null) next.remove(downloadId) else next[downloadId] = record
        _liveOverlayFlow.value = next
    }

    private fun startWorker(
        initialRecord: LocalDownloadRecord,
        subFolder: String?,
        finalFileName: String,
    ) {
        val id = initialRecord.downloadId
        activeJobs.remove(id)?.cancel()
        val job = scope.launch {
            concurrencyLimiter.withPermit {
                executeDownload(initialRecord, subFolder, finalFileName)
            }
        }
        activeJobs[id] = job
    }

    private suspend fun refreshSignedUrlIfNeeded(record: LocalDownloadRecord): String {
        val freshRes = if (record.isAudio) {
            apiRepository.fetchAudioStreams(record.publicId)
        } else {
            apiRepository.fetchVodStreams(record.publicId)
        }
        val freshVod = freshRes.getOrNull() ?: return record.sourceUrl
        if (record.isAudio) {
            return freshVod.bestDownloadLink(preferAudioOnly = true)?.url ?: record.sourceUrl
        }
        val desiredQ = record.qualityLabel.filter(Char::isDigit).toIntOrNull() ?: 1080
        return freshVod.bestDownloadLink(preferredMaxQuality = desiredQ)?.url ?: record.sourceUrl
    }

    private suspend fun executeDownload(
        initial: LocalDownloadRecord,
        subFolder: String?,
        finalFileName: String,
    ) {
        val id = initial.downloadId
        val targetFile = File(initial.filePath)
        val partFile = File("${initial.filePath}.part")
        targetFile.parentFile?.mkdirs()

        var record = initial
        try {
            var existingBytes = if (partFile.exists()) partFile.length() else 0L
            var url = record.sourceUrl.ifBlank { refreshSignedUrlIfNeeded(record) }

            fun buildReq(targetUrl: String, offset: Long): Request = Request.Builder()
                .url(targetUrl)
                .apply {
                    SmotrimPlatformRepository.SMOTRIM_HTTP_HEADERS.forEach { (k, v) -> header(k, v) }
                    if (offset > 0L) header("Range", "bytes=$offset-")
                }
                .get()
                .build()

            var resp = downloadHttpClient.newCall(buildReq(url, existingBytes)).execute()
            if (resp.code == 403 || resp.code == 401 || resp.code == 410) {
                resp.close()
                url = refreshSignedUrlIfNeeded(record)
                resp = downloadHttpClient.newCall(buildReq(url, existingBytes)).execute()
            }
            if (resp.code == 416 && existingBytes > 0L) {
                // Range not satisfiable -> restart clean
                resp.close()
                existingBytes = 0L
                partFile.delete()
                resp = downloadHttpClient.newCall(buildReq(url, 0L)).execute()
            }

            resp.use { response ->
                if (!response.isSuccessful) {
                    error("Ошибка загрузки HTTP ${response.code}")
                }
                val isPartial = response.code == 206
                if (!isPartial && existingBytes > 0L) {
                    existingBytes = 0L
                }
                val bodyLen = response.body.contentLength().coerceAtLeast(0L)
                val totalBytes = if (bodyLen > 0L) existingBytes + bodyLen else record.totalBytes

                record = record.copy(
                    sourceUrl = url,
                    downloadedBytes = existingBytes,
                    totalBytes = totalBytes,
                    status = LocalDownloadStatus.DOWNLOADING,
                    errorMessage = "",
                    updatedAtMs = System.currentTimeMillis(),
                )
                userDatabase.upsertDownloadSync(record)
                updateLiveOverlay(id, record)

                RandomAccessFile(partFile, "rw").use { raf ->
                    if (existingBytes > 0L) {
                        raf.seek(existingBytes)
                    } else {
                        raf.setLength(0L)
                    }

                    val buf = ByteArray(64 * 1024)
                    val stream = response.body.byteStream()
                    var downloaded = existingBytes
                    var lastReportTime = System.currentTimeMillis()
                    var lastReportBytes = downloaded

                    while (kotlin.coroutines.coroutineContext.isActive) {
                        val read = stream.read(buf)
                        if (read < 0) break
                        if (read == 0) continue
                        raf.write(buf, 0, read)
                        downloaded += read

                        val now = System.currentTimeMillis()
                        val elapsed = now - lastReportTime
                        if (elapsed >= 350L) {
                            val speed = ((downloaded - lastReportBytes) * 1000L) / elapsed.coerceAtLeast(1L)
                            record = record.copy(
                                downloadedBytes = downloaded,
                                totalBytes = maxOf(totalBytes, downloaded),
                                speedBytesPerSec = speed,
                                status = LocalDownloadStatus.DOWNLOADING,
                                updatedAtMs = now,
                            )
                            updateLiveOverlay(id, record)
                            lastReportTime = now
                            lastReportBytes = downloaded
                        }
                    }

                    record = record.copy(
                        downloadedBytes = downloaded,
                        totalBytes = maxOf(totalBytes, downloaded),
                    )
                }
            }

            val settings = settingsRepository.getSnapshot()
            val safUri = if (settings.customDownloadTreeUri.isNotBlank()) {
                val mime = if (record.isAudio) "audio/mpeg" else "video/mp4"
                PlatformStorageBridge.copyCompletedTempToSafIfConfigured(
                    context = context,
                    settings = settings,
                    tempFile = partFile,
                    subFolder = subFolder,
                    fileName = finalFileName,
                    mimeType = mime,
                )
            } else {
                null
            }

            if (safUri != null) {
                partFile.delete()
                record = record.copy(
                    safUriString = safUri,
                    status = LocalDownloadStatus.COMPLETED,
                    speedBytesPerSec = 0L,
                    updatedAtMs = System.currentTimeMillis(),
                )
            } else {
                if (targetFile.exists()) targetFile.delete()
                val renamed = partFile.renameTo(targetFile)
                if (!renamed) {
                    partFile.copyTo(targetFile, overwrite = true)
                    partFile.delete()
                }
                record = record.copy(
                    filePath = targetFile.absolutePath,
                    status = LocalDownloadStatus.COMPLETED,
                    speedBytesPerSec = 0L,
                    updatedAtMs = System.currentTimeMillis(),
                )
            }

            updateLiveOverlay(id, null)
            userDatabase.upsertDownloadSync(record)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            AppDebugLog.e("Download", "Failed download $id: ${t.message}", t)
            val failed = record.copy(
                status = LocalDownloadStatus.FAILED,
                speedBytesPerSec = 0L,
                errorMessage = t.message ?: "Ошибка сети",
                updatedAtMs = System.currentTimeMillis(),
            )
            updateLiveOverlay(id, null)
            userDatabase.upsertDownloadSync(failed)
        } finally {
            activeJobs.remove(id)
        }
    }
}
