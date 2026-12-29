package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.core.configureAppCheck
import com.example.hardware.NfcManager
import com.example.ui.KcsApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent BEFORE Compose UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        // STEP 2: Enable edge-to-edge layout
        enableEdgeToEdge()

        // Process NFC launch intent if app was opened by tapping a KCSPB badge
        NfcManager.handleIntent(intent)

        // STEP 3: Render KCSPB Compose App
        setContent {
            KcsApp()
        }
    }

    override fun onResume() {
        super.onResume()
        NfcManager.enableForegroundDispatch(this)
    }

    override fun onPause() {
        super.onPause()
        NfcManager.disableForegroundDispatch(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        NfcManager.handleIntent(intent)
    }
}
