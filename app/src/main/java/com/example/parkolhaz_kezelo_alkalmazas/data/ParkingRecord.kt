package com.example.parkolhaz_kezelo_alkalmazas.data

/** Egy parkolási eseményを記録: aktív parkolás vagy tört előzmény. */
data class ParkingRecord(
    val id: Int = -1,
    val plate: String,
    val arrivalTime: Long,
    val departureTime: Long? = null,
    val fee: Int? = null
) {
    val isActive: Boolean get() = departureTime == null
}
