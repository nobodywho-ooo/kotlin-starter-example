package ai.nobodywho.starter

import ai.nobodywho.starter.ui.StarterApp
import ai.nobodywho.starter.ui.theme.NobodyWhoStarterTheme
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NobodyWhoStarterTheme {
                StarterApp()
            }
        }
    }
}
