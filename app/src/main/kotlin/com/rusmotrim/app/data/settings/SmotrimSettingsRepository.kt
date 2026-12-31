package com.rusmotrim.app.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.rusmotrim.app.data.dune.DunePlayerProfile
import com.rusmotrim.app.data.model.AppUpdateSourceMode
import com.rusmotrim.app.data.model.CustomRemoteColorBindings
import com.rusmotrim.app.data.model.PlayerPreferenceMode
import com.rusmotrim.app.data.model.PreferredQuality
import com.rusmotrim.app.data.model.TvUiMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private val Context.smotrimDataStore: DataStore<Preferences> by preferencesDataStore(name = "rusmotrim_settings")

const val LOCAL_DEVICE_TARGET_ID = "local_device"

@Serializable
data class PlaybackTargetItem(
    val id: String,
    val title: String,
    val subtitle: String = "",
    val isDune: Boolean = false,
    val duneProfile: DunePlayerProfile? = null,
)

@Serializable
data class SmotrimSettings(
    val tvUiMode: TvUiMode = TvUiMode.AUTO,
    /**
     * Скрывать региональные каналы, выпуски и сюжеты ГТРК на уровне всего приложения (по умолчанию включено).
     */
    val hideRegionalContent: Boolean = true,
    val playerMode: PlayerPreferenceMode = PlayerPreferenceMode.AUTO,
    val preferredExternalPlayerId: String = "",
    val preferredStreamQuality: PreferredQuality = PreferredQuality.Q1080,
    val preferredDownloadQuality: PreferredQuality = PreferredQuality.Q1080,
    val organizeDownloadsByBrandFolder: Boolean = true,
    val customDownloadDirectoryPath: String = "",
    val customDownloadTreeUri: String = "",
    val lastSelectedChannelId: Int = 4, // Россия К по умолчанию
    val recentSearchQueries: List<String> = emptyList(),
    val activePlaybackTargetId: String = LOCAL_DEVICE_TARGET_ID,
    val dunePlayers: List<DunePlayerProfile> = emptyList(),
    val updateSourceMode: AppUpdateSourceMode = AppUpdateSourceMode.AUTO,
    val autoCheckAppUpdates: Boolean = true,
    val remoteColorBindings: CustomRemoteColorBindings = CustomRemoteColorBindings(),
) {
    fun buildPlaybackTargets(deviceLabel: String = "Это устройство"): List<PlaybackTargetItem> = buildList {
        add(
            PlaybackTargetItem(
                id = LOCAL_DEVICE_TARGET_ID,
                title = deviceLabel,
                subtitle = "Встроенный плеер / ViMu / Плеер ПК",
                isDune = false,
            ),
        )
        dunePlayers.filter { it.enabled && it.cleanHost().isNotBlank() }.forEach { dune ->
            add(
                PlaybackTargetItem(
                    id = "dune:${dune.id}",
                    title = dune.name.ifBlank { "Dune HD (${dune.cleanHost()})" },
                    subtitle = dune.cleanHost(),
                    isDune = true,
                    duneProfile = dune,
                ),
            )
        }
    }

    fun resolvedActivePlaybackTarget(deviceLabel: String = "Это устройство"): PlaybackTargetItem {
        val all = buildPlaybackTargets(deviceLabel)
        return all.firstOrNull { it.id == activePlaybackTargetId } ?: all.first()
    }
}

class SmotrimSettingsRepository(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }
    private val keyJson = stringPreferencesKey("settings_json_v1")

    private val _settingsFlow = MutableStateFlow(SmotrimSettings())
    val settingsFlow: StateFlow<SmotrimSettings> = _settingsFlow.asStateFlow()

    init {
        scope.launch {
            context.smotrimDataStore.data.collect { prefs ->
                val raw = prefs[keyJson]
                if (!raw.isNullOrBlank()) {
                    runCatching { json.decodeFromString(SmotrimSettings.serializer(), raw) }
                        .onSuccess { _settingsFlow.value = it }
                }
            }
        }
    }

    fun getSnapshot(): SmotrimSettings = _settingsFlow.value

    suspend fun update(transform: (SmotrimSettings) -> SmotrimSettings) {
        val next = transform(_settingsFlow.value)
        _settingsFlow.value = next
        val encoded = json.encodeToString(SmotrimSettings.serializer(), next)
        context.smotrimDataStore.edit { prefs ->
            prefs[keyJson] = encoded
        }
    }

    fun exportJson(settings: SmotrimSettings = _settingsFlow.value): String =
        json.encodeToString(SmotrimSettings.serializer(), settings)

    suspend fun importJson(raw: String): Result<SmotrimSettings> = runCatching {
        val parsed = json.decodeFromString(SmotrimSettings.serializer(), raw)
        update { parsed }
        parsed
    }
}
