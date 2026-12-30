package com.rusmotrim.app.data.library

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.rusmotrim.app.data.model.FavoriteKind
import com.rusmotrim.app.data.model.FavoriteRecord
import com.rusmotrim.app.data.model.LocalDownloadRecord
import com.rusmotrim.app.data.model.LocalDownloadStatus
import com.rusmotrim.app.data.model.WatchProgressRecord
import com.rusmotrim.app.data.model.WatchlistRecord
import com.rusmotrim.app.data.settings.SmotrimSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class FullProfileBackup(
    val version: Int = 1,
    val exportedAtMs: Long = System.currentTimeMillis(),
    val settings: SmotrimSettings,
    val favorites: List<FavoriteRecord> = emptyList(),
    val watchlist: List<WatchlistRecord> = emptyList(),
    val watchHistory: List<WatchProgressRecord> = emptyList(),
)

class SmotrimUserDatabase(context: Context) : SQLiteOpenHelper(context, "rusmotrim_user.db", null, 1) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    private val _watchHistoryFlow = MutableStateFlow<List<WatchProgressRecord>>(emptyList())
    val watchHistoryFlow: StateFlow<List<WatchProgressRecord>> = _watchHistoryFlow.asStateFlow()

    private val _favoritesFlow = MutableStateFlow<List<FavoriteRecord>>(emptyList())
    val favoritesFlow: StateFlow<List<FavoriteRecord>> = _favoritesFlow.asStateFlow()

    private val _watchlistFlow = MutableStateFlow<List<WatchlistRecord>>(emptyList())
    val watchlistFlow: StateFlow<List<WatchlistRecord>> = _watchlistFlow.asStateFlow()

    private val _downloadsFlow = MutableStateFlow<List<LocalDownloadRecord>>(emptyList())
    val downloadsFlow: StateFlow<List<LocalDownloadRecord>> = _downloadsFlow.asStateFlow()

    init {
        scope.launch {
            refreshAllFlowsSync()
        }
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS watch_history (
                work_id TEXT PRIMARY KEY,
                title TEXT NOT NULL,
                subtitle TEXT NOT NULL DEFAULT '',
                poster_url TEXT,
                brand_id INTEGER,
                position_ms INTEGER NOT NULL DEFAULT 0,
                duration_ms INTEGER NOT NULL DEFAULT 0,
                is_audio INTEGER NOT NULL DEFAULT 0,
                updated_at_ms INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS favorites (
                fav_key TEXT PRIMARY KEY,
                kind TEXT NOT NULL,
                entity_id INTEGER NOT NULL,
                title TEXT NOT NULL,
                subtitle TEXT NOT NULL DEFAULT '',
                image_url TEXT,
                is_audio INTEGER NOT NULL DEFAULT 0,
                added_at_ms INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS watchlist (
                work_id TEXT PRIMARY KEY,
                brand_id INTEGER,
                public_id INTEGER,
                is_audio INTEGER NOT NULL DEFAULT 0,
                title TEXT NOT NULL,
                subtitle TEXT NOT NULL DEFAULT '',
                image_url TEXT,
                duration_sec INTEGER NOT NULL DEFAULT 0,
                added_at_ms INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS local_downloads (
                download_id TEXT PRIMARY KEY,
                public_id INTEGER NOT NULL,
                is_audio INTEGER NOT NULL DEFAULT 0,
                brand_id INTEGER,
                brand_title TEXT NOT NULL DEFAULT '',
                episode_title TEXT NOT NULL,
                quality_label TEXT NOT NULL DEFAULT '1080p',
                source_url TEXT NOT NULL DEFAULT '',
                file_path TEXT NOT NULL DEFAULT '',
                saf_uri TEXT NOT NULL DEFAULT '',
                image_url TEXT,
                duration_sec INTEGER NOT NULL DEFAULT 0,
                downloaded_bytes INTEGER NOT NULL DEFAULT 0,
                total_bytes INTEGER NOT NULL DEFAULT 0,
                status TEXT NOT NULL DEFAULT 'QUEUED',
                error_message TEXT NOT NULL DEFAULT '',
                created_at_ms INTEGER NOT NULL DEFAULT 0,
                updated_at_ms INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent(),
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        onCreate(db)
    }

    @Synchronized
    fun refreshAllFlowsSync() {
        _watchHistoryFlow.value = queryWatchHistorySync()
        _favoritesFlow.value = queryFavoritesSync()
        _watchlistFlow.value = queryWatchlistSync()
        _downloadsFlow.value = queryDownloadsSync()
    }

    // --- Watch History ---

    private fun queryWatchHistorySync(): List<WatchProgressRecord> {
        val out = mutableListOf<WatchProgressRecord>()
        readableDatabase.rawQuery(
            "SELECT work_id, title, subtitle, poster_url, brand_id, position_ms, duration_ms, is_audio, updated_at_ms FROM watch_history ORDER BY updated_at_ms DESC LIMIT 5000",
            null,
        ).use { c ->
            while (c.moveToNext()) {
                out.add(
                    WatchProgressRecord(
                        workId = c.getString(0),
                        title = c.getString(1),
                        subtitle = c.getString(2),
                        posterUrl = c.getString(3).takeIf { it.isNotBlank() },
                        brandId = if (c.isNull(4)) null else c.getInt(4),
                        positionMs = c.getLong(5),
                        durationMs = c.getLong(6),
                        isAudio = c.getInt(7) != 0,
                        updatedAtMs = c.getLong(8),
                    ),
                )
            }
        }
        return out
    }

    fun getSavedPositionMs(workId: String): Long =
        _watchHistoryFlow.value.firstOrNull { it.workId == workId }?.let { rec ->
            // If watched > 96% to the end, restart from 0 on next play
            if (rec.durationMs > 0L && rec.positionMs >= (rec.durationMs * 96L) / 100L) 0L else rec.positionMs
        } ?: 0L

    suspend fun upsertWatchProgress(record: WatchProgressRecord) = withContext(Dispatchers.IO) {
        if (record.workId.isBlank() || record.positionMs < 2_000L) return@withContext
        val cv = ContentValues().apply {
            put("work_id", record.workId)
            put("title", record.title)
            put("subtitle", record.subtitle)
            put("poster_url", record.posterUrl.orEmpty())
            if (record.brandId != null) put("brand_id", record.brandId) else putNull("brand_id")
            put("position_ms", record.positionMs)
            put("duration_ms", record.durationMs)
            put("is_audio", if (record.isAudio) 1 else 0)
            put("updated_at_ms", record.updatedAtMs)
        }
        writableDatabase.insertWithOnConflict("watch_history", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        _watchHistoryFlow.value = queryWatchHistorySync()
    }

    suspend fun deleteWatchHistoryItem(workId: String) = withContext(Dispatchers.IO) {
        writableDatabase.delete("watch_history", "work_id = ?", arrayOf(workId))
        _watchHistoryFlow.value = queryWatchHistorySync()
    }

    suspend fun deleteWatchHistoryRange(startEpochMsInclusive: Long, endEpochMsExclusive: Long): Int =
        withContext(Dispatchers.IO) {
            val deleted = writableDatabase.delete(
                "watch_history",
                "updated_at_ms >= ? AND updated_at_ms < ?",
                arrayOf(startEpochMsInclusive.toString(), endEpochMsExclusive.toString()),
            )
            _watchHistoryFlow.value = queryWatchHistorySync()
            deleted
        }

    suspend fun deleteWatchHistoryOlderThan(cutoffEpochMs: Long): Int =
        withContext(Dispatchers.IO) {
            val deleted = writableDatabase.delete(
                "watch_history",
                "updated_at_ms < ?",
                arrayOf(cutoffEpochMs.toString()),
            )
            _watchHistoryFlow.value = queryWatchHistorySync()
            deleted
        }

    suspend fun markWatchHistoryCompleted(record: WatchProgressRecord) = withContext(Dispatchers.IO) {
        val targetDur = if (record.durationMs > 0L) record.durationMs else maxOf(record.positionMs, 60_000L)
        upsertWatchProgress(
            record.copy(
                positionMs = targetDur,
                durationMs = targetDur,
                updatedAtMs = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun clearWatchHistory() = withContext(Dispatchers.IO) {
        writableDatabase.delete("watch_history", null, null)
        _watchHistoryFlow.value = emptyList()
    }

    // --- Favorites ---

    private fun queryFavoritesSync(): List<FavoriteRecord> {
        val out = mutableListOf<FavoriteRecord>()
        readableDatabase.rawQuery(
            "SELECT fav_key, kind, entity_id, title, subtitle, image_url, is_audio, added_at_ms FROM favorites ORDER BY added_at_ms DESC",
            null,
        ).use { c ->
            while (c.moveToNext()) {
                val kind = runCatching { FavoriteKind.valueOf(c.getString(1)) }.getOrDefault(FavoriteKind.BRAND)
                out.add(
                    FavoriteRecord(
                        key = c.getString(0),
                        kind = kind,
                        entityId = c.getInt(2),
                        title = c.getString(3),
                        subtitle = c.getString(4),
                        imageUrl = c.getString(5).takeIf { it.isNotBlank() },
                        isAudio = c.getInt(6) != 0,
                        addedAtMs = c.getLong(7),
                    ),
                )
            }
        }
        return out
    }

    fun isFavorite(key: String): Boolean = _favoritesFlow.value.any { it.key == key }

    suspend fun toggleFavorite(record: FavoriteRecord): Boolean = withContext(Dispatchers.IO) {
        val exists = _favoritesFlow.value.any { it.key == record.key }
        if (exists) {
            writableDatabase.delete("favorites", "fav_key = ?", arrayOf(record.key))
        } else {
            val cv = ContentValues().apply {
                put("fav_key", record.key)
                put("kind", record.kind.name)
                put("entity_id", record.entityId)
                put("title", record.title)
                put("subtitle", record.subtitle)
                put("image_url", record.imageUrl.orEmpty())
                put("is_audio", if (record.isAudio) 1 else 0)
                put("added_at_ms", record.addedAtMs)
            }
            writableDatabase.insertWithOnConflict("favorites", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        }
        _favoritesFlow.value = queryFavoritesSync()
        !exists
    }

    // --- Watchlist ("Позже") ---

    private fun queryWatchlistSync(): List<WatchlistRecord> {
        val out = mutableListOf<WatchlistRecord>()
        readableDatabase.rawQuery(
            "SELECT work_id, brand_id, public_id, is_audio, title, subtitle, image_url, duration_sec, added_at_ms FROM watchlist ORDER BY added_at_ms DESC",
            null,
        ).use { c ->
            while (c.moveToNext()) {
                out.add(
                    WatchlistRecord(
                        workId = c.getString(0),
                        brandId = if (c.isNull(1)) null else c.getInt(1),
                        publicId = if (c.isNull(2)) null else c.getLong(2),
                        isAudio = c.getInt(3) != 0,
                        title = c.getString(4),
                        subtitle = c.getString(5),
                        imageUrl = c.getString(6).takeIf { it.isNotBlank() },
                        durationSec = c.getInt(7),
                        addedAtMs = c.getLong(8),
                    ),
                )
            }
        }
        return out
    }

    fun isInWatchlist(workId: String): Boolean = _watchlistFlow.value.any { it.workId == workId }

    suspend fun toggleWatchlist(record: WatchlistRecord): Boolean = withContext(Dispatchers.IO) {
        val exists = _watchlistFlow.value.any { it.workId == record.workId }
        if (exists) {
            writableDatabase.delete("watchlist", "work_id = ?", arrayOf(record.workId))
        } else {
            val cv = ContentValues().apply {
                put("work_id", record.workId)
                if (record.brandId != null) put("brand_id", record.brandId) else putNull("brand_id")
                if (record.publicId != null) put("public_id", record.publicId) else putNull("public_id")
                put("is_audio", if (record.isAudio) 1 else 0)
                put("title", record.title)
                put("subtitle", record.subtitle)
                put("image_url", record.imageUrl.orEmpty())
                put("duration_sec", record.durationSec)
                put("added_at_ms", record.addedAtMs)
            }
            writableDatabase.insertWithOnConflict("watchlist", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        }
        _watchlistFlow.value = queryWatchlistSync()
        !exists
    }

    // --- Local Downloads ---

    private fun queryDownloadsSync(): List<LocalDownloadRecord> {
        val out = mutableListOf<LocalDownloadRecord>()
        readableDatabase.rawQuery(
            """
            SELECT download_id, public_id, is_audio, brand_id, brand_title, episode_title, quality_label,
                   source_url, file_path, saf_uri, image_url, duration_sec, downloaded_bytes, total_bytes,
                   status, error_message, created_at_ms, updated_at_ms
            FROM local_downloads
            ORDER BY created_at_ms DESC
            """.trimIndent(),
            null,
        ).use { c ->
            while (c.moveToNext()) {
                val st = runCatching { LocalDownloadStatus.valueOf(c.getString(14)) }.getOrDefault(LocalDownloadStatus.PAUSED)
                out.add(
                    LocalDownloadRecord(
                        downloadId = c.getString(0),
                        publicId = c.getLong(1),
                        isAudio = c.getInt(2) != 0,
                        brandId = if (c.isNull(3)) null else c.getInt(3),
                        brandTitle = c.getString(4),
                        episodeTitle = c.getString(5),
                        qualityLabel = c.getString(6),
                        sourceUrl = c.getString(7),
                        filePath = c.getString(8),
                        safUriString = c.getString(9),
                        imageUrl = c.getString(10).takeIf { it.isNotBlank() },
                        durationSec = c.getInt(11),
                        downloadedBytes = c.getLong(12),
                        totalBytes = c.getLong(13),
                        status = st,
                        errorMessage = c.getString(15),
                        createdAtMs = c.getLong(16),
                        updatedAtMs = c.getLong(17),
                    ),
                )
            }
        }
        return out
    }

    @Synchronized
    fun upsertDownloadSync(record: LocalDownloadRecord) {
        val cv = ContentValues().apply {
            put("download_id", record.downloadId)
            put("public_id", record.publicId)
            put("is_audio", if (record.isAudio) 1 else 0)
            if (record.brandId != null) put("brand_id", record.brandId) else putNull("brand_id")
            put("brand_title", record.brandTitle)
            put("episode_title", record.episodeTitle)
            put("quality_label", record.qualityLabel)
            put("source_url", record.sourceUrl)
            put("file_path", record.filePath)
            put("saf_uri", record.safUriString)
            put("image_url", record.imageUrl.orEmpty())
            put("duration_sec", record.durationSec)
            put("downloaded_bytes", record.downloadedBytes)
            put("total_bytes", record.totalBytes)
            put("status", record.status.name)
            put("error_message", record.errorMessage)
            put("created_at_ms", record.createdAtMs)
            put("updated_at_ms", record.updatedAtMs)
        }
        writableDatabase.insertWithOnConflict("local_downloads", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        _downloadsFlow.value = queryDownloadsSync()
    }

    @Synchronized
    fun deleteDownloadRecordSync(downloadId: String) {
        writableDatabase.delete("local_downloads", "download_id = ?", arrayOf(downloadId))
        _downloadsFlow.value = queryDownloadsSync()
    }

    // --- Backup Export / Import ---

    fun exportFullBackupJson(settings: SmotrimSettings): String {
        val payload = FullProfileBackup(
            settings = settings,
            favorites = _favoritesFlow.value,
            watchlist = _watchlistFlow.value,
            watchHistory = _watchHistoryFlow.value,
        )
        return json.encodeToString(FullProfileBackup.serializer(), payload)
    }

    suspend fun importFullBackupJson(
        rawJson: String,
        onApplySettings: suspend (SmotrimSettings) -> Unit,
    ): Result<FullProfileBackup> = withContext(Dispatchers.IO) {
        runCatching {
            val backup = json.decodeFromString(FullProfileBackup.serializer(), rawJson)
            onApplySettings(backup.settings)
            val db = writableDatabase
            db.beginTransaction()
            try {
                for (fav in backup.favorites) {
                    val cv = ContentValues().apply {
                        put("fav_key", fav.key)
                        put("kind", fav.kind.name)
                        put("entity_id", fav.entityId)
                        put("title", fav.title)
                        put("subtitle", fav.subtitle)
                        put("image_url", fav.imageUrl.orEmpty())
                        put("is_audio", if (fav.isAudio) 1 else 0)
                        put("added_at_ms", fav.addedAtMs)
                    }
                    db.insertWithOnConflict("favorites", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
                }
                for (wl in backup.watchlist) {
                    val cv = ContentValues().apply {
                        put("work_id", wl.workId)
                        if (wl.brandId != null) put("brand_id", wl.brandId) else putNull("brand_id")
                        if (wl.publicId != null) put("public_id", wl.publicId) else putNull("public_id")
                        put("is_audio", if (wl.isAudio) 1 else 0)
                        put("title", wl.title)
                        put("subtitle", wl.subtitle)
                        put("image_url", wl.imageUrl.orEmpty())
                        put("duration_sec", wl.durationSec)
                        put("added_at_ms", wl.addedAtMs)
                    }
                    db.insertWithOnConflict("watchlist", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
                }
                for (wh in backup.watchHistory) {
                    val cv = ContentValues().apply {
                        put("work_id", wh.workId)
                        put("title", wh.title)
                        put("subtitle", wh.subtitle)
                        put("poster_url", wh.posterUrl.orEmpty())
                        if (wh.brandId != null) put("brand_id", wh.brandId) else putNull("brand_id")
                        put("position_ms", wh.positionMs)
                        put("duration_ms", wh.durationMs)
                        put("is_audio", if (wh.isAudio) 1 else 0)
                        put("updated_at_ms", wh.updatedAtMs)
                    }
                    db.insertWithOnConflict("watch_history", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
            refreshAllFlowsSync()
            backup
        }
    }
}
