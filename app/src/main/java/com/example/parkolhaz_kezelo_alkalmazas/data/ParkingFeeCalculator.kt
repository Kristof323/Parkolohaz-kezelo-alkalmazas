package com.example.parkolhaz_kezelo_alkalmazas.data

object ParkingFeeCalculator {
    const val DEFAULT_HOURLY_RATE = 600
    private const val HOUR_MS = 3_600_000L

    fun calculateFee(parkedMillis: Long, hourlyRate: Int): Int {
        val ms = parkedMillis.coerceAtLeast(0L)
        val hours = maxOf(1L, (ms + HOUR_MS - 1) / HOUR_MS)
        return (hours * hourlyRate).toInt()
    }

    fun formatDuration(parkedMillis: Long): String {
        val minutes = parkedMillis.coerceAtLeast(0L) / 60_000L
        val h = minutes / 60
        val m = minutes % 60
        return if (h > 0) "$h óra $m perc" else "$m perc"
    }
}
