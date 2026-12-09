package dev.tachyon.sentinel

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import dev.tachyon.sentinel.ui.HudApp

class MainActivity : ComponentActivity() {
    private val vm: HudViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        onBackPressedDispatcher.addCallback(this) {} // home never closes on Back; Compose handlers sit on top
        setContent { HudApp(vm) }
    }

    override fun onStart() {
        super.onStart()
        vm.finishLaunch()
    }

    // pressing Home while already home returns to the clean home screen
    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        vm.open(View.HOME)
    }
}
