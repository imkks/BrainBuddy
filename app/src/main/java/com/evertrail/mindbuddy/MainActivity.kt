package com.evertrail.mindbuddy

import android.app.Application
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.evertrail.mindbuddy.ui.AppViewModel
import com.evertrail.mindbuddy.ui.MindBuddyRoot
import com.evertrail.mindbuddy.ui.theme.MindBuddyTheme

class MindBuddyApp : Application()

class MainActivity : ComponentActivity() {
    private var openRequest by mutableStateOf<String?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        openRequest = intent.getStringExtra("open")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Notification permission is asked in context (onboarding anchor
        // step / settings), never cold at launch.
        openRequest = intent?.getStringExtra("open")
        setContent {
            val vm: AppViewModel = viewModel()
            val settings by vm.settings.collectAsState()
            MindBuddyTheme(themeMode = settings.themeMode) {
                Surface(Modifier.fillMaxSize()) {
                    MindBuddyRoot(vm, initialOpen = openRequest)
                }
            }
        }
    }
}
