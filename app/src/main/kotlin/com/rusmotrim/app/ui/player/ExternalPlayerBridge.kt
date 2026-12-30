package com.rusmotrim.app.ui.player

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.rusmotrim.app.data.model.PlayableMediaItem
import java.io.File

data class ActiveExternalPlaybackMeta(
    val item: PlayableMediaItem,
)

object ExternalPlayerBridge {
    private val VIMU_PACKAGES = listOf("net.gtvbox.videoplayer", "net.gtvbox.vimuhd")

    fun findInstalledVimuPackage(context: Context): String? {
        val pm = context.packageManager
        return VIMU_PACKAGES.firstOrNull { pkg ->
            runCatching {
                pm.getPackageInfo(pkg, 0)
                true
            }.getOrDefault(false)
        }
    }

    fun buildExternalPlayerIntent(
        context: Context,
        item: PlayableMediaItem,
        forceVimu: Boolean = false,
    ): Intent {
        val targetUrlOrPath = if (item.isLocalFile) {
            item.directMp4OrMp3Url.ifBlank { item.streamUrl }
        } else {
            // For external players (ViMu / VLC / MX), prefer direct 1080p MP4 on VOD for instant seeking, or HLS on live
            if (item.isLive) item.streamUrl else item.directMp4OrMp3Url.ifBlank { item.streamUrl }
        }

        val (uri, isContentUri) = resolvePlayableUri(context, targetUrlOrPath)
        val lower = targetUrlOrPath.lowercase()
        val mime = when {
            item.isAudio || lower.contains(".mp3") -> "audio/*"
            lower.contains(".m3u8") -> "application/vnd.apple.mpegurl"
            else -> "video/*"
        }

        val vimuPkg = findInstalledVimuPackage(context)
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime)
            if (isContentUri) {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            if ((forceVimu || vimuPkg != null) && vimuPkg != null) {
                setPackage(vimuPkg)
            }
            // ViMu, MX Player & VLC resume and title parameters
            putExtra("title", item.title)
            putExtra("forcename", item.title)
            putExtra("return_result", true)
            if (!item.isLive && item.startPositionMs > 2_000L) {
                val posMsInt = item.startPositionMs.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                putExtra("startfrom", posMsInt) // ViMu
                putExtra("position", posMsInt) // MX Player / VLC
                putExtra("from_start", false)
            }
            if (item.httpHeaders.isNotEmpty() && !isContentUri) {
                val flatHeaders = Array(item.httpHeaders.size * 2) { "" }
                var idx = 0
                for ((k, v) in item.httpHeaders) {
                    flatHeaders[idx++] = k
                    flatHeaders[idx++] = v
                }
                putExtra("headers", flatHeaders)
            }
        }
    }

    private fun resolvePlayableUri(context: Context, rawUrlOrPath: String): Pair<Uri, Boolean> {
        if (rawUrlOrPath.startsWith("http://", true) || rawUrlOrPath.startsWith("https://", true)) {
            return Uri.parse(rawUrlOrPath) to false
        }
        if (rawUrlOrPath.startsWith("content://", true)) {
            return Uri.parse(rawUrlOrPath) to true
        }
        val localFile = if (rawUrlOrPath.startsWith("file:", true)) {
            runCatching { File(Uri.parse(rawUrlOrPath).path.orEmpty()) }.getOrNull()
        } else {
            File(rawUrlOrPath)
        }
        if (localFile != null && localFile.isFile) {
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                localFile,
            )
            return contentUri to true
        }
        return Uri.parse(rawUrlOrPath) to false
    }

    fun extractReturnedPositionAndDurationMs(resultData: Intent?): Pair<Long, Long>? {
        val data = resultData ?: return null
        val pos = listOf("position", "extra_position", "current_position")
            .firstNotNullOfOrNull { key ->
                when (val v = data.extras?.get(key)) {
                    is Int -> v.toLong()
                    is Long -> v
                    else -> null
                }?.takeIf { it > 0L }
            } ?: return null

        val dur = listOf("duration", "extra_duration", "total_duration")
            .firstNotNullOfOrNull { key ->
                when (val v = data.extras?.get(key)) {
                    is Int -> v.toLong()
                    is Long -> v
                    else -> null
                }?.takeIf { it > 0L }
            } ?: 0L

        return pos to dur
    }
}
