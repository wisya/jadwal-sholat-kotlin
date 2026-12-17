package id.my.ionlinestudio.jadwalsholatindonesia.data

import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.*
import org.junit.Test

class PrayerCalculatorTest {
    private val opened = mutableListOf<String>()
    private val schedules = Schedules {
        opened.add(it)
        File("src/main/assets", it).inputStream()
    }
    private val jakarta get() = schedules.search("3191").first()
    private val day = LocalDate.of(2026, 1, 1)

    @Test fun tieredWithoutArchive() {
        assertEquals(522, schedules.cities.size)
        assertEquals(517, schedules.cities.distinctBy { it.latitude to it.longitude }.size)
        val aceh = schedules.search("1101").first()
        assertArrayEquals(intArrayOf(306,316,393,422,758,961,1116,1190),
            Tiered.minutes(aceh, LocalDate.of(2025, 1, 1)))
        assertEquals(Method.TIERED, schedules.get(aceh, Method.TIERED, day)?.source)
        assertEquals(listOf("cities.tsv"), opened)
    }

    @Test fun archiveAndFallback() {
        val result = schedules.get(jakarta, Method.AUTO, day)!!
        assertEquals(Method.STATIC, result.source)
        assertEquals(LocalTime.of(4, 19), result.fajr.toInstant().atZone(jakarta.zone).toLocalTime())
        assertEquals(result.isha, schedules.get(schedules.search("3171").first(), Method.STATIC, day)?.isha)
        val leap = LocalDate.of(2028, 2, 29)
        assertNull(schedules.get(jakarta, Method.STATIC, leap))
        assertEquals(Method.TIERED, schedules.get(jakarta, Method.AUTO, leap)?.source)
        assertEquals(1, opened.count { it == "sihat.bin" })
    }

    @Test fun gpsAndLocalTime() {
        val place = schedules.gps(-7.7862583, 110.36915)!!
        assertEquals(116.74, place.elevation, 0.01)
        assertEquals(294.5, Tiered.qibla(place.latitude, place.longitude), 1.0)
        assertNull(schedules.get(place, Method.STATIC, day))
        assertEquals(Method.TIERED, schedules.get(place, Method.AUTO, day)?.source)
        assertTrue(opened.isEmpty() || "sihat.bin" !in opened)
        val papua = schedules.search("Jayapura").first()
        assertEquals("WIT", papua.zoneLabel)
        val t = schedules.get(papua, Method.TIERED, day)!!
        assertEquals(Prayer.FAJR, t.current(t.fajr.time))
        assertEquals(Prayer.SUNRISE, t.next(t.fajr.time))
        assertNull(t.next(t.isha.time))
        assertEquals(day, t.fajr.toInstant().atZone(papua.zone).toLocalDate())
    }
}
