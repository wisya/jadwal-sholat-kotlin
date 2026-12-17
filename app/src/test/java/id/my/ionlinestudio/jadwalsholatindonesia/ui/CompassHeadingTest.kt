package id.my.ionlinestudio.jadwalsholatindonesia.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class CompassHeadingTest {
    @Test fun northCrossings() {
        assertEquals(360f, nearestHeading(359f, 0f), 0f)
        assertEquals(-1f, nearestHeading(0f, 359f), 0f)
        assertEquals(1f, nearestHeading(-1f, 1f), 0f)
    }

    @Test fun signedSensorCrossesSouth() {
        assertEquals(181f, nearestHeading(179f, -179f), 0f)
        assertEquals(-181f, nearestHeading(-179f, 179f), 0f)
    }

    @Test fun multipleTurnsAndReturnToStatic() {
        for (direction in listOf(1, -1)) {
            var heading = 0f
            for (i in 1..1081) {
                val angle = i * direction
                heading = nearestHeading(heading, (angle % 360).toFloat())
                assertEquals(angle.toFloat(), heading, 0f)
            }
            assertEquals(1080f * direction, nearestHeading(heading, 0f), 0f)
        }
    }

    @Test fun jitterAndInvalidSamples() {
        var heading = 0f
        repeat(100) {
            heading = nearestHeading(heading, 359.9f)
            assertEquals(-0.1f, heading, 0.001f)
            heading = nearestHeading(heading, 0.1f)
            assertEquals(0.1f, heading, 0.001f)
        }
        assertEquals(heading, nearestHeading(heading, Float.NaN), 0f)
    }
}
