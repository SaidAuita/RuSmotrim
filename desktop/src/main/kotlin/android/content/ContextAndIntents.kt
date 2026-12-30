package android.content

import android.content.pm.PackageManager
import android.database.Cursor
import android.net.ConnectivityManager
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.PowerManager
import com.rusmotrim.app.DesktopPaths
import com.rusmotrim.app.desktop.DesktopVideoPlayerLauncher
import java.awt.Desktop
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.net.URI
import java.util.Properties

class ComponentName(val pkg: String, val cls: String) {
    constructor(context: Context, cls: Class<*>) : this(context.packageName, cls.name)
}

class IntentSender

class IntentFilter(val action: String? = null)

class Intent(
    var action: String? = null,
    var data: Uri? = null,
) {
    var type: String? = null
    var flags: Int = 0
    var targetPackage: String? = null
        private set
    private val extras = HashMap<String, Any?>()

    constructor(context: Context, cls: Class<*>) : this(cls.name, null)

    fun setDataAndType(uri: Uri?, mimeType: String?): Intent = apply {
        data = uri
        type = mimeType
    }

    fun setPackage(pkg: String?): Intent = apply {
        targetPackage = pkg
    }

    fun addFlags(moreFlags: Int): Intent = apply {
        flags = flags or moreFlags
    }

    fun putExtra(name: String, value: Any?): Intent = apply {
        extras[name] = value
    }

    fun putStringArrayListExtra(name: String, value: ArrayList<String>?): Intent = apply {
        extras[name] = value
    }

    fun getIntExtra(name: String, defaultValue: Int): Int =
        (extras[name] as? Number)?.toInt() ?: defaultValue

    fun getLongExtra(name: String, defaultValue: Long): Long =
        (extras[name] as? Number)?.toLong() ?: defaultValue

    fun getBooleanExtra(name: String, defaultValue: Boolean): Boolean =
        (extras[name] as? Boolean) ?: defaultValue

    fun getStringExtra(name: String): String? = extras[name] as? String

    fun getExtraRaw(name: String): Any? = extras[name]

    companion object {
        const val ACTION_VIEW = "android.intent.action.VIEW"
        const val ACTION_SEND = "android.intent.action.SEND"
        const val ACTION_BATTERY_CHANGED = "android.intent.action.BATTERY_CHANGED"
        const val EXTRA_STREAM = "android.intent.extra.STREAM"
        const val EXTRA_SUBJECT = "android.intent.extra.SUBJECT"
        const val EXTRA_TEXT = "android.intent.extra.TEXT"
        const val EXTRA_TITLE = "android.intent.extra.TITLE"
        const val FLAG_ACTIVITY_NEW_TASK = 0x10000000
        const val FLAG_ACTIVITY_CLEAR_TOP = 0x04000000
        const val FLAG_ACTIVITY_SINGLE_TOP = 0x20000000
        const val FLAG_GRANT_READ_URI_PERMISSION = 0x00000001
        const val FLAG_GRANT_WRITE_URI_PERMISSION = 0x00000002

        @JvmStatic
        fun createChooser(target: Intent, title: CharSequence?): Intent = target
    }
}

class ContentValues {
    private val values = LinkedHashMap<String, Any?>()

    fun putNull(key: String) { values[key] = null }
    fun put(key: String, value: String?) { values[key] = value }
    fun put(key: String, value: Int?) { values[key] = value }
    fun put(key: String, value: Long?) { values[key] = value }
    fun put(key: String, value: Double?) { values[key] = value }
    fun put(key: String, value: Float?) { values[key] = value }
    fun put(key: String, value: ByteArray?) { values[key] = value }
    fun put(key: String, value: Boolean?) { values[key] = if (value == null) null else if (value) 1 else 0 }
    fun get(key: String): Any? = values[key]
    fun entries(): Set<Map.Entry<String, Any?>> = values.entries
    fun isEmpty(): Boolean = values.isEmpty()
    fun clear() = values.clear()
}

object ContentUris {
    @JvmStatic
    fun withAppendedId(contentUri: Uri, id: Long): Uri =
        Uri.parse("${contentUri.toString().trimEnd('/')}/$id")
}

