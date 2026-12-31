package com.rusmotrim.app.desktop

import com.rusmotrim.app.data.model.PlaybackSession
import com.sun.jna.Native
import com.sun.jna.platform.win32.WinDef
import com.sun.jna.win32.StdCallLibrary
import com.sun.jna.win32.W32APIOptions
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Credentials
import okhttp3.OkHttpClient
import okhttp3.Request
import java.awt.Desktop
import java.io.File
import java.net.ServerSocket
import java.net.URI
import java.util.UUID
import java.util.concurrent.TimeUnit

private interface PotPlayerUser32 : StdCallLibrary {
    fun FindWindow(lpClassName: String?, lpWindowName: String?): WinDef.HWND?
    fun SendMessage(
        hWnd: WinDef.HWND,
        msg: Int,
        wParam: WinDef.WPARAM,
        lParam: WinDef.LPARAM,
    ): WinDef.LRESULT

    companion object {
        const val WM_USER = 0x0400
        const val POT_GET_TOTAL_TIME = 0x5002
        const val POT_GET_CURRENT_TIME = 0x5004

        val INSTANCE: PotPlayerUser32? = runCatching {
            Native.load("user32", PotPlayerUser32::class.java, W32APIOptions.DEFAULT_OPTIONS)
        }.getOrNull()
    }
}

enum class WindowsPlayerKind(val id: String, val labelRu: String) {
    POTPLAYER("potplayer", "PotPlayer"),
    VLC("vlc", "VLC"),
    MPC("mpc", "MPC-BE / MPC-HC"),
    MPV("mpv", "mpv"),
    FFPLAY("ffplay", "FFplay"),
    SYSTEM("system", "Системный Windows"),
}

data class InstalledWindowsPlayer(
    val kind: WindowsPlayerKind,
    val executable: File?,
) {
    val id: String get() = kind.id
    val displayName: String
        get() = if (executable != null) "${kind.labelRu} (${executable.name})" else kind.labelRu
}

data class LivePlayerProgress(
    val positionMs: Long,
    val durationMs: Long,
    val isRunning: Boolean,
)

class LaunchedPlayerHandle(
    val player: InstalledWindowsPlayer,
    val resolvedTarget: String,
    private val process: Process?,
    private val vlcHttpPort: Int = 0,
    private val vlcHttpPassword: String = "",
) {
    private val json = Json { ignoreUnknownKeys = true }

    fun isAlive(): Boolean = process?.isAlive ?: false

    fun stopIfRunning() {
        runCatching {
            if (process?.isAlive == true) process.destroy()
        }
    }

    fun queryProgress(): LivePlayerProgress? {
        val alive = process?.isAlive ?: false
        return when (player.kind) {
            WindowsPlayerKind.VLC -> {
                if (!alive || vlcHttpPort <= 0) return LivePlayerProgress(0L, 0L, alive)
                runCatching {
                    val req = Request.Builder()
                        .url("http://127.0.0.1:$vlcHttpPort/requests/status.json")
                        .header("Authorization", Credentials.basic("", vlcHttpPassword))
                        .build()
                    DesktopVideoPlayerLauncher.ipcHttpClient.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) return@use null
                        val obj = json.parseToJsonElement(resp.body.string()).jsonObject
                        val timeSec = obj["time"]?.jsonPrimitive?.intOrNull ?: 0
                        val lenSec = obj["length"]?.jsonPrimitive?.intOrNull ?: 0
                        LivePlayerProgress(
                            positionMs = timeSec.coerceAtLeast(0) * 1000L,
                            durationMs = lenSec.coerceAtLeast(0) * 1000L,
                            isRunning = true,
                        )
                    }
                }.getOrNull() ?: LivePlayerProgress(0L, 0L, alive)
            }
            WindowsPlayerKind.POTPLAYER -> {
                if (!alive) return LivePlayerProgress(0L, 0L, false)
                val u32 = PotPlayerUser32.INSTANCE ?: return LivePlayerProgress(0L, 0L, true)
                val hwnd = u32.FindWindow("PotPlayer64", null)
                    ?: u32.FindWindow("PotPlayer", null)
                    ?: return LivePlayerProgress(0L, 0L, true)
                val posMs = u32.SendMessage(
                    hwnd,
                    PotPlayerUser32.WM_USER,
                    WinDef.WPARAM(PotPlayerUser32.POT_GET_CURRENT_TIME.toLong()),
                    WinDef.LPARAM(0L),
                ).toLong().coerceAtLeast(0L)
                val durMs = u32.SendMessage(
                    hwnd,
                    PotPlayerUser32.WM_USER,
                    WinDef.WPARAM(PotPlayerUser32.POT_GET_TOTAL_TIME.toLong()),
                    WinDef.LPARAM(0L),
                ).toLong().coerceAtLeast(0L)
                LivePlayerProgress(posMs, durMs, true)
            }
            else -> LivePlayerProgress(0L, 0L, alive)
        }
    }
}

