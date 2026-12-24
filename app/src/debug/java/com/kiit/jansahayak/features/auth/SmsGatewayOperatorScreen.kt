package com.kiit.jansahayak.features.auth

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll

/** Manual, opt-in gateway operator. Never sends SMS without a human pressing Send. */
@Composable
fun SmsGatewayOperatorScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var secret by remember { mutableStateOf("") }
    var composeOpened by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<QueuedDemoSms?>(null) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).imePadding().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.Center) {
        Text("Demo OTP gateway", style = MaterialTheme.typography.headlineSmall)
        Text("Only for approved recipients. SMS sending requires your confirmation.")
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = secret, onValueChange = { secret = it; pending = null; composeOpened = false },
            enabled = !busy,
            label = { Text("Private gateway secret") },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        Button(enabled = !busy && secret.trim().isNotEmpty() && secret.trim().all { it.code in 33..126 }, onClick = {
            busy = true
            scope.launch {
                try {
                    pending = DemoGatewayApi.next(secret.trim())
                    composeOpened = false
                    message = if (pending == null) "No pending OTP requests" else "Pending SMS found"
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    message = "Gateway unavailable. Check the secret and connection."
                } finally { busy = false }
            }
        }) { Text("Fetch next approved OTP") }

        pending?.let { sms ->
            Spacer(Modifier.height(12.dp))
            Text("Recipient: ${sms.phone}")
            Text(sms.text)
            Button(enabled = !busy, onClick = {
                val intent = Intent(Intent.ACTION_SENDTO).apply {
                    data = Uri.parse("smsto:${sms.phone}")
                    putExtra("sms_body", sms.text)
                }
                try {
                    context.startActivity(intent)
                    composeOpened = true
                    message = "Confirm Send in SMS app. Then return and acknowledge."
                } catch (_: ActivityNotFoundException) {
                    message = "No SMS app installed"
                }
            }) { Text("Open SMS app to send") }
            OutlinedButton(enabled = !busy && composeOpened, onClick = {
                busy = true
                scope.launch {
                    try {
                        DemoGatewayApi.acknowledge(secret.trim(), sms.id)
                        pending = null
                        message = "Acknowledged. This does not prove SMS delivery."
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        message = "Acknowledgment failed. Try again."
                    } finally { busy = false }
                }
            }) { Text("I confirmed SMS sent — acknowledge") }
        }
        if (message.isNotBlank()) Text(message)
        TextButton(enabled = !busy, onClick = onBack) { Text("Back") }
    }
}
