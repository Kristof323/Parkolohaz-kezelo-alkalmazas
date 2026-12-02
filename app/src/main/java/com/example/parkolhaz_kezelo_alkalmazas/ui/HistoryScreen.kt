package com.example.parkolhaz_kezelo_alkalmazas.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.parkolhaz_kezelo_alkalmazas.data.ParkingDatabaseHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val db = remember { ParkingDatabaseHelper.getInstance(ctx) }
    val df = remember { SimpleDateFormat("yyyy.MM.dd HH:mm", Locale.getDefault()) }
    var history by remember { mutableStateOf(db.getHistory()) }

    LaunchedEffect(Unit) {
        history = db.getHistory()
    }

    Column(modifier = modifier.fillMaxWidth().padding(16.dp)) {
        Text("Előzmények", style = MaterialTheme.typography.titleLarge)
        if (history.isEmpty()) {
            Text("Még nincs távozott autó az előzményekben.", modifier = Modifier.padding(top = 12.dp))
        }
        LazyColumn(
            modifier = Modifier.padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(history, key = { it.id }) { rec ->
                Card(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(rec.plate, style = MaterialTheme.typography.titleMedium)
                            Text("Érkezés: ${df.format(Date(rec.arrivalTime))}", style = MaterialTheme.typography.bodySmall)
                            Text("Távozás: ${rec.departureTime?.let { df.format(Date(it)) } ?: "-"}", style = MaterialTheme.typography.bodySmall)
                            Text("Kifizetett összeg: ${rec.fee ?: 0} Ft", style = MaterialTheme.typography.bodyMedium)
                        }
                        OutlinedButton(onClick = {
                            db.deleteHistoryRecord(rec.id)
                            history = db.getHistory()
                        }) {
                            Text("Törlés")
                        }
                    }
                }
            }
        }
    }
}
