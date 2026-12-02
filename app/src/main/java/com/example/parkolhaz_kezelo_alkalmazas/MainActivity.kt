package com.example.parkolhaz_kezelo_alkalmazas

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.parkolhaz_kezelo_alkalmazas.ui.HistoryScreen
import com.example.parkolhaz_kezelo_alkalmazas.ui.ParkScreen
import com.example.parkolhaz_kezelo_alkalmazas.ui.SettingsScreen
import com.example.parkolhaz_kezelo_alkalmazas.ui.theme.ParkolóhazkezeloalkalmazasTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ParkolóhazkezeloalkalmazasTheme { ParkingApp() }
        }
    }
}

@Composable
fun ParkingApp() {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf("Parkoló" to "P", "Előzmények" to "E", "Beállítások" to "B")

    Scaffold(
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { i, (label, letter) ->
                    NavigationBarItem(
                        selected = tab == i,
                        onClick = { tab = i },
                        icon = { Text(letter) },
                        label = { Text(label) }
                    )
                }
            }
        }
    ) { pad ->
        val m = Modifier.padding(pad)
        when (tab) {
            0 -> ParkScreen(m)
            1 -> HistoryScreen(m)
            else -> SettingsScreen(m)
        }
    }
}
