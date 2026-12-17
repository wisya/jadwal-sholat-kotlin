package id.my.ionlinestudio.jadwalsholatindonesia.data

import android.content.Context
import android.content.SharedPreferences

enum class AppThemeMode {
    SYSTEM, DARK, LIGHT
}


class LocationPreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    val schedules = repository(context.applicationContext)
    val method get() = Method.entries.firstOrNull { it.name == prefs.getString("method", null) } ?: Method.TIERED
    fun saveMethod(value: Method) = prefs.edit().putString("method", value.name).apply()
    fun hasLocation() = prefs.contains(KEY_LAT)

    fun saveLocation(place: UserLocation) = with(place) {
        prefs.edit().apply {
            putString("city_id", id)
            putString("zone", timezone)
            putLong(KEY_LAT, java.lang.Double.doubleToRawLongBits(latitude))
            putLong(KEY_LNG, java.lang.Double.doubleToRawLongBits(longitude))
            putString(KEY_CITY, cityName)
            putLong(KEY_ELEVATION, java.lang.Double.doubleToRawLongBits(elevation))
            apply()
        }
    }

    fun getLocation(): UserLocation {
        val id = if (hasLocation()) prefs.getString("city_id", null) else "3471"
        if (id != null) schedules.cities.find { it.id == id }?.let { return it }
        val lat = getDoubleOrDefault(KEY_LAT, DEFAULT_LAT)
        val lng = getDoubleOrDefault(KEY_LNG, DEFAULT_LNG)
        val city = prefs.getString(KEY_CITY, DEFAULT_CITY) ?: DEFAULT_CITY
        val elevation = getDoubleOrDefault(KEY_ELEVATION, 0.0)
        val zone = prefs.getString("zone", null) ?: schedules.gps(lat, lng)?.timezone ?: "Asia/Jakarta"
        return UserLocation(lat, lng, city, elevation, timezone = zone)
    }

    private fun getDoubleOrDefault(key: String, default: Double): Double {
        if (!prefs.contains(key)) return default
        return try {
            java.lang.Double.longBitsToDouble(prefs.getLong(key, java.lang.Double.doubleToRawLongBits(default)))
        } catch (e: ClassCastException) {
            // Handle backwards compatibility if previously saved as Float
            prefs.getFloat(key, default.toFloat()).toDouble()
        }
    }

    fun saveThemeMode(mode: AppThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
    }

    fun getThemeMode(): AppThemeMode {
        val modeStr = prefs.getString(KEY_THEME_MODE, null)
        if (modeStr != null) {
            return try {
                AppThemeMode.valueOf(modeStr)
            } catch (e: Exception) {
                AppThemeMode.SYSTEM
            }
        }
        // Fallback for older boolean preference
        if (prefs.contains(KEY_DARK_THEME)) {
            return if (prefs.getBoolean(KEY_DARK_THEME, true)) AppThemeMode.DARK else AppThemeMode.LIGHT
        }
        return AppThemeMode.SYSTEM
    }

    companion object {
        private var shared: Schedules? = null
        @Synchronized
        private fun repository(app: Context): Schedules =
            shared ?: Schedules { app.assets.open(it) }.also { shared = it }

        private const val PREFS_NAME = "jadwal_sholat_prefs"
        private const val KEY_LAT = "latitude"
        private const val KEY_LNG = "longitude"
        private const val KEY_CITY = "city_name"
        private const val KEY_ELEVATION = "elevation"
        private const val KEY_DARK_THEME = "is_dark_theme"
        private const val KEY_THEME_MODE = "theme_mode"

        const val DEFAULT_LAT = -7.8014
        const val DEFAULT_LNG = 110.3644
        const val DEFAULT_CITY = "Yogyakarta"
    }
}
