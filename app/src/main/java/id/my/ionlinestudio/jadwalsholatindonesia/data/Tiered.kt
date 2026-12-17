package id.my.ionlinestudio.jadwalsholatindonesia.data

import java.time.LocalDate
import java.time.ZoneId
import java.util.Date
import kotlin.math.*

data class UserLocation(
    val latitude: Double, val longitude: Double, val cityName: String, val elevation: Double,
    val id: String? = null, val timezone: String = "Asia/Jakarta",
    val province: String = "", val alias: String = ""
) {
    val zone get() = ZoneId.of(timezone)
    val zoneLabel get() = when (timezone) {
        "Asia/Makassar" -> "WITA"
        "Asia/Jayapura" -> "WIT"
        else -> "WIB"
    }
}

enum class Method { TIERED, AUTO, STATIC }
enum class Prayer(val label: String, val index: Int, val alarmId: Int?) {
    FAJR("Subuh", 1, 100), SUNRISE("Syuruq", 2, null), DHUHR("Dzuhur", 4, 200),
    ASR("Ashar", 5, 300), MAGHRIB("Maghrib", 6, 400), ISHA("Isya", 7, 500)
}

class PrayerTimes(val place: UserLocation, val day: LocalDate, minutes: IntArray, val source: Method) {
    private val midnight = day.atStartOfDay(place.zone).toInstant().toEpochMilli()
    private val times = minutes.map { Date(midnight + it * 60000L) }
    operator fun get(prayer: Prayer) = times[prayer.index]
    val fajr get() = times[1]
    val sunrise get() = times[2]
    val dhuhr get() = times[4]
    val asr get() = times[5]
    val maghrib get() = times[6]
    val isha get() = times[7]
    fun next(now: Long) = Prayer.entries.firstOrNull { this[it].time > now }
    fun current(now: Long) = Prayer.entries.lastOrNull { this[it].time <= now }
}

object Tiered {
    private const val RAD = PI / 180
    private fun sine(x: Double) = sin(x * RAD)
    private fun cosine(x: Double) = cos(x * RAD)
    private fun wrap(x: Double) = x - 360 * floor(x / 360)
    private data class Sun(val dec: Double, val equation: Double)

    private fun sun(jd: Double): Sun {
        val d = jd - 2451545
        val g = wrap(357.529 + 0.98560028 * d)
        val q = wrap(280.459 + 0.98564736 * d)
        val l = q + 1.915 * sine(g) + 0.020 * sine(2 * g)
        val e = 23.439 - 0.00000036 * d
        val ra = atan2(cosine(e) * sine(l), cosine(l)) / RAD / 15
        val diff = q / 15 - ra
        return Sun(asin(sine(e) * sine(l)) / RAD, diff - 24 * round(diff / 24))
    }

    // Local minutes in SIHAT order, including Imsak and Dhuha.
    fun minutes(place: UserLocation, day: LocalDate): IntArray {
        val lat = place.latitude
        val zone = day.atStartOfDay(place.zone).offset.totalSeconds / 3600.0
        val jd = day.toEpochDay() + 2440587.5
        val start = sun(jd)
        fun noon(s: Sun) = 12 + zone - place.longitude / 15 - s.equation
        fun at(hour: Double) = sun(jd + (hour - zone) / 24)
        fun angle(dec: Double, altitude: Double): Double {
            val ratio = (sine(altitude) - sine(lat) * sine(dec)) / (cosine(lat) * cosine(dec))
            return acos(ratio.coerceIn(-1.0, 1.0)) / RAD / 15
        }
        fun crossing(altitude: Double, sign: Int): Double {
            val event = at(noon(start) + sign * angle(start.dec, altitude))
            return noon(event) + sign * angle(event.dec, altitude)
        }
        val horizon = when (place.id) {
            "1203", "1307", "1376" -> -1.0
            "3271", "5313" -> -2.0
            else -> if (place.elevation >= 500) -2.0 else -1.0
        }
        val twilight = if (place.elevation >= 1750) 1.0 else 0.0
        val shadow = 1 + tan(abs(lat - start.dec) * RAD)
        fun up(hour: Double) = ceil(hour * 60).toInt() + 2
        val fajr = up(crossing(-20 - twilight, -1))
        return intArrayOf(fajr - 10, fajr, floor(crossing(horizon, -1) * 60).toInt() - 2,
            up(crossing(4.5, -1)), up(noon(at(noon(start)))) + 1,
            up(crossing(atan(1 / shadow) / RAD, 1)), up(crossing(horizon, 1)),
            up(crossing(-18 - twilight, 1)))
    }

    fun qibla(lat: Double, lng: Double): Double {
        val delta = 39.8262 - lng
        val y = sine(delta) * cosine(21.4225)
        val x = cosine(lat) * sine(21.4225) - sine(lat) * cosine(21.4225) * cosine(delta)
        return wrap(atan2(y, x) / RAD)
    }
}
