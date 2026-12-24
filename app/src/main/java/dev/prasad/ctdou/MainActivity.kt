package dev.prasad.ctdou

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dev.prasad.ctdou.ui.navigation.AppNavigator
import dev.prasad.ctdou.ui.theme.ConnectingTheDotsOfUniverseTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ConnectingTheDotsOfUniverseTheme {
                AppNavigator()
            }
        }
    }
}