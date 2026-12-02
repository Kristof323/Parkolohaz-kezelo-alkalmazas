package com.example.parkolhaz_kezelo_alkalmazas.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.parkolhaz_kezelo_alkalmazas.data.ParkingFeeCalculator
import com.example.parkolhaz_kezelo_alkalmazas.ui.theme.ParkolóhazkezeloalkalmazasTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Fizetési bizonylat Activity. Adatok Intent.extra-ként jönnek át a távolozás után.
 */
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
            context: android.content.Context,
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
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(16.dp)
    ) {
        TopAppBar(
            title = { Text(text = "Fizetési bizonylat") },
            navigationIcon = IconButton(onClick = onBack) {
                Icon(imageVector = androidx.compose.material.icons.Icons.Default.ArrowBack, contentDescription = "Vissza")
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
            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary
            )
        ) {
            Text(text = "Vissza a parkolóhoz")
        }
    }
}
