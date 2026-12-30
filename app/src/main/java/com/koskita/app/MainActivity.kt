package com.koskita.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.koskita.app.ui.navigation.KosKitaNavHost
import com.koskita.app.ui.theme.KosKitaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KosKitaTheme {
                KosKitaNavHost()
            }
        }
    }
}
