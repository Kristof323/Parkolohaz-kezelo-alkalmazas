package com.example.parkolhaz_kezelo_alkalmazas.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.DatabaseUtils
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.util.Locale

/**
 * SQLite-adatbázis a parkolóhoz.
 * Fájl: parking.db, tábla: parking.
 * Aktuálisan parkoló autók: departure_time IS NULL, fee IS NULL.
 * Előzmények: departure_time IS NOT NULL, fee IS NOT NULL.
 */
class ParkingDatabaseHelper private constructor(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        const val DATABASE_NAME = "parking.db"
        const val DATABASE_VERSION = 1

        const val TABLE = "parking"
        const val COLUMN_ID = "id"
        const val COLUMN_PLATE = "plate"
        const val COLUMN_ARRIVAL_TIME = "arrival_time"
        const val COLUMN_DEPARTURE_TIME = "departure_time"
        const val COLUMN_FEE = "fee"

        private const val CREATE_TABLE =
            "CREATE TABLE $TABLE (" +
                "$COLUMN_ID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "$COLUMN_PLATE TEXT NOT NULL, " +
                "$COLUMN_ARRIVAL_TIME INTEGER NOT NULL, " +
                "$COLUMN_DEPARTURE_TIME INTEGER, " +
                "$COLUMN_FEE INTEGER" +
                ")"

        @Volatile private var instance: ParkingDatabaseHelper? = null

        fun getInstance(context: Context): ParkingDatabaseHelper {
            return instance ?: synchronized(this) {
                instance ?: ParkingDatabaseHelper(context.applicationContext).also { instance = it }
            }
        }
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(CREATE_TABLE)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE")
        onCreate(db)
    }

    /** Új aktív parkolás beszúrása. Visszaadja az új rekord azonosítóját. */
    fun insertArrival(plate: String, arrivalTimeMillis: Long): Long {
        val db = writableDatabase
        return db.insert(TABLE, null, contentValues(plate, arrivalTimeMillis)).also { db.close() }
    }

    /** Aktuálisan parkoló autók lekérése. */
    fun getActiveCars(): List<ParkingRecord> = queryRecords("$COLUMN_DEPARTURE_TIME IS NULL")

    /** Már távozott autók előzményei, legrégebben távol először. */
    fun getHistory(): List<ParkingRecord> =
        queryRecords("$COLUMN_DEPARTURE_TIME IS NOT NULL ORDER BY $COLUMN_DEPARTURE_TIME DESC")

    /** Igaz, ha a rendszámmal ellátó autó jelenleg parkol. */
    fun isPlateParked(plate: String): Boolean {
        val db = readableDatabase
        val count = DatabaseUtils.queryNumEntries(
            db, TABLE, "$COLUMN_PLATE = ? AND $COLUMN_DEPARTURE_TIME IS NULL", arrayOf(plate)
        )
        db.close()
        return count > 0
    }

    /**
     * Távozás rögtezése. A departure_time és a fee az id-hoz tartozó, még parkoló rekordra
     * kerüljenek csak akkor ha még nem távozott (departure_time IS NULL).
     * Visszaadja a módosított sorok számát.
     */
    fun recordDeparture(id: Int, departureTimeMillis: Long, fee: Int): Int {
        val db = writableDatabase
        val updated = db.update(
            TABLE,
            contentValues(
                plate = null,
                arrivalTimeMillis = null,
                departureTimeMillis = departureTimeMillis,
                fee = fee
            ),
            "$COLUMN_ID = ? AND $COLUMN_DEPARTURE_TIME IS NULL",
            arrayOf(id.toString())
        ).also { db.close() }
        return updated
    }

    /**
     * Előzménybejegyzés törlése. Csak már távozott autók törlődnek (departure_time IS NOT NULL),
     * aktív parkolás soha nem törölhető ezzel a módszerrel.
     */
    fun deleteHistoryRecord(id: Int): Int {
        val db = writableDatabase
        return db.delete(
            TABLE,
            "$COLUMN_ID = ? AND $COLUMN_DEPARTURE_TIME IS NOT NULL",
            arrayOf(id.toString())
        ).also { db.close() }
    }

    private fun queryRecords(whereClause: String): List<ParkingRecord> {
        val db = readableDatabase
        val cursor = db.query(
            TABLE,
            null,
            whereClause,
            null,
            null,
            null,
            "$COLUMN_ARRIVAL_TIME ASC"
        )
        val records = mutableListOf<ParkingRecord>()
        try {
            while (cursor.moveToNext()) {
                records.add(cursorToRecord(cursor))
            }
        } finally {
            cursor.close()
            db.close()
        }
        return records
    }

    private fun cursorToRecord(cursor: Cursor): ParkingRecord {
        val id = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_ID))
        val plate = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_PLATE))
        val arrivalTime = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_ARRIVAL_TIME))
        val departureTime = if (cursor.isNull(cursor.getColumnIndexOrThrow(COLUMN_DEPARTURE_TIME))) {
            null
        } else {
            cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_DEPARTURE_TIME))
        }
        val fee = if (cursor.isNull(cursor.getColumnIndexOrThrow(COLUMN_FEE))) {
            null
        } else {
            cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_FEE))
        }
        return ParkingRecord(id, plate, arrivalTime, departureTime, fee)
    }

    private fun contentValues(
        plate: String? = null,
        arrivalTimeMillis: Long? = null,
        departureTimeMillis: Long? = null,
        fee: Int? = null
    ): ContentValues {
        val values = ContentValues()
        if (plate != null) values.put(COLUMN_PLATE, plate)
        if (arrivalTimeMillis != null) values.put(COLUMN_ARRIVAL_TIME, arrivalTimeMillis)
        if (departureTimeMillis != null) values.put(COLUMN_DEPARTURE_TIME, departureTimeMillis)
        if (fee != null) values.put(COLUMN_FEE, fee)
        return values
    }
}
