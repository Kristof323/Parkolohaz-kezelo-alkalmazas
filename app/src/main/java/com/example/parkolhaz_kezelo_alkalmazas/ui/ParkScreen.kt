package com.example.parkolhaz_kezelo_alkalmazas.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.icons.filled.Logout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardOptions
import androidx.compose.ui.platform.LocalContext
import com.example.parkolhaz_kezelo_alkalmazas.data.ParkingDatabaseHelper
import com.example.parkolhaz_kezelo_alkalmazas.data.ParkingFeeCalculator
import com.example.parkolhaz_kezelo_alkalmazas.data.ParkingRecord
import com.example.parkolhaz_kezelo_alkalmazas.ui.theme.ParkolóhazkezeloalkalmazasTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Főképernyő: autó beléptetése, aktív parkolások listája, távozás megerősítése.
 *
 * Paraméterek:
 *   onNavigateToHistory - Előzmények nézetre navigálás
 *   onNavigateToSettings - Beállítási nézetre navigálás
 *   onDepartureConfirmed - Távozás megerősítésekor hívódik, átadja az adatokat a bizonylathoz
 */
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
        // Rendszám bevitel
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

        // Top sáv: parkolók száma + navigáció
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "Aktuálisan parkolók: ${activeCars.size}", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = onNavigateToHistory) {
                    Icon(imageVector = androidx.compose.material.icons.Icons.Default.History, contentDescription = "Előzmények")
                }
                IconButton(onClick = onNavigateToSettings) {
                    Icon(imageVector = androidx.compose.material.icons.Icons.Default.Settings, contentDescription = "Beállítások")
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

        // Távozás megerősítő kártya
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
