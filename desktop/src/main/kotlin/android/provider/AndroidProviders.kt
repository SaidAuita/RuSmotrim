package android.provider

import android.content.ContentResolver
import android.net.Uri

object Settings {
    const val ACTION_MANAGE_UNKNOWN_APP_SOURCES = "android.settings.MANAGE_UNKNOWN_APP_SOURCES"
    const val ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION = "android.settings.MANAGE_APP_ALL_FILES_ACCESS_PERMISSION"
    const val ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS = "android.settings.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS"
    const val ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS = "android.settings.IGNORE_BATTERY_OPTIMIZATION_SETTINGS"
    const val ACTION_APPLICATION_DETAILS_SETTINGS = "android.settings.APPLICATION_DETAILS_SETTINGS"
}

object MediaStore {
    object MediaColumns {
        const val _ID = "_id"
        const val DISPLAY_NAME = "_display_name"
        const val RELATIVE_PATH = "relative_path"
        const val MIME_TYPE = "mime_type"
        const val IS_PENDING = "is_pending"
    }

    object Downloads {
        val EXTERNAL_CONTENT_URI: Uri = Uri.parse("content://media/external/downloads")
    }

    object Files {
        @JvmStatic
        fun getContentUri(volumeName: String): Uri = Uri.parse("content://media/$volumeName/file")
    }

    @JvmStatic
    fun createDeleteRequest(resolver: ContentResolver, uris: Collection<Uri>): android.app.PendingIntent =
        throw UnsupportedOperationException("MediaStore delete dialog is not required on Windows")
}