class ContentResolver {
    fun openInputStream(uri: Uri): InputStream? {
        val file = uri.toFileOrNull() ?: uri.path?.let(::File) ?: return null
        return if (file.exists() && file.isFile) FileInputStream(file) else null
    }

    fun openOutputStream(uri: Uri, mode: String = "w"): OutputStream? {
        val file = uri.toFileOrNull() ?: uri.path?.let(::File) ?: return null
        file.parentFile?.mkdirs()
        val append = mode.contains('a', ignoreCase = true)
        return FileOutputStream(file, append)
    }

    fun takePersistableUriPermission(uri: Uri, modeFlags: Int) {}

    fun insert(url: Uri, values: ContentValues?): Uri? = null
    fun update(uri: Uri, values: ContentValues?, where: String?, selectionArgs: Array<String>?): Int = 0
    fun delete(url: Uri, where: String?, selectionArgs: Array<String>?): Int = 0
    fun query(
        uri: Uri,
        projection: Array<String>?,
        selection: String?,
        selectionArgs: Array<String>?,
        sortOrder: String?,
    ): Cursor? = null
}

interface SharedPreferences {
    interface Editor {
        fun putString(key: String, value: String?): Editor
        fun putInt(key: String, value: Int): Editor
        fun putLong(key: String, value: Long): Editor
        fun putBoolean(key: String, value: Boolean): Editor
        fun remove(key: String): Editor
        fun clear(): Editor
        fun apply()
        fun commit(): Boolean
    }

    fun getString(key: String, defValue: String?): String?
    fun getInt(key: String, defValue: Int): Int
    fun getLong(key: String, defValue: Long): Long
    fun getBoolean(key: String, defValue: Boolean): Boolean
    fun contains(key: String): Boolean
    fun edit(): Editor
}

private class FileSharedPreferences(private val file: File) : SharedPreferences {
    private val lock = Any()
    private val props = Properties().apply {
        if (file.exists()) {
            runCatching { file.inputStream().use { load(it) } }
        }
    }

    override fun getString(key: String, defValue: String?): String? = synchronized(lock) {
        props.getProperty(key) ?: defValue
    }

    override fun getInt(key: String, defValue: Int): Int =
        getString(key, null)?.toIntOrNull() ?: defValue

    override fun getLong(key: String, defValue: Long): Long =
        getString(key, null)?.toLongOrNull() ?: defValue

    override fun getBoolean(key: String, defValue: Boolean): Boolean =
        getString(key, null)?.toBooleanStrictOrNull() ?: defValue

    override fun contains(key: String): Boolean = synchronized(lock) { props.containsKey(key) }

    override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
        private val updates = LinkedHashMap<String, String?>()
        private var clearAll = false

        override fun putString(key: String, value: String?): SharedPreferences.Editor = apply { updates[key] = value }
        override fun putInt(key: String, value: Int): SharedPreferences.Editor = apply { updates[key] = value.toString() }
        override fun putLong(key: String, value: Long): SharedPreferences.Editor = apply { updates[key] = value.toString() }
        override fun putBoolean(key: String, value: Boolean): SharedPreferences.Editor = apply { updates[key] = value.toString() }
        override fun remove(key: String): SharedPreferences.Editor = apply { updates[key] = null }
        override fun clear(): SharedPreferences.Editor = apply { clearAll = true }

        override fun commit(): Boolean = synchronized(lock) {
            if (clearAll) props.clear()
            for ((k, v) in updates) {
                if (v == null) props.remove(k) else props.setProperty(k, v)
            }
            runCatching {
                file.parentFile?.mkdirs()
                file.outputStream().use { props.store(it, "RuSmotrim Desktop Preferences") }
                true
            }.getOrDefault(false)
        }

        override fun apply() {
            commit()
        }
    }
}

open class Context {
    open val applicationContext: Context
        get() = this

    val packageName: String = "com.rusmotrim.app"
    val filesDir: File get() = DesktopPaths.filesDir
    val cacheDir: File get() = DesktopPaths.cacheDir
    val contentResolver: ContentResolver = ContentResolver()
    val packageManager: PackageManager = PackageManager()

