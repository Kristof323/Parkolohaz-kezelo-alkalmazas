package com.example.parkolhaz_kezelo_alkalmazas.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val GreenScheme = lightColorScheme(
    primary = Color(0xFF5E9C84),
    secondary = Color(0xFF4F7F6C),
    tertiary = Color(0xFF3F6F5C)
)

@Composable
fun ParkolóhazkezeloalkalmazasTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = GreenScheme,
        typography = Typography,
        content = content
    )
}
