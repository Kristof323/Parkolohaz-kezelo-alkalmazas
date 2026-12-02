package com.example.parkolhaz_kezelo_alkamazas

import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.database.Cursor
import android.database.DatabaseUtils
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.icons.default.ArrowBack
import androidx.compose.material3.icons.default.Delete
import androidx.compose.material3.icons.default.History
import androidx.compose.material3.icons.default.Logout
import androidx.compose.material3.icons.default.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardOptions
import androidx.compose.ui.text.input.TextCapitalization
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

// ============================================================================
// ADATOSZTÁLY
// ============================================================================

data class ParkingRecord(
    val id: Int = -1,
    val plate: String,
    val arrivalTime: Long,
    val departureTime: Long? = null,
    val fee: Int? = null
) {
    val isActive: Boolean get() = departureTime == null
}

// ============================================================================
// DÍJSZABÁS
// ============================================================================

object ParkingFeeCalculator {
    const val DEFAULT_HOURLY_RATE = 600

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

// ============================================================================
// ADATBÁZIS SEGÉD (parking.db, tábla: parking)
// ============================================================================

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

    fun insertArrival(plate: String, arrivalTimeMillis: Long): Long {
        val db = writableDatabase
        val id = db.insert(TABLE, null, contentValues(plate, arrivalTimeMillis))
        db.close()
        return id
    }

    fun getActiveCars(): List<ParkingRecord> = queryRecords("$COLUMN_DEPARTURE_TIME IS NULL")

    fun getHistory(): List<ParkingRecord> =
        queryRecords("$COLUMN_DEPARTURE_TIME IS NOT NULL ORDER BY $COLUMN_DEPARTURE_TIME DESC")

    fun isPlateParked(plate: String): Boolean {
        val db = readableDatabase
        val count = DatabaseUtils.queryNumEntries(
            db, TABLE, "$COLUMN_PLATE = ? AND $COLUMN_DEPARTURE_TIME IS NULL", arrayOf(plate)
        )
        db.close()
        return count > 0
    }

    fun recordDeparture(id: Int, departureTimeMillis: Long, fee: Int): Int {
        val db = writableDatabase
        val updated = db.update(
            TABLE,
            contentValues(departureTimeMillis = departureTimeMillis, fee = fee),
            "$COLUMN_ID = ? AND $COLUMN_DEPARTURE_TIME IS NULL",
            arrayOf(id.toString())
        )
        db.close()
        return updated
    }

    fun deleteHistoryRecord(id: Int): Int {
        val db = writableDatabase
        val rows = db.delete(
            TABLE,
            "$COLUMN_ID = ? AND $COLUMN_DEPARTURE_TIME IS NOT NULL",
            arrayOf(id.toString())
        )
        db.close()
        return rows
    }

    private fun queryRecords(whereClause: String): List<ParkingRecord> {
        val db = readableDatabase
        val cursor = db.query(
            TABLE, null, whereClause, null, null, null, "$COLUMN_ARRIVAL_TIME ASC"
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
        val depIdx = cursor.getColumnIndexOrThrow(COLUMN_DEPARTURE_TIME)
        val departureTime = if (cursor.isNull(depIdx)) null else cursor.getLong(depIdx)
        val feeIdx = cursor.getColumnIndexOrThrow(COLUMN_FEE)
        val fee = if (cursor.isNull(feeIdx)) null else cursor.getInt(feeIdx)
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

// ============================================================================
// ÜZLETI ÁLLAPOT (SharedPreferences óradíj)
// ============================================================================

class ParkingUiState private constructor(context: Context) {

    val db: ParkingDatabaseHelper = ParkingDatabaseHelper.getInstance(context)

    private val prefs: SharedPreferences =
        context.getSharedPreferences("com.example.parkolhaz_kezelo_alkamazas.prefs", Context.MODE_PRIVATE)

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

// ============================================================================
// FIZETÉSI BIZONYLAT ACTIVITY
// ============================================================================

class ReceiptActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ParkolóhazkezeloalkalmazasTheme {
                ReceiptScreen(
                    plate = intent.getStringExtra(EXTRA_PLATE) ?: "",
                    arrivalTime = intent.getLongExtra(EXTRA_ARRIVAL_TIME, 0),
                    departureTime = intent.getLongExtra(EXTRA_DEPARTURE_TIME, 0),
                    parkedMinutes = intent.getLongExtra(EXTRA_PARKED_MINUTES, 0),
                    fee = intent.getIntExtra(EXTRA_FEE, 0),
                    onBack = { finish() }
                )
            }
        }
    }

    companion object {
        const val EXTRA_PLATE = "extra_plate"
        const val EXTRA_ARRIVAL_TIME = "extra_arrival_time"
        const val EXTRA_DEPARTURE_TIME = "extra_departure_time"
        const val EXTRA_PARKED_MINUTES = "extra_parked_minutes"
        const val EXTRA_FEE = "extra_fee"

        fun newIntent(
            context: Context,
            plate: String,
            arrivalTime: Long,
            departureTime: Long,
            parkedMinutes: Long,
            fee: Int
        ): Intent {
            return Intent(context, ReceiptActivity::class.java).apply {
                putExtra(EXTRA_PLATE, plate)
                putExtra(EXTRA_ARRIVAL_TIME, arrivalTime)
                putExtra(EXTRA_DEPARTURE_TIME, departureTime)
                putExtra(EXTRA_PARKED_MINUTES, parkedMinutes)
                putExtra(EXTRA_FEE, fee)
            }
        }
    }
}

@Composable
fun ReceiptScreen(
    plate: String,
    arrivalTime: Long,
    departureTime: Long,
    parkedMinutes: Long,
    fee: Int,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val df = SimpleDateFormat("HH:mm", Locale.getDefault())

    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TopAppBar(
            title = { Text(text = "Fizetési bizonylat") },
            navigationIcon = IconButton(onClick = onBack) {
                Icon(imageVector = ArrowBack, contentDescription = "Vissza")
            }
        )

        Card(modifier = Modifier.fillMaxWidth(), elevation = 4.dp) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(text = "Fizetési bizonylat", style = MaterialTheme.typography.headlineMedium)
                Text(text = "--------------------------", style = MaterialTheme.typography.bodyMedium)
                Text(text = "Rendszám: $plate")
                Text(text = "Érkezés: ${df.format(Date(arrivalTime))}")
                Text(text = "Távozás: ${df.format(Date(departureTime))}")
                Text(text = "Parkt idő: ${ParkingFeeCalculator.formatDuration(parkedMinutes)}")
                Divider()
                Text(
                    text = "Fizetendő összeg: $fee Ft",
                    style = MaterialTheme.typography.titleLarge
                )
            }
        }

        Button(
            onClick = onBack,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary
            )
        ) {
            Text(text = "Vissza a parkolóhoz")
        }
    }
}