object DesktopVideoPlayerLauncher {
    internal val ipcHttpClient = OkHttpClient.Builder()
        .connectTimeout(700, TimeUnit.MILLISECONDS)
        .readTimeout(900, TimeUnit.MILLISECONDS)
        .build()

    fun detectInstalledPlayers(): List<InstalledWindowsPlayer> {
        val pf = System.getenv("ProgramFiles") ?: "C:\\Program Files"
        val pf86 = System.getenv("ProgramFiles(x86)") ?: "C:\\Program Files (x86)"
        val localApp = System.getenv("LOCALAPPDATA").orEmpty()

        val candidates = listOf(
            WindowsPlayerKind.POTPLAYER to listOf(
                "$pf\\DAUM\\PotPlayer\\PotPlayerMini64.exe",
                "$pf\\DAUM\\PotPlayer\\PotPlayer64.exe",
                "$pf86\\DAUM\\PotPlayer\\PotPlayerMini.exe",
                "C:\\PotPlayer\\PotPlayerMini64.exe",
            ),
            WindowsPlayerKind.VLC to listOf(
                "$pf\\VideoLAN\\VLC\\vlc.exe",
                "$pf86\\VideoLAN\\VLC\\vlc.exe",
            ),
            WindowsPlayerKind.MPC to listOf(
                "$pf\\MPC-BE x64\\mpc-be64.exe",
                "$pf\\MPC-HC\\mpc-hc64.exe",
                "$pf86\\K-Lite Codec Pack\\MPC-HC64\\mpc-hc64.exe",
            ),
            WindowsPlayerKind.MPV to listOf(
                "$pf\\mpv\\mpv.exe",
                "$localApp\\Programs\\mpv\\mpv.exe",
                "C:\\mpv\\mpv.exe",
            ),
        )

        val found = mutableListOf<InstalledWindowsPlayer>()
        for ((kind, paths) in candidates) {
            val exe = paths.map(::File).firstOrNull { it.isFile }
            if (exe != null) {
                found.add(InstalledWindowsPlayer(kind, exe))
            }
        }
        found.add(InstalledWindowsPlayer(WindowsPlayerKind.SYSTEM, null))
        return found
    }

    fun choosePlayer(preferredPlayerId: String = ""): InstalledWindowsPlayer {
        val all = detectInstalledPlayers()
        if (preferredPlayerId.isNotBlank()) {
            all.firstOrNull { it.id.equals(preferredPlayerId, ignoreCase = true) }?.let { return it }
        }
        return all.first()
    }

    fun launchDetached(
        streamUrlOrPath: String,
        title: String = "",
        preferredPlayerId: String = "",
    ): Result<LaunchedPlayerHandle> =
        launchManaged(
            streamUrlOrPath = streamUrlOrPath,
            title = title,
            startPositionMs = 0L,
            preferredPlayerId = preferredPlayerId,
        )

