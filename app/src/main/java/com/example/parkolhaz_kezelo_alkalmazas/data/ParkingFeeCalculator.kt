package com.example.parkolhaz_kezelo_alkalmazas.data

import kotlin.math.max

/** Parkolási díjszabás: óradíj, megkezdett órak kiszámítása. */
object ParkingFeeCalculator {
    /** Alapértelmezett óradíj: 600 Ft / óra. */
    const val DEFAULT_HOURLY_RATE = 600

    /**
     * Fizetendő összeg = megkezdett órák száma × óradíj.
     * Minimum 1 óra fizetendő (akár rövidebb parkolásnál is).
     * Pl. 15 perc → 600, 60 perc → 600, 61 perc → 1200, 125 perc → 1800 Ft.
     */
    fun calculateFee(parkedMinutes: Long, hourlyRate: Int): Int {
        val startedHours = max(1, ((parkedMinutes + 59) / 60).toInt())
        return startedHours * hourlyRate
    }

    fun formatDuration(parkedMinutes: Long): String {
        val hours = parkedMinutes / 60
        val minutes = parkedMinutes % 60
        return if (hours > 0) "${hours} óra ${minutes} perc" else "$minutes perc"
    }
}
