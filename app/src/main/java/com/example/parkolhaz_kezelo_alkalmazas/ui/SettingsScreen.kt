package com.example.parkolhaz_kezelo_alkalmazas.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.example.parkolhaz_kezelo_alkalmazas.ui.theme.ParkolóhazkezeloalkalmazasTheme

/** Beállítási képernyő: óradíj módosítása SharedPreferences-ben. */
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
                Icon(imageVector = androidx.compose.material.icons.Icons.Default.ArrowBack, contentDescription = "Vissza")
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
                    keyboardType = KeyboardType.Number,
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
