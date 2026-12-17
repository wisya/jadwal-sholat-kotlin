package id.my.ionlinestudio.jadwalsholatindonesia

import id.my.ionlinestudio.jadwalsholatindonesia.data.Prayer
import org.junit.Assert.*
import org.junit.Test

class AlarmIdentityTest {
    @Test fun stableIdsAcrossUpgrades() {
        assertNull(Prayer.SUNRISE.alarmId)
        assertEquals(listOf(100, 200, 300, 400, 500), listOf(
            Prayer.FAJR, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA
        ).map { it.alarmId })
    }
}