    fun launchSessionManaged(
        session: PlaybackSession,
        preferredPlayerId: String = "",
    ): Result<LaunchedPlayerHandle> {
        val first = session.items.getOrNull(session.initialIndex)
            ?: return Result.failure(IllegalArgumentException("Пустой плейлист"))
        if (session.items.size > 1 && first.isAudio && !first.isLive) {
            val playlistFile = runCatching {
                val dir = File(System.getProperty("java.io.tmpdir"), "rusmotrim_playlists").apply { mkdirs() }
                val m3u = File(dir, "phonoteka_${System.currentTimeMillis()}.m3u8")
                val slice = session.items.drop(session.initialIndex)
                val text = buildString {
                    appendLine("#EXTM3U")
                    slice.forEach { itItem ->
                        val dur = if (itItem.durationSec > 0) itItem.durationSec else -1
                        val cleanTitle = itItem.title.replace("\r", " ").replace("\n", " ")
                        appendLine("#EXTINF:$dur,$cleanTitle")
                        val target = if (itItem.isLocalFile) {
                            itItem.directMp4OrMp3Url.ifBlank { itItem.streamUrl }
                        } else {
                            itItem.directMp4OrMp3Url.ifBlank { itItem.streamUrl }
                        }
                        appendLine(target)
                    }
                }
                m3u.writeText(text, Charsets.UTF_8)
                m3u
            }.getOrNull()

            if (playlistFile != null && playlistFile.isFile) {
                return launchManaged(
                    streamUrlOrPath = playlistFile.absolutePath,
                    title = first.title,
                    startPositionMs = first.startPositionMs,
                    preferredPlayerId = preferredPlayerId,
                )
            }
        }

        val urlOrPath = if (first.isLocalFile || !first.isLive) {
            first.directMp4OrMp3Url.ifBlank { first.streamUrl }
        } else {
            first.streamUrl
        }
        return launchManaged(
            streamUrlOrPath = urlOrPath,
            title = first.title,
            startPositionMs = if (first.isLive) 0L else first.startPositionMs,
            preferredPlayerId = preferredPlayerId,
        )
    }

    fun launchManaged(
        streamUrlOrPath: String,
        title: String = "",
        startPositionMs: Long = 0L,
        preferredPlayerId: String = "",
    ): Result<LaunchedPlayerHandle> = runCatching {
        val player = choosePlayer(preferredPlayerId)
        val startSec = (startPositionMs / 1000L).toInt().coerceAtLeast(0)
        val exe = player.executable

        if (exe == null || player.kind == WindowsPlayerKind.SYSTEM) {
            val f = File(streamUrlOrPath)
            if (f.exists()) {
                Desktop.getDesktop().open(f)
            } else {
                Desktop.getDesktop().browse(URI(streamUrlOrPath))
            }
            return@runCatching LaunchedPlayerHandle(player, streamUrlOrPath, null)
        }

        var vlcPort = 0
        var vlcPass = ""
        val cmd = mutableListOf(exe.absolutePath)
        when (player.kind) {
            WindowsPlayerKind.POTPLAYER -> {
                cmd.add(streamUrlOrPath)
                if (startSec > 3) {
                    val h = startSec / 3600
                    val m = (startSec % 3600) / 60
                    val s = startSec % 60
                    cmd.add("/seek=${String.format("%02d:%02d:%02d", h, m, s)}")
                }
                if (title.isNotBlank()) {
                    cmd.add("/title=$title")
                }
            }
            WindowsPlayerKind.VLC -> {
                vlcPort = ServerSocket(0).use { it.localPort }
                vlcPass = UUID.randomUUID().toString().take(12)
                cmd.addAll(
                    listOf(
                        "--extraintf=http",
                        "--http-host=127.0.0.1",
                        "--http-port=$vlcPort",
                        "--http-password=$vlcPass",
                    ),
                )
                if (startSec > 3) cmd.add("--start-time=$startSec")
                if (title.isNotBlank()) cmd.add("--meta-title=$title")
                cmd.add(streamUrlOrPath)
            }
            WindowsPlayerKind.MPC -> {
                cmd.add(streamUrlOrPath)
                if (startSec > 3) cmd.addAll(listOf("/start", "${startSec * 1000L}"))
            }
            WindowsPlayerKind.MPV -> {
                if (startSec > 3) cmd.add("--start=$startSec")
                if (title.isNotBlank()) cmd.add("--force-media-title=$title")
                cmd.add("--referrer=https://smotrim.ru/")
                cmd.add(streamUrlOrPath)
            }
            else -> cmd.add(streamUrlOrPath)
        }

        val proc = ProcessBuilder(cmd).start()
        LaunchedPlayerHandle(player, streamUrlOrPath, proc, vlcPort, vlcPass)
    }
}
