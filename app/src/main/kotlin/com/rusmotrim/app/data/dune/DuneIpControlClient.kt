package com.rusmotrim.app.data.dune

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

@Serializable
data class DunePlayerProfile(
    val id: String,
    val name: String,
    val host: String,
    val port: Int = 80,
    val autoWakeFromStandby: Boolean = true,
    val enabled: Boolean = true,
) {
    fun cleanHost(): String = host.trim().removePrefix("http://").removePrefix("https://").trimEnd('/')
}

enum class DuneIrKey(val hexCode: String) {
    UP("EA15BF00"),
    DOWN("E916BF00"),
    LEFT("E817BF00"),
    RIGHT("E718BF00"),
    ENTER("EB14BF00"),
    RETURN("FB04BF00"),
    POPUP_MENU("F807BF00"),
    TOP_MENU("AE51BF00"),
    INFO("AF50BF00"),
    PLAY_PAUSE("E51ABF00"),
    STOP("E619BF00"),
    CHAPTER_PREV("B34CBF00"),
    CHAPTER_NEXT("B44BBF00"),
    AUDIO_CYCLE("BB44BF00"),
    SUBTITLE_CYCLE("AB54BF00"),
    MUTE_TOGGLE("B946BF00"),
    VOLUME_UP("AD52BF00"),
    VOLUME_DOWN("AC53BF00"),
    STANDBY("E31CBF00"),
    COLOR_A_RED("EF10BF00"),
    COLOR_B_GREEN("EE11BF00"),
    COLOR_C_YELLOW("ED12BF00"),
    COLOR_D_BLUE("EC13BF00"),
}

data class DuneStatus(
    val isOnline: Boolean,
    val productName: String = "",
    val playerState: String = "",
    val playbackState: String = "",
    val playbackUrl: String = "",
    val positionSec: Int = 0,
    val durationSec: Int = 0,
    val volume: Int = 0,
    val isMuted: Boolean = false,
)

class DuneIpControlClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .build(),
) {
    private fun baseUrl(profile: DunePlayerProfile): String =
        "http://${profile.cleanHost()}:${profile.port}/cgi-bin/do"

    private fun parseParamLines(raw: String): Map<String, String> {
        val map = mutableMapOf<String, String>()
        raw.lineSequence().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.startsWith("<param ")) {
                val name = Regex("""name="([^"]+)"""").find(trimmed)?.groupValues?.getOrNull(1)
                val value = Regex("""value="([^"]*)"""").find(trimmed)?.groupValues?.getOrNull(1)
                if (!name.isNullOrBlank() && value != null) {
                    map[name] = value
                }
            }
        }
        return map
    }

    suspend fun getStatus(profile: DunePlayerProfile): DuneStatus = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder().url("${baseUrl(profile)}?cmd=status").get().build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use DuneStatus(isOnline = false)
                val p = parseParamLines(resp.body.string())
                DuneStatus(
                    isOnline = true,
                    productName = p["product_name"].orEmpty().ifBlank { p["product_id"].orEmpty() },
                    playerState = p["player_state"].orEmpty(),
                    playbackState = p["playback_state"].orEmpty(),
                    playbackUrl = p["playback_url"].orEmpty(),
                    positionSec = p["playback_position"]?.toIntOrNull() ?: 0,
                    durationSec = p["playback_duration"]?.toIntOrNull() ?: 0,
                    volume = p["playback_volume"]?.toIntOrNull() ?: 0,
                    isMuted = p["playback_mute"] == "1",
                )
            }
        }.getOrDefault(DuneStatus(isOnline = false))
    }

    suspend fun launchMediaUrl(
        profile: DunePlayerProfile,
        mediaUrl: String,
        caption: String = "",
        startPositionSec: Int = 0,
    ): Result<DuneStatus> = withContext(Dispatchers.IO) {
        runCatching {
            val statusBefore = getStatus(profile)
            if (!statusBefore.isOnline) {
                error("Приставка Dune HD (${profile.cleanHost()}) не отвечает в сети")
            }
            if (profile.autoWakeFromStandby && statusBefore.playerState.equals("standby", ignoreCase = true)) {
                sendCommand(profile, "cmd=main_screen")
                delay(1200L)
            }
            val encodedUrl = URLEncoder.encode(mediaUrl, "UTF-8")
            val query = buildString {
                append("cmd=launch_media_url&media_url=").append(encodedUrl)
                if (startPositionSec > 3) {
                    append("&position=").append(startPositionSec)
                }
                if (caption.isNotBlank()) {
                    append("&caption=").append(URLEncoder.encode(caption, "UTF-8"))
                }
            }
            sendCommand(profile, query)
            delay(500L)
            getStatus(profile)
        }
    }

    suspend fun sendIrKey(profile: DunePlayerProfile, key: DuneIrKey): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                sendCommand(profile, "cmd=ir_code&ir_code=${key.hexCode}")
                Unit
            }
        }

    suspend fun seekToSecond(profile: DunePlayerProfile, positionSec: Int): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                sendCommand(profile, "cmd=set_playback_state&position=${positionSec.coerceAtLeast(0)}")
                Unit
            }
        }

    suspend fun togglePauseOrResume(profile: DunePlayerProfile, currentSpeed: Int = 256): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val nextSpeed = if (currentSpeed == 0) 256 else 0
                sendCommand(profile, "cmd=set_playback_state&speed=$nextSpeed")
                Unit
            }
        }

    suspend fun stopPlayback(profile: DunePlayerProfile): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                sendCommand(profile, "cmd=main_screen")
                Unit
            }
        }

    suspend fun setVolume(profile: DunePlayerProfile, percent: Int): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                sendCommand(profile, "cmd=set_playback_state&volume=${percent.coerceIn(0, 100)}")
                Unit
            }
        }

    suspend fun setMute(profile: DunePlayerProfile, muted: Boolean): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                sendCommand(profile, "cmd=set_playback_state&mute=${if (muted) 1 else 0}")
                Unit
            }
        }

    suspend fun sendToStandby(profile: DunePlayerProfile): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                sendCommand(profile, "cmd=standby")
                Unit
            }
        }

    private fun sendCommand(profile: DunePlayerProfile, query: String): String {
        val req = Request.Builder().url("${baseUrl(profile)}?$query").get().build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code} от Dune HD")
            return resp.body.string()
        }
    }

    suspend fun discoverInLocalSubnet(): List<DunePlayerProfile> = withContext(Dispatchers.IO) {
        val prefixes = mutableSetOf<String>()
        runCatching {
            val ifaces = NetworkInterface.getNetworkInterfaces()
            while (ifaces.hasMoreElements()) {
                val iface = ifaces.nextElement()
                if (!iface.isUp || iface.isLoopback) continue
                val addrs = iface.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val ip = addr.hostAddress.orEmpty()
                        val parts = ip.split('.')
                        if (parts.size == 4 && (parts[0] == "192" || parts[0] == "10" || parts[0] == "172")) {
                            prefixes.add("${parts[0]}.${parts[1]}.${parts[2]}")
                        }
                    }
                }
            }
        }
        if (prefixes.isEmpty()) return@withContext emptyList()

        val sem = Semaphore(32)
        val found = mutableListOf<DunePlayerProfile>()
        coroutineScope {
            val jobs = prefixes.flatMap { prefix ->
                (1..254).map { hostNum ->
                    async {
                        sem.withPermit {
                            val ip = "$prefix.$hostNum"
                            val tcpOpen = runCatching {
                                Socket().use { s ->
                                    s.connect(InetSocketAddress(ip, 80), 220)
                                    true
                                }
                            }.getOrDefault(false)
                            if (!tcpOpen) return@withPermit null
                            val prof = DunePlayerProfile(id = "dune_$ip", name = "Dune HD ($ip)", host = ip)
                            val st = getStatus(prof)
                            if (st.isOnline && (st.playerState.isNotBlank() || st.productName.isNotBlank())) {
                                val title = st.productName.ifBlank { "Dune HD" }
                                prof.copy(name = "$title ($ip)")
                            } else {
                                null
                            }
                        }
                    }
                }
            }
            found.addAll(jobs.awaitAll().filterNotNull())
        }
        found
    }
}
