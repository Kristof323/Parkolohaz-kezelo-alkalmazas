package com.example.parkolhaz_kezelo_alkalmazas.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.parkolhaz_kezelo_alkalmazas.MainActivity
import com.example.parkolhaz_kezelo_alkalmazas.data.ParkingFeeCalculator
import com.example.parkolhaz_kezelo_alkalmazas.ui.theme.ParkolóhazkezeloalkalmazasTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ReceiptActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val plate = intent.getStringExtra(EXTRA_PLATE) ?: ""
        val arrival = intent.getLongExtra(EXTRA_ARRIVAL, 0L)
        val departure = intent.getLongExtra(EXTRA_DEPARTURE, 0L)
        val parked = intent.getLongExtra(EXTRA_PARKED, 0L)
        val fee = intent.getIntExtra(EXTRA_FEE, 0)
        val df = SimpleDateFormat("yyyy.MM.dd HH:mm", Locale.getDefault())

        setContent {
            ParkolóhazkezeloalkalmazasTheme {
                Surface(Modifier.fillMaxSize()) {
                    Column(Modifier.padding(24.dp)) {
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(20.dp)) {
                                Text("Fizetési bizonylat", style = MaterialTheme.typography.headlineMedium)
                                Spacer(Modifier.height(8.dp))
                                HorizontalDivider()
                                Spacer(Modifier.height(8.dp))
                                Text("Rendszám: $plate")
                                Text("Érkezés: ${df.format(Date(arrival))}")
                                Text("Távozás: ${df.format(Date(departure))}")
                                Text("Parkolási idő: ${ParkingFeeCalculator.formatDuration(parked)}")
                                Spacer(Modifier.height(8.dp))
                                Text("Fizetendő összeg: $fee Ft", style = MaterialTheme.typography.titleLarge)
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = {
                                startActivity(
                                    Intent(this@ReceiptActivity, MainActivity::class.java)
                                        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                                )
                                finish()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Vissza a parkolóhoz") }
                    }
                }
            }
        }
    }

    companion object {
        const val EXTRA_PLATE = "extra_plate"
        const val EXTRA_ARRIVAL = "extra_arrival"
        const val EXTRA_DEPARTURE = "extra_departure"
        const val EXTRA_PARKED = "extra_parked"
        const val EXTRA_FEE = "extra_fee"

        fun newIntent(
            context: Context,
            plate: String,
            arrival: Long,
            departure: Long,
            parkedMillis: Long,
            fee: Int
        ): Intent = Intent(context, ReceiptActivity::class.java).apply {
            putExtra(EXTRA_PLATE, plate)
            putExtra(EXTRA_ARRIVAL, arrival)
            putExtra(EXTRA_DEPARTURE, departure)
            putExtra(EXTRA_PARKED, parkedMillis)
            putExtra(EXTRA_FEE, fee)
        }
    }
}
