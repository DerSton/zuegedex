package dev.derston.zuegedex

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dev.derston.zuegedex.ui.ZuegedexApp
import dev.derston.zuegedex.ui.theme.ZuegedexTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as ZuegedexApplication).container
        setContent {
            ZuegedexTheme {
                ZuegedexApp(container)
            }
        }
    }
}
