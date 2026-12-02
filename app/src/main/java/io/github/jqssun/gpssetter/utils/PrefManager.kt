package io.github.jqssun.gpssetter.utils

import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences
import androidx.appcompat.app.AppCompatDelegate
import io.github.jqssun.gpssetter.BuildConfig
import io.github.jqssun.gpssetter.gsApp


@SuppressLint("WorldReadableFiles")
object PrefManager   {

    private const val START = "start"
    private const val LATITUDE = "latitude"
    private const val LONGITUDE = "longitude"
    private const val HOOKED_SYSTEM = "system_hooked"
    private const val RANDOM_POSITION = "random_position"
    private const val RANDOM_POSITION_RADIUS = "random_position_radius"
    private const val ACCURACY_SETTING = "accuracy_level"
    private const val ACCURACY_SPOOFING = "accuracy_spoofing"
    private const val BLOCK_RAW_GNSS_DATA = "block_raw_gnss_data"
    private const val MAP_TYPE = "map_type"
    private const val DARK_THEME = "dark_theme"
    private const val ENABLE_JOYSTICK = "joystick_enabled"
    private const val SEPARATE_CONTROL = "separate_control"
    private const val APP_PROFILES = "app_location_profiles"
    private const val PENDING_VOICE_TARGET = "pending_voice_target"
    private const val VOICE_TILE_ENABLED = "voice_quick_tile"
    private const val VOICE_FLOATING_BUTTON_ENABLED = "voice_floating_button"
    private const val VOICE_OFFLINE_RECOGNITION = "voice_offline_recognition"
    private const val VOICE_RECOGNITION_MODE = "voice_recognition_mode"
    private const val VOICE_FLOATING_BUTTON_X = "voice_floating_button_x"
    private const val VOICE_FLOATING_BUTTON_Y = "voice_floating_button_y"


    private val pref: SharedPreferences by lazy {
        try {
            val prefsFile = "${BuildConfig.APPLICATION_ID}_prefs"
            gsApp.getSharedPreferences(
                prefsFile,
                Context.MODE_WORLD_READABLE
            )
        }catch (e:SecurityException){
            val prefsFile = "${BuildConfig.APPLICATION_ID}_prefs"
            gsApp.getSharedPreferences(
                prefsFile,
                Context.MODE_PRIVATE
            )
        }

    }


    val isStarted : Boolean
        get() = pref.getBoolean(START, false)

    val getLat : Double
        get() = pref.getFloat(LATITUDE, 40.7128F).toDouble()

    val getLng : Double
        get() = pref.getFloat(LONGITUDE, -74.0060F).toDouble()

    var isSystemHooked : Boolean
        get() = pref.getBoolean(HOOKED_SYSTEM, true)
        set(value) { pref.edit().putBoolean(HOOKED_SYSTEM,value).apply() }

    var isRandomPosition :Boolean
        get() = pref.getBoolean(RANDOM_POSITION, false)
        set(value) { pref.edit().putBoolean(RANDOM_POSITION, value).apply() }

    var randomPositionRadius: String?
        get() = pref.getString(RANDOM_POSITION_RADIUS, "0.5")
        set(value) { pref.edit().putString(RANDOM_POSITION_RADIUS, value).apply() }

    var accuracy : String?
        get() = pref.getString(ACCURACY_SETTING,"1-15")
        set(value) { pref.edit().putString(ACCURACY_SETTING,value).apply()}

    var isAccuracySpoofingEnabled: Boolean
        get() = pref.getBoolean(ACCURACY_SPOOFING, true)
        set(value) { pref.edit().putBoolean(ACCURACY_SPOOFING, value).apply() }

    var isRawGnssDataBlockingEnabled: Boolean
        get() = pref.getBoolean(BLOCK_RAW_GNSS_DATA, false)
        set(value) { pref.edit().putBoolean(BLOCK_RAW_GNSS_DATA, value).apply() }

    var mapType : Int
        get() = pref.getInt(MAP_TYPE,1)
        set(value) { pref.edit().putInt(MAP_TYPE,value).apply()}

