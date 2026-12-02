package com.example.parkolhaz_kezelo_alkalmazas.ui

import android.content.Context
import android.content.SharedPreferences
import com.example.parkolhaz_kezelo_alkalmazas.data.ParkingDatabaseHelper
import com.example.parkolhaz_kezelo_alkalmazas.data.ParkingFeeCalculator

/** Üzleti állapot: adatbázis, SharedPreferences óradíj, alapértékek. */
class ParkingUiState private constructor(context: Context) {

    val db: ParkingDatabaseHelper = ParkingDatabaseHelper.getInstance(context)

    private val prefs: SharedPreferences =
        context.getSharedPreferences("com.example.parkolhaz_kezelo_alkalmazas.prefs", Context.MODE_PRIVATE)

    /** Óradíj Ft/óra, SharedPreferences-ben tárolva, alapértelmezetten 600. */
    var hourlyRate: Int
        get() = prefs.getInt("hourly_rate", ParkingFeeCalculator.DEFAULT_HOURLY_RATE).coerceAtLeast(1)
        set(value) {
            require(value >= 1) { "Óradíjnak pozitív egész számnak kell lennie" }
            prefs.edit().putInt("hourly_rate", value).apply()
        }

    companion object {
        @Volatile private var instance: ParkingUiState? = null

        fun get(context: Context): ParkingUiState {
            return instance ?: synchronized(this) {
                instance ?: ParkingUiState(context.applicationContext).also { instance = it }
            }
        }
    }
}
