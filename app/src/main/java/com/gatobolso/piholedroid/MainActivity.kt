package com.gatobolso.piholedroid

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.gatobolso.piholedroid.ui.navigation.PiHoleNavHost
import com.gatobolso.piholedroid.ui.theme.PiHoleDroidTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        val appContainer = (application as PiHoleApplication).appContainer
        setContent {
            PiHoleDroidTheme {
                PiHoleNavHost(appContainer = appContainer)
            }
        }
    }
}
