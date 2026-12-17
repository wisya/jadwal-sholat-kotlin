package id.my.ionlinestudio.jadwalsholatindonesia.ui

// Keep the accumulated turns so animation follows the short arc across north.
internal fun nearestHeading(previous: Float, reading: Float): Float {
    if (!reading.isFinite()) return previous
    val delta = (reading - previous) % 360f
    return previous + when {
        delta > 180f -> delta - 360f
        delta < -180f -> delta + 360f
        else -> delta
    }
}
