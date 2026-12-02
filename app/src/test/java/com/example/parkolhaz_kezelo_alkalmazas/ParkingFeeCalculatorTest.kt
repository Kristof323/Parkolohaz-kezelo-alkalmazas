package com.example.parkolhaz_kezelo_alkalmazas

import com.example.parkolhaz_kezelo_alkalmazas.data.ParkingFeeCalculator
import org.junit.Assert.assertEquals
import org.junit.Test

class ParkingFeeCalculatorTest {

    @Test
    fun testFeeCalculationsWithDefaultRate() {
        val rate = 600
        val min15 = 15 * 60 * 1000L
        val min60 = 60 * 60 * 1000L
        val min61 = 61 * 60 * 1000L
        val min125 = 125 * 60 * 1000L

        assertEquals(600, ParkingFeeCalculator.calculateFee(min15, rate))
        assertEquals(600, ParkingFeeCalculator.calculateFee(min60, rate))
        assertEquals(1200, ParkingFeeCalculator.calculateFee(min61, rate))
        assertEquals(1800, ParkingFeeCalculator.calculateFee(min125, rate))
    }

    @Test
    fun testFeeCalculationsWithCustomRate() {
        val rate = 800
        val min15 = 15 * 60 * 1000L
        val min61 = 61 * 60 * 1000L

        assertEquals(800, ParkingFeeCalculator.calculateFee(min15, rate))
        assertEquals(1600, ParkingFeeCalculator.calculateFee(min61, rate))
    }

    @Test
    fun testFormatDuration() {
        assertEquals("15 perc", ParkingFeeCalculator.formatDuration(15 * 60 * 1000L))
        assertEquals("1 óra 0 perc", ParkingFeeCalculator.formatDuration(60 * 60 * 1000L))
        assertEquals("1 óra 1 perc", ParkingFeeCalculator.formatDuration(61 * 60 * 1000L))
        assertEquals("2 óra 5 perc", ParkingFeeCalculator.formatDuration(125 * 60 * 1000L))
    }
}
