package com.example.parkolhaz_kezelo_alkalmazas.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.icons.filled.Delete
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.parkolhaz_kezelo_alkalmazas.data.ParkingDatabaseHelper
import com.example.parkolhaz_kezelo_alkalmazas.data.ParkingRecord
import com.example.parkolhaz_kezelo_alkalmazas.ui.theme.ParkolóhazkezeloalkalmazasTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Előzmények képernyő: távozott autók listája, egyes törlés. */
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
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            androidx.compose.material3.IconButton(onClick = onBack) {
                androidx.compose.material3.Icon(
                    imageVector = androidx.compose.material.icons.Icons.Default.ArrowBack,
                    contentDescription = "Vissza"
                )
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
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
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
