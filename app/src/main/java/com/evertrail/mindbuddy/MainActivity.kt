package com.evertrail.mindbuddy

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.evertrail.mindbuddy.ui.AppViewModel
import com.evertrail.mindbuddy.ui.MindBuddyRoot
import com.evertrail.mindbuddy.ui.theme.MindBuddyTheme

class MindBuddyApp : Application()

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
        setContent {
            val vm: AppViewModel = viewModel()
            val settings by vm.settings.collectAsState()
            MindBuddyTheme(themeMode = settings.themeMode) {
                Surface(Modifier.fillMaxSize()) {
                    MindBuddyRoot(vm)
                }
            }
        }
    }
}
