package io.github.jqssun.gpssetter.xposed
import de.robv.android.xposed.XSharedPreferences
import io.github.jqssun.gpssetter.BuildConfig
import io.github.jqssun.gpssetter.utils.AppLocationProfile
import io.github.jqssun.gpssetter.utils.AppLocationProfileCodec
import io.github.jqssun.gpssetter.utils.isAnyLocationTargetActive

class Xshare {

    private val xPref: XSharedPreferences by lazy {
        XSharedPreferences(BuildConfig.APPLICATION_ID, "${BuildConfig.APPLICATION_ID}_prefs")
    }

    private fun pref(): XSharedPreferences = xPref

    fun reload() {
        pref().reload()
    }

    val isStarted : Boolean
    get() = pref().getBoolean(
        "start",
        false
    )

    val isSeparateControlEnabled: Boolean
        get() = pref().getBoolean("separate_control", false)

    fun appLocationProfile(packageName: String): AppLocationProfile? =
        if (!isSeparateControlEnabled) {
            null
        } else {
            appLocationProfiles.firstOrNull {
                it.packageName == packageName && it.enabled && it.started
            }
        }

    val getLat: Double
    get() = pref().getFloat(
        "latitude",
        45.0000000.toFloat()
    ).toDouble()


    val getLng : Double
    get() = pref().getFloat(
        "longitude",
        0.0000000.toFloat()
    ).toDouble()

    val isHookedSystem : Boolean
    get() = pref().getBoolean(
        "system_hooked",
        true
    )

    val isRandomPosition :Boolean
    get() = pref().getBoolean(
        "random_position",
        false
    )

    val isAccuracySpoofingEnabled: Boolean
        get() = pref().getBoolean("accuracy_spoofing", true)

    val isRawGnssDataBlockingEnabled: Boolean
        get() = pref().getBoolean("block_raw_gnss_data", false)

    private val appLocationProfiles: List<AppLocationProfile>
        get() = AppLocationProfileCodec.decode(pref().getString("app_location_profiles", null))

    val isAnySpoofingActive: Boolean
        get() = isAnyLocationTargetActive(
            systemStarted = isStarted,
            separateControlEnabled = isSeparateControlEnabled,
            profiles = appLocationProfiles
        )

    val randomPositionRadius: Double
        get() = pref().getString("random_position_radius", "0.5")
            ?.toDoubleOrNull()
            ?.takeIf { it.isFinite() }
            ?.coerceIn(0.1, 50.0)
            ?: 0.1

    internal val accuracyRange: AccuracyRange
        get() = AccuracyRange.parse(pref().getString("accuracy_level", AccuracyRange.DEFAULT_VALUE))
            ?: AccuracyRange.DEFAULT

}