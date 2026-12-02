package com.example.parkolhaz_kezelo_alkalmazas.ui

import android.content.Context
import com.example.parkolhaz_kezelo_alkalmazas.data.ParkingFeeCalculator

class ParkingSettings(context: Context) {
    private val prefs =
        context.applicationContext.getSharedPreferences("parking_settings", Context.MODE_PRIVATE)

    var hourlyRate: Int
        get() = prefs.getInt("hourly_rate", ParkingFeeCalculator.DEFAULT_HOURLY_RATE)
        set(value) {
            require(value > 0)
            prefs.edit().putInt("hourly_rate", value).apply()
        }
}