// ============================================================================
// FŐKÉPERNYŐ: BEHÁJTÁS, AKTÍV PARKOLÁSOK, TÁVOZÁS
// ============================================================================

@Composable
fun ParkScreen(
    onNavigateToHistory: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onDepartureConfirmed: (
        plate: String,
        arrivalTime: Long,
        departureTime: Long,
        parkedMinutes: Long,
        fee: Int
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val state = ParkingUiState(LocalContext.current)
    val db = state.db

    var plate by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var activeCars by remember { mutableStateListOf<ParkingRecord>() }
    var departureDialogId by remember { mutableStateOf<Int?>(null) }

    fun refreshActive() {
        activeCars.clear()
        activeCars.addAll(db.getActiveCars())
        error = null
    }

    var loaded by remember { mutableStateOf(false) }
    if (!loaded) {
        loaded = true
        refreshActive()
    }

    val df = SimpleDateFormat("HH:mm", Locale.getDefault())

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TextField(
            value = plate,
            onValueChange = { plate = it.uppercase(Locale.getDefault()) },
            label = { Text(text = "Rendszám") },
            placeholder = { Text(text = "pl. ABC-123") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = TextCapitalization.Characters),
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Button(
                onClick = {
                    error = null
                    val p = plate.trim()
                    if (p.isEmpty()) {
                        error = "A rendszám nem lehet üres."
                        return@Button
                    }
                    if (db.isPlateParked(p)) {
                        error = "Ez a rendszám már parkol."
                        return@Button
                    }
                    db.insertArrival(p, System.currentTimeMillis())
                    plate = ""
                    refreshActive()
                },
                modifier = Modifier.weight(1f)
            ) {
                Text(text = "Behajtás")
            }

            error?.let {
                Text(text = it, style = MaterialTheme.typography.bodySmall, color = Color.Red)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "Aktuálisan parkolók: ${activeCars.size}", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = onNavigateToHistory) {
                    Icon(imageVector = History, contentDescription = "Előzmények")
                }
                IconButton(onClick = onNavigateToSettings) {
                    Icon(imageVector = Settings, contentDescription = "Beállítások")
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp)
        ) {
            itemsIndexed(activeCars, key = { _, item -> item.id }) { _, car ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    elevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = car.plate, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Érkezés: ${df.format(Date(car.arrivalTime))}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Column(modifier = Modifier.width(8.dp)) { }
                        Column {
                            Button(onClick = { departureDialogId = car.id }) {
                                Text(text = "Távozás")
                            }
                        }
                    }
                }
            }
        }

        departureDialogId?.let { id ->
            val car = activeCars.firstOrNull { it.id == id }
            if (car != null) {
                val now = System.currentTimeMillis()
                val parkedMinutes = (now - car.arrivalTime) / (1000 * 60)
                val fee = ParkingFeeCalculator.calculateFee(parkedMinutes, state.hourlyRate)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 24.dp)
                        .clickable(onClick = { }),
                    elevation = 8.dp
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(text = "Távozás megerősítése", style = MaterialTheme.typography.titleLarge)
                        Text(text = "Rendszám: ${car.plate}")
                        Text(text = "Érkezés: ${df.format(Date(car.arrivalTime))}")
                        Text(text = "Parkt idő: ${ParkingFeeCalculator.formatDuration(parkedMinutes)}")
                        Text(text = "Fizetendő: $fee Ft", style = MaterialTheme.typography.titleMedium)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(onClick = { departureDialogId = null }) {
                                Text(text = "Mégsem")
                            }
                            Button(
                                onClick = {
                                    db.recordDeparture(id, now, fee)
                                    refreshActive()
                                    departureDialogId = null
                                    onDepartureConfirmed(car.plate, car.arrivalTime, now, parkedMinutes, fee)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Text(text = "Igen, távozik")
                            }
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// ELŐZMÉNYEK KÉPERNYŐ
// ============================================================================

@Composable
fun HistoryScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state = ParkingUiState(LocalContext.current)
    val db = state.db

    var history by remember { mutableStateListOf<ParkingRecord>() }
    var deletingId by remember { mutableStateOf<Int?>(null) }

    fun refresh() {
        history.clear()
        history.addAll(db.getHistory())
    }

    var loaded by remember { mutableStateOf(false) }
    if (!loaded) {
        loaded = true
        refresh()
    }

    val df = SimpleDateFormat("HH:mm", Locale.getDefault())

    Column(
        modifier = modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(imageVector = ArrowBack, contentDescription = "Vissza")
            }
            Text(text = "Előzmények", style = MaterialTheme.typography.titleLarge)
        }

        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp)
        ) {
            itemsIndexed(history, key = { _, item -> item.id }) { _, record ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    elevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = record.plate, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Érkezés: ${df.format(Date(record.arrivalTime))}   " +
                                        "Távozás: ${df.format(Date(record.departureTime!!))}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = "Összeg: ${record.fee} Ft",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Column(modifier = Modifier.width(8.dp)) { }
                        Column {
                            IconButton(
                                onClick = { deletingId = record.id },
                                enabled = deletingId == null
                            ) {
                                Icon(imageVector = Delete, contentDescription = "Törlés")
                            }
                        }
                    }
                }

                if (deletingId == record.id) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(onClick = { deletingId = null }) {
                            Text(text = "Mégsem")
                        }
                        Button(
                            onClick = {
                                db.deleteHistoryRecord(record.id)
                                refresh()
                                deletingId = null
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error
                            )
                        ) {
                            Text(text = "Törlés megerősítése")
                        }
                    }
                }
            }
        }

        if (history.isEmpty()) {
            Text(
                text = "Nincs előzménybejegyzés.",
                modifier = Modifier.padding(16.dp).align(Alignment.CenterHorizontally),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

// ============================================================================
// BEÁLLÍTÁSOK KÉPERNYŐ (ÓRADÍJ)
// ============================================================================

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state = ParkingUiState(LocalContext.current)

    var rateText by rememberSaveable { mutableStateOf(state.hourlyRate.toString()) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(imageVector = ArrowBack, contentDescription = "Vissza")
            }
            Text(text = "Beállítások", style = MaterialTheme.typography.titleLarge)
        }

        Card(modifier = Modifier.fillMaxWidth(), elevation = 2.dp) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(text = "Óradíj (Ft/óra)", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Jelenlegi óradíj: ${state.hourlyRate} Ft/óra",
                    style = MaterialTheme.typography.bodySmall
                )
                TextField(
                    value = rateText,
                    onValueChange = {
                        rateText = it
                        error = null
                    },
                    label = { Text(text = "Új óradíj") },
                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Number,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let {
                    Text(text = it, style = MaterialTheme.typography.bodySmall, color = Color.Red)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = {
                            error = null
                            saving = true
                            try {
                                val value = rateText.trim().toInt()
                                require(value >= 1) { "Az óradíjnak pozitív egész számnak kell lennie" }
                                state.hourlyRate = value
                                saving = false
                                rateText = value.toString()
                            } catch (e: NumberFormatException) {
                                error = "Érvénytelen szám."
                                saving = false
                            } catch (e: IllegalArgumentException) {
                                error = e.message
                                saving = false
                            }
                        },
                        enabled = !saving
                    ) {
                        Text(text = if (saving) "Mentés..." else "Mentés")
                    }
                }
            }
        }
    }
}

// ============================================================================
// FŐ ACTIVITY
// ============================================================================

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ParkolóhazkezeloalkalmazasTheme {
                ParkingApp()
            }
        }
    }
}

@Composable
fun ParkingApp() {
    var screen by remember { mutableStateOf(Screen.Park) }
    val context: Context = LocalContext.current

    when (screen) {
        Screen.Park -> ParkScreen(
            onNavigateToHistory = { screen = Screen.History },
            onNavigateToSettings = { screen = Screen.Settings },
            onDepartureConfirmed = { plate, arrivalTime, departureTime, parkedMinutes, fee ->
                val intent = ReceiptActivity.newIntent(context, plate, arrivalTime, departureTime, parkedMinutes, fee)
                context.startActivity(intent)
            }
        )
        Screen.History -> HistoryScreen(onBack = { screen = Screen.Park })
        Screen.Settings -> SettingsScreen(onBack = { screen = Screen.Park })
    }
}

private enum class Screen {
    Park, History, Settings
}
