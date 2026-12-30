package androidx.core.content

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import java.io.File
import java.util.concurrent.Executor

object ContextCompat {
    @JvmStatic
    fun checkSelfPermission(context: Context, permission: String): Int =
        PackageManager.PERMISSION_GRANTED

    @JvmStatic
    fun startForegroundService(context: Context, intent: Intent): ComponentName? =
        context.startForegroundService(intent)

    @JvmStatic
    fun getMainExecutor(context: Context): Executor = Executor { command -> command.run() }
}

object FileProvider {
    @JvmStatic
    fun getUriForFile(context: Context, authority: String, file: File): Uri =
        Uri.fromFile(file)
}
