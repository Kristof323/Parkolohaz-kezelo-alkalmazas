package com.example.parkolhaz_kezelo_alkalmazas.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@Composable
fun SettingsScreen(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val settings = remember { ParkingSettings(ctx) }
    var current by remember { mutableStateOf(settings.hourlyRate) }
    var input by remember { mutableStateOf(current.toString()) }
    var error by remember { mutableStateOf<String?>(null) }
    var info by remember { mutableStateOf<String?>(null) }

    Column(modifier = modifier.fillMaxWidth().padding(16.dp)) {
        Text("Beállítások", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(12.dp))
        Text("Jelenlegi óradíj: $current Ft/óra", style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = input,
            onValueChange = {
                input = it
                error = null
                info = null
            },
            label = { Text("Új óradíj (Ft/óra)") },
            singleLine = true,
            isError = error != null,
            supportingText = { error?.let { Text(it) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = {
                val v = input.trim().toIntOrNull()
                if (v == null || v <= 0) {
                    error = "Pozitív egész számot adj meg!"
                } else {
                    settings.hourlyRate = v
                    current = v
                    input = v.toString()
                    info = "Mentve. Az új óradíj a következő távozástól érvényes."
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Mentés")
        }
        info?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
