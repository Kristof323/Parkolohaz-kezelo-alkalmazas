package com.example.parkolhaz_kezelo_alkalmazas.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class ParkingDatabaseHelper private constructor(context: Context) :
    SQLiteOpenHelper(context, "parking.db", null, 1) {

    companion object {
        private const val TABLE = "parking"

        @Volatile
        private var instance: ParkingDatabaseHelper? = null

        fun getInstance(context: Context): ParkingDatabaseHelper =
            instance ?: synchronized(this) {
                instance ?: ParkingDatabaseHelper(context.applicationContext).also { instance = it }
            }
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE $TABLE (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "plate TEXT NOT NULL, " +
                "arrival_time INTEGER NOT NULL, " +
                "departure_time INTEGER, " +
                "fee INTEGER)"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE")
        onCreate(db)
    }

    fun isPlateParked(plate: String): Boolean =
        readableDatabase.rawQuery(
            "SELECT 1 FROM $TABLE WHERE plate = ? AND departure_time IS NULL",
            arrayOf(plate)
        ).use { it.moveToFirst() }

    fun insertArrival(plate: String, arrivalMillis: Long): Long {
        val cv = ContentValues().apply {
            put("plate", plate)
            put("arrival_time", arrivalMillis)
            putNull("departure_time")
            putNull("fee")
        }
        return writableDatabase.insert(TABLE, null, cv)
    }

    fun getActiveCars(): List<ParkingRecord> =
        query("departure_time IS NULL", "arrival_time ASC")

    fun getHistory(): List<ParkingRecord> =
        query("departure_time IS NOT NULL", "departure_time DESC")

    fun recordDeparture(id: Int, departureMillis: Long, fee: Int): Int {
        val cv = ContentValues().apply {
            put("departure_time", departureMillis)
            put("fee", fee)
        }
        return writableDatabase.update(
            TABLE, cv, "id = ? AND departure_time IS NULL", arrayOf(id.toString())
        )
    }

    fun deleteHistoryRecord(id: Int): Int =
        writableDatabase.delete(
            TABLE, "id = ? AND departure_time IS NOT NULL", arrayOf(id.toString())
        )

    private fun query(where: String, order: String): List<ParkingRecord> {
        val list = mutableListOf<ParkingRecord>()
        readableDatabase.query(TABLE, null, where, null, null, null, order).use { c ->
            val iId = c.getColumnIndexOrThrow("id")
            val iPlate = c.getColumnIndexOrThrow("plate")
            val iArr = c.getColumnIndexOrThrow("arrival_time")
            val iDep = c.getColumnIndexOrThrow("departure_time")
            val iFee = c.getColumnIndexOrThrow("fee")
            while (c.moveToNext()) {
                list.add(
                    ParkingRecord(
                        id = c.getInt(iId),
                        plate = c.getString(iPlate),
                        arrivalTime = c.getLong(iArr),
                        departureTime = if (c.isNull(iDep)) null else c.getLong(iDep),
                        fee = if (c.isNull(iFee)) null else c.getInt(iFee)
                    )
                )
            }
        }
        return list
    }
}
