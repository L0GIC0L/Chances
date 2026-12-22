package com.l0gic0l.chances

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.l0gic0l.chances.data.ChancesViewModel
import com.l0gic0l.chances.ui.ChancesApp
import com.l0gic0l.chances.ui.theme.ChancesTheme

class MainActivity : ComponentActivity() {
    private val vm: ChancesViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ChancesTheme(dynamicColor = vm.dynamicColor) {
                ChancesApp(vm)
            }
        }
    }
}
