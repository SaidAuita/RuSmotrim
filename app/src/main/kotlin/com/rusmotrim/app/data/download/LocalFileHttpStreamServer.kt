package com.rusmotrim.app.data.download

import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.io.RandomAccessFile
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.concurrent.thread

/**
 * Lightweight local HTTP 206 Partial Content server so saved local `.mp4` / `.mp3` files
 * can be streamed directly over Wi-Fi / Ethernet to a Dune HD media player without internet.
 */
class LocalFileHttpStreamServer {
    private val registeredFiles = ConcurrentHashMap<String, File>()

    @Volatile
    private var serverSocket: ServerSocket? = null

    @Volatile
    private var port: Int = 0

    @Synchronized
    private fun ensureStarted(): Int {
        if (serverSocket != null && serverSocket?.isClosed == false && port > 0) return port
        val sock = ServerSocket(0)
        serverSocket = sock
        port = sock.localPort
        thread(name = "RuSmotrim-LocalHttpStream", isDaemon = true) {
            while (!sock.isClosed) {
                val client = runCatching { sock.accept() }.getOrNull() ?: break
                thread(name = "RuSmotrim-HttpClient", isDaemon = true) {
                    handleClient(client)
                }
            }
        }
        return port
    }

    fun buildLanUrlForFile(file: File): String? {
        if (!file.isFile) return null
        val p = ensureStarted()
        val lanIp = detectLanIpv4() ?: "127.0.0.1"
        val token = UUID.nameUUIDFromBytes(file.absolutePath.toByteArray(Charsets.UTF_8)).toString()
        registeredFiles[token] = file
        val ext = file.extension.ifBlank { "mp4" }
        return "http://$lanIp:$p/media/$token/stream.$ext"
    }

    private fun handleClient(socket: Socket) {
        socket.use { client ->
            runCatching {
                client.soTimeout = 15_000
                val reader = BufferedReader(InputStreamReader(client.getInputStream(), Charsets.UTF_8))
                val reqLine = reader.readLine() ?: return
                val parts = reqLine.split(' ')
                if (parts.size < 2) return
                val method = parts[0].uppercase()
                val path = parts[1]

                var rangeHeader: String? = null
                while (true) {
                    val line = reader.readLine() ?: break
                    if (line.isEmpty()) break
                    if (line.startsWith("Range:", ignoreCase = true)) {
                        rangeHeader = line.substringAfter(':').trim()
                    }
                }

                val token = path.removePrefix("/media/").substringBefore('/')
                val file = registeredFiles[token]
                val out = client.getOutputStream()
                if (file == null || !file.isFile) {
                    out.write("HTTP/1.1 404 Not Found\r\nContent-Length: 0\r\n\r\n".toByteArray())
                    out.flush()
                    return
                }

                val totalLen = file.length()
                val mime = when (file.extension.lowercase()) {
                    "mp3" -> "audio/mpeg"
                    "m4a" -> "audio/mp4"
                    else -> "video/mp4"
                }

                var start = 0L
                var end = totalLen - 1L
                var isPartial = false
                if (!rangeHeader.isNullOrBlank() && rangeHeader.startsWith("bytes=", ignoreCase = true)) {
                    val spec = rangeHeader.removePrefix("bytes=").substringBefore(',')
                    val sStr = spec.substringBefore('-').trim()
                    val eStr = spec.substringAfter('-', "").trim()
                    start = sStr.toLongOrNull()?.coerceIn(0L, (totalLen - 1L).coerceAtLeast(0L)) ?: 0L
                    if (eStr.isNotEmpty()) {
                        end = eStr.toLongOrNull()?.coerceIn(start, totalLen - 1L) ?: (totalLen - 1L)
                    }
                    isPartial = true
                }
                val contentLen = (end - start + 1L).coerceAtLeast(0L)
                val headers = buildString {
                    if (isPartial) {
                        append("HTTP/1.1 206 Partial Content\r\n")
                        append("Content-Range: bytes $start-$end/$totalLen\r\n")
                    } else {
                        append("HTTP/1.1 200 OK\r\n")
                    }
                    append("Content-Type: $mime\r\n")
                    append("Accept-Ranges: bytes\r\n")
                    append("Content-Length: $contentLen\r\n")
                    append("Connection: close\r\n\r\n")
                }
                out.write(headers.toByteArray(Charsets.UTF_8))
                if (method != "HEAD" && contentLen > 0L) {
                    RandomAccessFile(file, "r").use { raf ->
                        raf.seek(start)
                        val buf = ByteArray(64 * 1024)
                        var rem = contentLen
                        while (rem > 0L) {
                            val toRead = minOf(buf.size.toLong(), rem).toInt()
                            val r = raf.read(buf, 0, toRead)
                            if (r <= 0) break
                            out.write(buf, 0, r)
                            rem -= r
                        }
                    }
                }
                out.flush()
            }
        }
    }

    private fun detectLanIpv4(): String? {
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
                        if (ip.startsWith("192.168.") || ip.startsWith("10.") || ip.startsWith("172.")) {
                            return ip
                        }
                    }
                }
            }
        }
        return null
    }
}
