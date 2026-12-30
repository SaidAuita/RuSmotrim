package com.rusmotrim.app.data.diagnostics

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object AppDebugLog {
    @Volatile
    private var logFile: File? = null

    fun init(context: Context) {
        runCatching {
            val dir = File(context.cacheDir, "debug_logs").apply { mkdirs() }
            logFile = File(dir, "rusmotrim.log")
        }
    }

    fun i(tag: String, msg: String) = append("INFO", tag, msg, null)
    fun w(tag: String, msg: String, err: Throwable? = null) = append("WARN", tag, msg, err)
    fun e(tag: String, msg: String, err: Throwable? = null) = append("ERR", tag, msg, err)

    private fun append(level: String, tag: String, msg: String, err: Throwable?) {
        val f = logFile ?: return
        runCatching {
            if (f.exists() && f.length() > 1_500_000L) {
                f.writeText("")
            }
            val ts = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(Date())
            val line = buildString {
                append("$ts [$level/$tag] $msg\n")
                if (err != null) {
                    append("  ${err::class.java.simpleName}: ${err.message}\n")
                }
            }
            f.appendText(line, Charsets.UTF_8)
        }
    }
}
