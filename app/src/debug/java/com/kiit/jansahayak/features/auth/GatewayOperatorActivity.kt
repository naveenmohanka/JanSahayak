package com.kiit.jansahayak.features.auth

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Debug-only operator entry; credentials are still required by the server. */
class GatewayOperatorActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        setContent {
            MaterialTheme {
                var testMode by remember { mutableStateOf(false) }
                BackHandler(testMode) { testMode = false }
                if (testMode) {
                    SmsGatewayDemo(onBack = { testMode = false })
                } else {
                    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                        Box(Modifier.weight(1f)) {
                            SmsGatewayOperatorScreen(onBack = { finish() })
                        }
                        TextButton(
                            onClick = { testMode = true },
                            modifier = Modifier.padding(horizontal = 24.dp)
                        ) { Text("SMS delivery test (not authentication)") }
                    }
                }
            }
        }
    }
}
