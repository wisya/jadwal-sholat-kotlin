package id.my.ionlinestudio.jadwalsholatindonesia.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class PrayerCalculatorTest {

    @Test
    fun testGetParameters_defaultElevation() {
        val params = PrayerCalculator.getParameters(0.0)
        assertEquals(20.0, params.fajrAngle, 0.01)
        assertEquals(18.0, params.ishaAngle, 0.01)
        assertEquals(2, params.adjustments.fajr)
        assertEquals(-2, params.adjustments.sunrise)
        assertEquals(2, params.adjustments.dhuhr)
        assertEquals(2, params.adjustments.asr)
        assertEquals(2, params.adjustments.maghrib)
        assertEquals(2, params.adjustments.isha)
    }

    @Test
    fun testGetParameters_withElevation() {
        // Elevation = 100 mdpl -> dipAngle = 0.0347 * sqrt(100) = 0.347 -> elevationCorrection = round(0.347 * 4) = 1
        val params = PrayerCalculator.getParameters(100.0)
        assertEquals(-2 - 1, params.adjustments.sunrise)
        assertEquals(2 + 1, params.adjustments.maghrib)
    }

    @Test
    fun testCalculatePrayerTimes_returnsValidTimes() {
        val prayerTimes = PrayerCalculator.calculatePrayerTimes(
            latitude = -7.8014,
            longitude = 110.3644,
            elevation = 0.0
        )
        assertNotNull(prayerTimes.fajr)
        assertNotNull(prayerTimes.sunrise)
        assertNotNull(prayerTimes.dhuhr)
        assertNotNull(prayerTimes.asr)
        assertNotNull(prayerTimes.maghrib)
        assertNotNull(prayerTimes.isha)
    }

    @Test
    fun testCalculateQiblaDirection_yogyakarta() {
        val qibla = PrayerCalculator.calculateQiblaDirection(-7.8014, 110.3644)
        // Qibla direction from Yogyakarta is approximately 294.5 degrees
        assertEquals(294.5, qibla, 1.0)
    }
}
