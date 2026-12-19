package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import com.example.ui.MyStyleWebViewScreen

private val MyStyleDarkColors = darkColorScheme(
    primary = Color(0xFFD4AF37),
    onPrimary = Color(0xFF110D02),
    background = Color(0xFF060608),
    surface = Color(0xFF131318),
    onBackground = Color(0xFFF6F0E1),
    onSurface = Color(0xFFF6F0E1),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(0xFF060608.toInt()),
            navigationBarStyle = SystemBarStyle.dark(0xFF060608.toInt()),
        )

        setContent {
            MaterialTheme(colorScheme = MyStyleDarkColors) {
                MyStyleWebViewScreen()
            }
        }
    }
}
