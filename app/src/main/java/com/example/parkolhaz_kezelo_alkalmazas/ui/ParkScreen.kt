package com.example.parkolhaz_kezelo_alkalmazas.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.parkolhaz_kezelo_alkalmazas.data.ParkingDatabaseHelper
import com.example.parkolhaz_kezelo_alkalmazas.data.ParkingFeeCalculator
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ParkScreen(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val db = remember { ParkingDatabaseHelper.getInstance(ctx) }
    val settings = remember { ParkingSettings(ctx) }
    val df = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    var plate by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var success by remember { mutableStateOf<String?>(null) }
    var cars by remember { mutableStateOf(db.getActiveCars()) }

    LaunchedEffect(Unit) {
        cars = db.getActiveCars()
    }

    Column(modifier = modifier.fillMaxWidth().padding(16.dp)) {
        Card(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Jelenleg parkoló autók száma", style = MaterialTheme.typography.titleMedium)
                    Text("${cars.size} autó", style = MaterialTheme.typography.headlineMedium)
                }
                Text("${settings.hourlyRate} Ft/óra", style = MaterialTheme.typography.bodyLarge)
            }
        }

        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
            value = plate,
            onValueChange = {
                plate = it.uppercase(Locale.getDefault())
                error = null
                success = null
            },
            label = { Text("Autó rendszáma") },
            placeholder = { Text("pl. ABC-123") },
            singleLine = true,
            isError = error != null,
            supportingText = { error?.let { Text(it) } },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(8.dp))

        Button(
            onClick = {
                val p = plate.trim()
                when {
                    p.isEmpty() -> {
                        error = "A rendszám nem lehet üres!"
                        success = null
                    }
                    db.isPlateParked(p) -> {
                        error = "Ez a rendszám már parkol az aktív parkolások között!"
                        success = null
                    }
                    else -> {
                        db.insertArrival(p, System.currentTimeMillis())
                        cars = db.getActiveCars()
                        plate = ""
                        error = null
                        success = "Sikeres behajtás: $p"
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Behajtás")
        }

        success?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium)
        }

        Spacer(Modifier.height(16.dp))
        Text("Aktívan parkoló autók", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))

        if (cars.isEmpty()) {
            Text("Jelenleg nincs parkoló autó.", style = MaterialTheme.typography.bodyMedium)
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(cars, key = { it.id }) { car ->
                Card(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(car.plate, style = MaterialTheme.typography.titleMedium)
                            Text("Érkezés: ${df.format(Date(car.arrivalTime))}", style = MaterialTheme.typography.bodySmall)
                        }
                        Button(onClick = {
                            val now = System.currentTimeMillis()
                            val parkedMillis = now - car.arrivalTime
                            val fee = ParkingFeeCalculator.calculateFee(parkedMillis, settings.hourlyRate)
                            db.recordDeparture(car.id, now, fee)
                            cars = db.getActiveCars()
                            success = null
                            ctx.startActivity(
                                ReceiptActivity.newIntent(ctx, car.plate, car.arrivalTime, now, parkedMillis, fee)
                            )
                        }) {
                            Text("Távozás")
                        }
                    }
                }
            }
        }
    }
}
