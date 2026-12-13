package com.uvg.gamepad.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.uvg.core.layout.AppSettings
import com.uvg.core.layout.Codec
import com.uvg.core.layout.ProfilesState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private val Context.uvgDataStore: DataStore<Preferences> by preferencesDataStore(name = "uvg")
private val KEY_STATE = stringPreferencesKey("profiles_json")
private val KEY_SETTINGS = stringPreferencesKey("settings_json")

/**
 * Nguồn dữ liệu duy nhất cho cấu hình; UI và overlay cùng quan sát nên luôn đồng bộ.
 * Mọi thay đổi tự động lưu (gộp ghi sau 250 ms) vào DataStore.
 */
object AppStore {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _profiles = MutableStateFlow(ProfilesState.default())
    val profiles: StateFlow<ProfilesState> = _profiles.asStateFlow()
    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()
    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    private var store: DataStore<Preferences>? = null
    private var saveJob: Job? = null
    @Volatile private var profilesDirty = false
    @Volatile private var settingsDirty = false

    @Synchronized
    fun init(context: Context) {
        if (store != null) return
        val ds = context.applicationContext.uvgDataStore
        store = ds
        scope.launch {
            val prefs = ds.data.first()
            // Nếu người dùng đã sửa trước khi đọc xong thì giữ bản sửa, không ghi đè.
            if (!profilesDirty) Codec.decodeState(prefs[KEY_STATE])?.let { _profiles.value = it }
            if (!settingsDirty) _settings.value = Codec.decodeSettings(prefs[KEY_SETTINGS])
            _loaded.value = true
        }
    }

    fun updateProfiles(transform: (ProfilesState) -> ProfilesState) {
        profilesDirty = true
        _profiles.update(transform)
        scheduleSave()
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        settingsDirty = true
        _settings.update(transform)
        scheduleSave()
    }

    @Synchronized
    private fun scheduleSave() {
        val ds = store ?: return
        saveJob?.cancel()
        saveJob = scope.launch {
            delay(250)
            val state = Codec.encodeState(_profiles.value)
            val settings = Codec.encodeSettings(_settings.value)
            ds.edit {
                it[KEY_STATE] = state
                it[KEY_SETTINGS] = settings
            }
        }
    }
}
