package com.encrypteddns.app.data.datastore.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.encrypteddns.app.data.entities.BedtimeWindow
import com.encrypteddns.app.data.entities.KahfGuardLevel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * Preferences that back the Kahf Guard family-protection screen: the selected
 * DNS tier, the parental PIN and the nightly off-time window.
 */
class KahfGuardPreferences(private val dataStore: DataStore<Preferences>) {

    companion object {
        val KEY_LEVEL = stringPreferencesKey("kahf_guard_level")
        val KEY_SAFE_SEARCH = booleanPreferencesKey("kahf_guard_safe_search")
        val KEY_YOUTUBE_RESTRICTED = booleanPreferencesKey("kahf_guard_youtube_restricted")
        val KEY_BLOCK_DOH_BYPASS = booleanPreferencesKey("kahf_guard_block_doh_bypass")
        val KEY_PIN_ENABLED = booleanPreferencesKey("kahf_guard_pin_enabled")
        val KEY_PIN_SALT = stringPreferencesKey("kahf_guard_pin_salt")
        val KEY_PIN_HASH = stringPreferencesKey("kahf_guard_pin_hash")
        val KEY_BEDTIME_ENABLED = booleanPreferencesKey("kahf_guard_bedtime_enabled")
        val KEY_BEDTIME_START = intPreferencesKey("kahf_guard_bedtime_start")
        val KEY_BEDTIME_END = intPreferencesKey("kahf_guard_bedtime_end")
    }

    data class Snapshot(
        val level: KahfGuardLevel = KahfGuardLevel.DEFAULT,
        val safeSearch: Boolean = true,
        val youtubeRestricted: Boolean = true,
        val blockDohBypass: Boolean = true,
        val pinEnabled: Boolean = false,
        val pinSalt: String = "",
        val pinHash: String = "",
        val bedtime: BedtimeWindow = BedtimeWindow()
    )

    val level: Flow<KahfGuardLevel> = dataStore.data.map {
        KahfGuardLevel.fromId(it[KEY_LEVEL])
    }

    val safeSearch: Flow<Boolean> = dataStore.data.map { it[KEY_SAFE_SEARCH] ?: true }

    val youtubeRestricted: Flow<Boolean> = dataStore.data.map { it[KEY_YOUTUBE_RESTRICTED] ?: true }

    val blockDohBypass: Flow<Boolean> = dataStore.data.map { it[KEY_BLOCK_DOH_BYPASS] ?: true }

    val pinEnabled: Flow<Boolean> = dataStore.data.map { it[KEY_PIN_ENABLED] ?: false }

    val bedtime: Flow<BedtimeWindow> = dataStore.data.map { it.toBedtimeWindow() }

    fun bedtimeFlow(): Flow<BedtimeWindow> = bedtime

    suspend fun snapshot(): Snapshot = dataStore.data.first().toSnapshot()

    suspend fun setLevel(level: KahfGuardLevel) {
        dataStore.edit { it[KEY_LEVEL] = level.id }
    }

    suspend fun setSafeSearch(enabled: Boolean) {
        dataStore.edit { it[KEY_SAFE_SEARCH] = enabled }
    }

    suspend fun setYoutubeRestricted(enabled: Boolean) {
        dataStore.edit { it[KEY_YOUTUBE_RESTRICTED] = enabled }
    }

    suspend fun setBlockDohBypass(enabled: Boolean) {
        dataStore.edit { it[KEY_BLOCK_DOH_BYPASS] = enabled }
    }

    suspend fun setPin(enabled: Boolean, salt: String, hash: String) {
        dataStore.edit {
            it[KEY_PIN_ENABLED] = enabled
            it[KEY_PIN_SALT] = salt
            it[KEY_PIN_HASH] = hash
        }
    }

    suspend fun clearPin() {
        dataStore.edit {
            it[KEY_PIN_ENABLED] = false
            it[KEY_PIN_SALT] = ""
            it[KEY_PIN_HASH] = ""
        }
    }

    suspend fun setBedtime(window: BedtimeWindow) {
        dataStore.edit {
            it[KEY_BEDTIME_ENABLED] = window.enabled
            it[KEY_BEDTIME_START] = window.startMinute
            it[KEY_BEDTIME_END] = window.endMinute
        }
    }

    private fun Preferences.toBedtimeWindow(): BedtimeWindow = BedtimeWindow(
        enabled = this[KEY_BEDTIME_ENABLED] ?: false,
        startMinute = this[KEY_BEDTIME_START] ?: BedtimeWindow.DEFAULT_START,
        endMinute = this[KEY_BEDTIME_END] ?: BedtimeWindow.DEFAULT_END
    )

    private fun Preferences.toSnapshot(): Snapshot = Snapshot(
        level = KahfGuardLevel.fromId(this[KEY_LEVEL]),
        safeSearch = this[KEY_SAFE_SEARCH] ?: true,
        youtubeRestricted = this[KEY_YOUTUBE_RESTRICTED] ?: true,
        blockDohBypass = this[KEY_BLOCK_DOH_BYPASS] ?: true,
        pinEnabled = this[KEY_PIN_ENABLED] ?: false,
        pinSalt = this[KEY_PIN_SALT] ?: "",
        pinHash = this[KEY_PIN_HASH] ?: "",
        bedtime = toBedtimeWindow()
    )
}