    private val prefsCache = HashMap<String, SharedPreferences>()
    private val connectivityManager = ConnectivityManager()
    private val powerManager = PowerManager()
    private val wifiManager = WifiManager()
    private val notificationManager = android.app.NotificationManager()

    fun getExternalFilesDir(type: String?): File? = DesktopPaths.externalFilesDir(type)

    fun getDatabasePath(name: String): File = File(DesktopPaths.databasesDir, name)

    fun getSharedPreferences(name: String, mode: Int): SharedPreferences = synchronized(prefsCache) {
        prefsCache.getOrPut(name) {
            FileSharedPreferences(File(DesktopPaths.prefsDir, "$name.properties"))
        }
    }

    fun getSystemService(name: String): Any? = when (name) {
        CONNECTIVITY_SERVICE -> connectivityManager
        POWER_SERVICE -> powerManager
        WIFI_SERVICE -> wifiManager
        NOTIFICATION_SERVICE -> notificationManager
        else -> null
    }

    fun registerReceiver(receiver: Any?, filter: IntentFilter?): Intent? {
        if (filter?.action == Intent.ACTION_BATTERY_CHANGED) {
            return Intent(Intent.ACTION_BATTERY_CHANGED).apply {
                putExtra(BatteryManager.EXTRA_PLUGGED, BatteryManager.BATTERY_PLUGGED_AC)
                putExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_FULL)
            }
        }
        return null
    }

    fun startActivity(intent: Intent) {
        // 1. Внешний видеоплеер на Windows 11 (PotPlayer / VLC / MPC / mpv / Системный)
        val isVideoMime = intent.type?.startsWith("video/") == true ||
            intent.type.equals("application/vnd.apple.mpegurl", ignoreCase = true)
        if (isVideoMime && intent.data != null) {
            val dataUri = intent.data!!
            val targetPathOrUrl = dataUri.toFileOrNull()?.absolutePath ?: dataUri.toString()
            val title = intent.getStringExtra("title")
                ?: intent.getStringExtra(Intent.EXTRA_TITLE)
                ?: ""
            DesktopVideoPlayerLauncher.launchDetached(
                streamUrlOrPath = targetPathOrUrl,
                title = title,
                preferredPlayerId = intent.targetPackage.orEmpty(),
            ).getOrThrow()
            return
        }

        // 2. Экспорт / отправка файла (ACTION_SEND): открываем Проводник Windows с выделением файла
        if (intent.action == Intent.ACTION_SEND) {
            val streamExtra = intent.getExtraRaw(Intent.EXTRA_STREAM) as? Uri
            val file = streamExtra?.toFileOrNull()
            if (file != null && file.exists()) {
                runCatching {
                    ProcessBuilder("explorer.exe", "/select,${file.absolutePath}").start()
                }.onFailure {
                    if (Desktop.isDesktopSupported()) {
                        Desktop.getDesktop().open(file.parentFile ?: file)
                    }
                }
                return
            }
        }

        // 3. Magnet-ссылки, HTTP(S) и локальные файлы
        val streamUri = intent.data ?: return
        val rawStr = streamUri.toString()
        if (rawStr.startsWith("magnet:", ignoreCase = true) ||
            rawStr.startsWith("http://", ignoreCase = true) ||
            rawStr.startsWith("https://", ignoreCase = true)
        ) {
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().browse(URI(rawStr))
                return
            }
        }
        val f = streamUri.toFileOrNull()
        if (f != null && f.exists() && Desktop.isDesktopSupported()) {
            Desktop.getDesktop().open(if (f.extension.lowercase() in setOf("msi", "exe")) f else (f.parentFile ?: f))
        }
    }

    fun startService(intent: Intent): ComponentName? = null
    fun startForegroundService(intent: Intent): ComponentName? = null
    fun stopService(intent: Intent): Boolean = true

    companion object {
        const val MODE_PRIVATE = 0
        const val POWER_SERVICE = "power"
        const val WIFI_SERVICE = "wifi"
        const val CONNECTIVITY_SERVICE = "connectivity"
        const val NOTIFICATION_SERVICE = "notification"
        const val AUDIO_SERVICE = "audio"
    }
}
