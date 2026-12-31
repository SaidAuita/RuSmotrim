package com.rusmotrim.app.data.actors

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import coil3.ImageLoader
import coil3.decode.DataSource
import coil3.decode.ImageSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.SourceFetchResult
import coil3.key.Keyer
import coil3.request.Options
import com.rusmotrim.app.data.api.SmotrimPlatformRepository
import com.rusmotrim.app.data.download.PlatformStorageBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okio.Buffer
import okio.FileSystem
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantReadWriteLock
import kotlin.concurrent.read
import kotlin.concurrent.write

data class SmotrimPersonPhotoKey(
    val fullName: String,
    val remoteAvatarUrl: String? = null,
)

class SmotrimActorsKeyer : Keyer<SmotrimPersonPhotoKey> {
    override fun key(data: SmotrimPersonPhotoKey, options: Options): String =
        "smotrim_person_v1:${SmotrimActorsRepository.normalizeActorKey(data.fullName)}:${data.remoteAvatarUrl.orEmpty()}"
}

/**
 * Manages the offline SQLite `actors.db` portrait database (10,000+ Soviet, Russian & World actors, directors
 * and Smotrim TV hosts in compact 96x96 WebP), auto-extracted from bundled `assets/actors.db` on startup.
 */
class SmotrimActorsRepository(
    private val context: Context,
) {
    private val lock = ReentrantReadWriteLock()
    private val dbFile = File(context.filesDir, "actors.db")
    private var actorsDb: SQLiteDatabase? = null

    @Volatile
    var totalActorsCount: Int = 0
        private set

    private fun ensureOpened() {
        lock.read {
            if (actorsDb?.isOpen == true) return
        }
        lock.write {
            if (actorsDb?.isOpen == true) return
            ensureExtractedIfNeeded()
            if (!dbFile.isFile || dbFile.length() < 32_768L) return
            runCatching {
                val db = SQLiteDatabase.openDatabase(dbFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
                actorsDb = db
                runCatching {
                    db.rawQuery("SELECT value FROM actors_meta WHERE key = 'total_actors' LIMIT 1", null).use { c ->
                        if (c.moveToFirst()) {
                            totalActorsCount = c.getString(0).toIntOrNull() ?: 0
                        }
                    }
                }
                if (totalActorsCount <= 0) {
                    runCatching {
                        db.rawQuery("SELECT COUNT(*) FROM actor_map", null).use { c ->
                            if (c.moveToFirst()) totalActorsCount = c.getInt(0)
                        }
                    }
                }
            }
        }
    }

    private fun ensureExtractedIfNeeded() {
        val marker = File(context.filesDir, "actors.db.stamp")
        val stampId = "v107_10009"
        val needsExtract = !dbFile.isFile || dbFile.length() < 1_000_000L || !marker.isFile || marker.readText().trim() != stampId
        if (!needsExtract) return

        val stream = PlatformStorageBridge.openBundledActorsDbStream(context) ?: return
        runCatching {
            dbFile.parentFile?.mkdirs()
            val tmp = File(context.filesDir, "actors.db.extract.tmp")
            stream.use { inp ->
                FileOutputStream(tmp).use { out ->
                    inp.copyTo(out, 64 * 1024)
                }
            }
            if (tmp.length() > 1_000_000L) {
                if (dbFile.exists()) dbFile.delete()
                if (!tmp.renameTo(dbFile)) {
                    tmp.copyTo(dbFile, overwrite = true)
                    tmp.delete()
                }
                marker.writeText(stampId)
            } else {
                tmp.delete()
            }
        }
    }

    /**
     * Looks up a person's 96x96 WebP headshot in `< 1 ms`, automatically handling:
     * - `"Имя Фамилия"` (`"анна ковальчук"`)
     * - `"Фамилия Имя"` (`"ковальчук анна"` -> `"анна ковальчук"`)
     * - `"Фамилия Имя Отчество"` / `"Имя Отчество Фамилия"` (`"пуговкин михаил иванович"` -> `"михаил пуговкин"`)
     */
    fun getActorPhotoBytes(rawName: String): ByteArray? {
        ensureOpened()
        val candidates = buildCandidateKeys(rawName)
        if (candidates.isEmpty()) return null
        return lock.read {
            val db = actorsDb ?: return null
            for (key in candidates) {
                val blob = runCatching {
                    db.rawQuery(
                        "SELECT b.webp FROM actor_map m JOIN actor_blobs b ON b.blob_id = m.blob_id WHERE m.actor_key = ? LIMIT 1",
                        arrayOf(key),
                    ).use { c ->
                        if (c.moveToFirst()) c.getBlob(0) else null
                    }
                }.getOrNull()
                if (blob != null && blob.isNotEmpty()) return@read blob
            }
            null
        }
    }

    companion object {
        private val APOSTROPHE_RE = Regex("['’`ʻʼ]")
        private val NON_LETTER_OR_DIGIT_RE = Regex("[^\\p{L}\\p{N}]+")
        private val MULTI_SPACE_RE = Regex("\\s+")
        private val PATRONYMIC_SUFFIX_RE = Regex("(ович|евич|ич|овна|евна|ична|инична)$")

        fun normalizeActorKey(rawName: String): String {
            var s = rawName.trim().lowercase().replace('ё', 'е')
            if ('/' in s) {
                s = s.split('/').firstOrNull { it.any { ch -> ch in 'а'..'я' } } ?: s.substringBefore('/')
            }
            s = APOSTROPHE_RE.replace(s, "")
            s = NON_LETTER_OR_DIGIT_RE.replace(s, " ").trim()
            return MULTI_SPACE_RE.replace(s, " ")
        }

        internal fun buildCandidateKeys(rawName: String): List<String> {
            val norm = normalizeActorKey(rawName)
            if (norm.length < 3) return emptyList()
            val tokens = norm.split(' ').filter { it.isNotBlank() }
            val withoutPatronymics = tokens.filter { tok ->
                tokens.size <= 2 || !PATRONYMIC_SUFFIX_RE.containsMatchIn(tok)
            }
            return buildList {
                add(norm)
                if (withoutPatronymics.size == 2) {
                    val a = withoutPatronymics[0]
                    val b = withoutPatronymics[1]
                    add("$a $b")
                    add("$b $a")
                } else if (tokens.size == 2) {
                    add("${tokens[1]} ${tokens[0]}")
                } else if (tokens.size >= 3) {
                    // Handle "Фамилия Имя Отчество" -> "Имя Фамилия" and "Имя Отчество Фамилия" -> "Имя Фамилия"
                    add("${tokens[1]} ${tokens[0]}")
                    add("${tokens[0]} ${tokens.last()}")
                    add("${tokens.last()} ${tokens[0]}")
                }
            }.distinct()
        }
    }
}

/**
 * 3-tier Coil 3 person headshot fetcher:
 * 1. Offline `actors.db` (`10,009` studio headshots) in `< 1 ms`.
 * 2. Smotrim CDN `remoteAvatarUrl` (`getAvatar` / `Person.images`).
 * 3. Live TMDB `/3/search/person` + Russian Wikipedia `pageimages` API with local disk caching.
 */
class SmotrimActorsFetcher(
    private val keyData: SmotrimPersonPhotoKey,
    private val repository: SmotrimActorsRepository,
    private val diskCacheDir: File,
    private val httpClient: OkHttpClient,
) : Fetcher {

    override suspend fun fetch(): FetchResult? = withContext(Dispatchers.IO) {
        val normKey = SmotrimActorsRepository.normalizeActorKey(keyData.fullName)
        if (normKey.length < 3) return@withContext null

        // 1. Offline actors.db lookup (< 1 ms, clean 96x96 face crop)
        val dbBytes = repository.getActorPhotoBytes(keyData.fullName)
        if (dbBytes != null && dbBytes.isNotEmpty()) {
            return@withContext SourceFetchResult(
                source = ImageSource(source = Buffer().write(dbBytes), fileSystem = FileSystem.SYSTEM),
                mimeType = "image/webp",
                dataSource = DataSource.DISK,
            )
        }

        // 2. Disk cache lookup
        val sha = sha1Hex("v1:$normKey:${keyData.remoteAvatarUrl.orEmpty()}")
        val cachedImg = File(diskCacheDir, "$sha.img")
        val cachedMiss = File(diskCacheDir, "$sha.miss")
        if (cachedImg.isFile && cachedImg.length() > 256L) {
            val bytes = runCatching { cachedImg.readBytes() }.getOrNull()
            if (bytes != null && bytes.isNotEmpty()) {
                return@withContext SourceFetchResult(
                    source = ImageSource(source = Buffer().write(bytes), fileSystem = FileSystem.SYSTEM),
                    mimeType = null,
                    dataSource = DataSource.DISK,
                )
            }
        }

        // 3. Smotrim CDN avatar / photobank image if available
        val remoteUrl = keyData.remoteAvatarUrl?.trim().orEmpty()
        if (remoteUrl.startsWith("http")) {
            val smotrimBytes = downloadUrlBytes(remoteUrl, referer = SmotrimPlatformRepository.SMOTRIM_REFERER)
            if (smotrimBytes != null && smotrimBytes.size > 400) {
                runCatching {
                    diskCacheDir.mkdirs()
                    cachedImg.writeBytes(smotrimBytes)
                }
                return@withContext SourceFetchResult(
                    source = ImageSource(source = Buffer().write(smotrimBytes), fileSystem = FileSystem.SYSTEM),
                    mimeType = null,
                    dataSource = DataSource.NETWORK,
                )
            }
        }

        if (cachedMiss.isFile && System.currentTimeMillis() - cachedMiss.lastModified() < 7L * 86_400_000L) {
            return@withContext null
        }

        // 4. Live TMDB + Russian Wikipedia fallback for rare Soviet/Russian actors & TV hosts
        val candidateNames = SmotrimActorsRepository.buildCandidateKeys(keyData.fullName)
        val queryName = candidateNames.firstOrNull { it.split(' ').size == 2 } ?: keyData.fullName.trim()
        val onlineBytes = fetchTmdbPortrait(queryName, candidateNames) ?: fetchWikipediaPortrait(queryName)
        if (onlineBytes != null && onlineBytes.size > 400) {
            runCatching {
                diskCacheDir.mkdirs()
                cachedImg.writeBytes(onlineBytes)
            }
            return@withContext SourceFetchResult(
                source = ImageSource(source = Buffer().write(onlineBytes), fileSystem = FileSystem.SYSTEM),
                mimeType = null,
                dataSource = DataSource.NETWORK,
            )
        } else {
            runCatching {
                diskCacheDir.mkdirs()
                cachedMiss.writeText("0")
            }
            return@withContext null
        }
    }

    private fun downloadUrlBytes(url: String, referer: String? = null): ByteArray? = runCatching {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", SmotrimPlatformRepository.SMOTRIM_USER_AGENT)
            .apply { if (!referer.isNullOrBlank()) header("Referer", referer) }
            .get()
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (resp.isSuccessful) resp.body?.bytes() else null
        }
    }.getOrNull()

    private fun fetchTmdbPortrait(queryName: String, candidateKeys: List<String>): ByteArray? = runCatching {
        val url = HttpUrl.Builder()
            .scheme("http")
            .host("lampa.byskaz.ru")
            .addPathSegments("tmdb/api/3/search/person")
            .addQueryParameter("api_key", TMDB_PUBLIC_KEY)
            .addQueryParameter("language", "ru-RU")
            .addQueryParameter("query", queryName)
            .build()
        val bodyText = downloadUrlBytes(url.toString())?.toString(Charsets.UTF_8) ?: return@runCatching null
        val root = json.parseToJsonElement(bodyText) as? JsonObject ?: return@runCatching null
        val arr: JsonArray = root["results"]?.jsonArray ?: return@runCatching null
        val keySet = candidateKeys.toSet()
        for (el in arr) {
            val obj = el as? JsonObject ?: continue
            val pp = obj["profile_path"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            if (!pp.startsWith("/")) continue
            val ru = SmotrimActorsRepository.normalizeActorKey(obj["name"]?.jsonPrimitive?.contentOrNull.orEmpty())
            val orig = SmotrimActorsRepository.normalizeActorKey(obj["original_name"]?.jsonPrimitive?.contentOrNull.orEmpty())
            val pop = obj["popularity"]?.jsonPrimitive?.doubleOrNull ?: 0.0
            if (ru in keySet || orig in keySet || (pop >= 0.3 && candidateKeys.any { k ->
                    val kt = k.split(' ')
                    val rt = ru.split(' ')
                    kt.size == 2 && rt.size == 2 && kt[0].take(4) == rt[0].take(4) && kt[1] == rt[1]
                })
            ) {
                val img = downloadUrlBytes("$TMDB_IMAGE_BASE$pp")
                if (img != null && img.size > 400) return@runCatching img
            }
        }
        null
    }.getOrNull()

    private fun fetchWikipediaPortrait(queryName: String): ByteArray? = runCatching {
        val titled = queryName.split(' ')
            .filter { it.isNotBlank() }
            .joinToString(" ") { w -> w.replaceFirstChar { it.titlecase() } }
        val url = HttpUrl.Builder()
            .scheme("https")
            .host("ru.wikipedia.org")
            .addPathSegments("w/api.php")
            .addQueryParameter("action", "query")
            .addQueryParameter("titles", titled)
            .addQueryParameter("prop", "pageimages")
            .addQueryParameter("pithumbsize", "220")
            .addQueryParameter("redirects", "1")
            .addQueryParameter("format", "json")
            .build()
        val bodyText = downloadUrlBytes(url.toString())?.toString(Charsets.UTF_8) ?: return@runCatching null
        val root = json.parseToJsonElement(bodyText) as? JsonObject ?: return@runCatching null
        val pages = root["query"]?.jsonObject?.get("pages")?.jsonObject ?: return@runCatching null
        for ((_, pageEl) in pages) {
            val src = pageEl.jsonObject["thumbnail"]?.jsonObject?.get("source")?.jsonPrimitive?.contentOrNull.orEmpty()
            if (src.startsWith("http") && !src.endsWith(".svg", true) && !src.contains(".svg.", true)) {
                val img = downloadUrlBytes(src)
                if (img != null && img.size > 400) return@runCatching img
            }
        }
        null
    }.getOrNull()

    class Factory(
        private val repository: SmotrimActorsRepository,
        private val diskCacheDir: File,
    ) : Fetcher.Factory<SmotrimPersonPhotoKey> {
        private val http = OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()

        override fun create(
            data: SmotrimPersonPhotoKey,
            options: Options,
            imageLoader: ImageLoader,
        ): Fetcher = SmotrimActorsFetcher(
            keyData = data,
            repository = repository,
            diskCacheDir = diskCacheDir,
            httpClient = http,
        )
    }

    companion object {
        private const val TMDB_PUBLIC_KEY = "4ef0d7355d9ffb5151e987764708ce96"
        private const val TMDB_IMAGE_BASE = "http://nl.imagetmdb.com/t/p/w185"
        private val json = Json { ignoreUnknownKeys = true }

        private fun sha1Hex(input: String): String {
            val md = MessageDigest.getInstance("SHA-1")
            return md.digest(input.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
        }
    }
}
