package com.l0gic0l.chances

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.ui.platform.createLifecycleAwareWindowRecomposer
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.l0gic0l.chances.data.ChancesViewModel
import com.l0gic0l.chances.tools.Tool
import com.l0gic0l.chances.ui.ChancesApp
import com.l0gic0l.chances.ui.motion.AnimationSpeed

class MainActivity : ComponentActivity() {
    private val vm: ChancesViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Not again when the phone is turned.
        if (savedInstanceState == null) ask(intent)
        AnimationSpeed.refresh(this)
        // The same recomposer setContent would make, except that animations run at the app's own speed.
        val recomposer = window.decorView.createLifecycleAwareWindowRecomposer(AnimationSpeed, lifecycle)
        setContent(parent = recomposer) { ChancesApp(vm) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        ask(intent)
    }

    /** A shortcut on the icon opens a tool and sets it going. */
    private fun ask(intent: Intent?) { if (intent?.action == GO) Tool.byId(intent.getStringExtra("tool"))?.let { vm.asked = it } }

    override fun onStart() {
        super.onStart()
        AnimationSpeed.refresh(this)
    }

    override fun onStop() {
        super.onStop()
        vm.keep()
    }

    companion object {
        const val GO = "com.l0gic0l.chances.GO"
    }
}