    var darkTheme: Int
        get() = pref.getInt(DARK_THEME, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        set(value) = pref.edit().putInt(DARK_THEME, value).apply()

    var isJoystickEnabled: Boolean
        get() = pref.getBoolean(ENABLE_JOYSTICK, false)
        set(value) = pref.edit().putBoolean(ENABLE_JOYSTICK, value).apply()

    var isVoiceTileEnabled: Boolean
        get() = pref.getBoolean(VOICE_TILE_ENABLED, true)
        set(value) { pref.edit().putBoolean(VOICE_TILE_ENABLED, value).apply() }

    var isVoiceFloatingButtonEnabled: Boolean
        get() = pref.getBoolean(VOICE_FLOATING_BUTTON_ENABLED, false)
        set(value) { pref.edit().putBoolean(VOICE_FLOATING_BUTTON_ENABLED, value).apply() }

    internal var voiceRecognitionMode: VoiceRecognitionMode
        get() = pref.getString(VOICE_RECOGNITION_MODE, null)?.let(VoiceRecognitionMode::fromValue)
            ?: VoiceRecognitionMode.fromLegacyOffline(
                pref.getBoolean(VOICE_OFFLINE_RECOGNITION, false)
            )
        set(value) {
            pref.edit().putString(VOICE_RECOGNITION_MODE, value.value).apply()
        }

    var voiceFloatingButtonX: Int
        get() = pref.getInt(VOICE_FLOATING_BUTTON_X, -1)
        set(value) { pref.edit().putInt(VOICE_FLOATING_BUTTON_X, value).apply() }

    var voiceFloatingButtonY: Int
        get() = pref.getInt(VOICE_FLOATING_BUTTON_Y, -1)
        set(value) { pref.edit().putInt(VOICE_FLOATING_BUTTON_Y, value).apply() }

    var isSeparateControlEnabled: Boolean
        get() = pref.getBoolean(SEPARATE_CONTROL, false)
        set(value) {
            pref.edit()
                .putBoolean(SEPARATE_CONTROL, value)
                .remove(PENDING_VOICE_TARGET)
                .apply()
            if (!value) {
                appLocationProfiles
                    .filter { it.started }
                    .forEach { setAppLocation(it.packageName, start = false) }
            }
        }

    val appLocationProfiles: List<AppLocationProfile>
        get() = AppLocationProfileCodec.decode(pref.getString(APP_PROFILES, null))

    val hasActiveAppProfile: Boolean
        get() = appLocationProfiles.any { it.enabled && it.started }

    var pendingVoiceTarget: String?
        get() = pref.getString(PENDING_VOICE_TARGET, null)
        set(value) {
            val editor = pref.edit()
            if (value == null) {
                editor.remove(PENDING_VOICE_TARGET)
            } else {
                editor.putString(PENDING_VOICE_TARGET, value)
            }
            editor.apply()
        }

    @Synchronized
    fun saveAppLocationProfile(profile: AppLocationProfile) {
        val wasSpoofingActive = isSpoofingActive
        val profiles = appLocationProfiles
            .filterNot { it.packageName == profile.packageName }
            .plus(profile)
        check(
            pref.edit()
                .putString(APP_PROFILES, AppLocationProfileCodec.encode(profiles))
                .commit()
        ) { "Failed to save app location profile" }
        syncForegroundServiceIfActivityChanged(wasSpoofingActive)
    }

    @Synchronized
    fun setAppLocation(packageName: String, start: Boolean, latitude: Double? = null, longitude: Double? = null) {
        val profile = appLocationProfiles.firstOrNull { it.packageName == packageName }
            ?: throw IllegalArgumentException("No location profile for $packageName")
        saveAppLocationProfile(
            profile.copy(
                started = start,
                latitude = latitude ?: profile.latitude,
                longitude = longitude ?: profile.longitude
            )
        )
    }

    fun setAppLocations(packageNames: Set<String>, latitude: Double, longitude: Double) {
        applyLocations(packageNames, false, latitude, longitude)
    }

    @Synchronized
    fun applyLocations(packageNames: Set<String>, includeSystem: Boolean, latitude: Double, longitude: Double) {
        val profiles = appLocationProfiles
        val updatedProfiles = updatedLocationProfiles(profiles, packageNames, includeSystem, latitude, longitude)
        val wasActive = isSpoofingActive
        try {
            check(commitLocationPreferences(
                pref, APP_PROFILES,
                if (packageNames.isNotEmpty()) AppLocationProfileCodec.encode(updatedProfiles) else null,
                START, LATITUDE, LONGITUDE, includeSystem, latitude.toFloat(), longitude.toFloat()
            )) { "Failed to save locations; previous preferences restored" }
        } finally {
            syncForegroundServiceIfActivityChanged(wasActive)
        }
    }

    @Synchronized
    fun stopAllAppLocations() {
        saveAppLocationProfiles(
            appLocationProfiles.map { profile ->
                if (profile.started) profile.copy(started = false) else profile
            }
        )
    }

    private fun saveAppLocationProfiles(profiles: List<AppLocationProfile>) {
        val wasSpoofingActive = isSpoofingActive
        check(
            pref.edit()
                .putString(APP_PROFILES, AppLocationProfileCodec.encode(profiles))
                .commit()
        ) { "Failed to save app location profiles" }
        syncForegroundServiceIfActivityChanged(wasSpoofingActive)
    }

    @Synchronized
    fun update(start:Boolean, la: Double, ln: Double) {
        val wasSpoofingActive = isSpoofingActive
        pref.edit()
            .putFloat(LATITUDE, la.toFloat())
            .putFloat(LONGITUDE, ln.toFloat())
            .putBoolean(START, start)
            .apply()
        syncForegroundServiceIfActivityChanged(wasSpoofingActive)
    }

    private val isSpoofingActive: Boolean
        get() = isStarted || hasActiveAppProfile

    private fun syncForegroundServiceIfActivityChanged(wasActive: Boolean) {
        if (wasActive != isSpoofingActive) {
            ActiveSpoofingService.sync(gsApp)
        }
    }

    fun registerActiveLocationChangeListener(onChanged: () -> Unit): () -> Unit {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == START || key == LATITUDE || key == LONGITUDE || key == APP_PROFILES) {
                onChanged()
            }
        }
        pref.registerOnSharedPreferenceChangeListener(listener)
        return { pref.unregisterOnSharedPreferenceChangeListener(listener) }
    }

}