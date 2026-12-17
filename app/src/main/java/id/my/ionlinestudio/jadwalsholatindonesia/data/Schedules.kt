package id.my.ionlinestudio.jadwalsholatindonesia.data

import java.io.DataInputStream
import java.io.InputStream
import java.time.LocalDate
import kotlin.math.*

class Schedules(private val open: (String) -> InputStream) {
    val cities by lazy {
        open("cities.tsv").bufferedReader().useLines { lines ->
            lines.map { line ->
                val c = line.split('\t')
                UserLocation(c[2].toDouble(), c[3].toDouble(), c[1], c[4].toDouble(),
                    c[0], c[5], c[6], c[7])
            }.toList()
        }
    }

    fun search(query: String): List<UserLocation> {
        val key = query.trim().uppercase().replaceFirst("KABUPATEN ", "KAB. ")
        if (key.isEmpty()) return emptyList()
        return cities.filter {
            it.id == key || key in it.cityName || key in it.alias || key in it.province
        }.sortedByDescending { it.cityName == "KOTA $key" || it.cityName == key }
    }

    fun gps(lat: Double, lng: Double): UserLocation? {
        fun distance(c: UserLocation): Double {
            val a = sin(Math.toRadians(c.latitude - lat) / 2).pow(2) +
                cos(Math.toRadians(lat)) * cos(Math.toRadians(c.latitude)) *
                sin(Math.toRadians(c.longitude - lng) / 2).pow(2)
            return 12742 * asin(sqrt(a.coerceIn(0.0, 1.0)))
        }
        val near = cities.minBy { distance(it) }
        if (distance(near) > 300) return null
        return UserLocation(lat, lng, "GPS · dekat " + near.cityName, near.elevation, null, near.timezone)
    }

    private var cachedId = -1
    private var records = emptyMap<Long, IntArray>()

    @Synchronized
    private fun lookup(code: Int, day: LocalDate): IntArray? {
        val id = if (code in 3171..3175) 3191 else code
        if (cachedId != id) {
            records = open("sihat.bin").use { stream ->
                val input = DataInputStream(stream)
                var skip = 0
                var count = 0
                repeat(input.readInt()) {
                    val key = input.readInt()
                    val size = input.readInt()
                    if (key == id) count = size else if (count == 0) skip += size * 20
                }
                if (count == 0) return@use emptyMap()
                check(input.skipBytes(skip) == skip)
                val data = DataInputStream(input.buffered())
                buildMap {
                    repeat(count) {
                        put(data.readInt().toLong(), IntArray(8) { data.readUnsignedShort() })
                    }
                }
            }
            cachedId = id
        }
        return records[day.toEpochDay()]
    }

    fun get(place: UserLocation, method: Method, day: LocalDate): PrayerTimes? {
        if (method != Method.TIERED && place.id != null) {
            lookup(place.id.toInt(), day)?.let { return PrayerTimes(place, day, it, Method.STATIC) }
        }
        if (method == Method.STATIC) return null
        return PrayerTimes(place, day, Tiered.minutes(place, day), Method.TIERED)
    }
}
