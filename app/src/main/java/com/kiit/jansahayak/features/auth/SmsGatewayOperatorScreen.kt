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
import kotlinx.coroutines.launch

/** Manual, opt-in gateway operator. Never sends SMS without a human pressing Send. */
@Composable
fun SmsGatewayOperatorScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var secret by remember { mutableStateOf("") }
    var pending by remember { mutableStateOf<QueuedDemoSms?>(null) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
        Text("Demo OTP gateway", style = MaterialTheme.typography.headlineSmall)
        Text("Only for approved recipients. SMS sending requires your confirmation.")
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = secret, onValueChange = { secret = it },
            label = { Text("Private gateway secret") },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        Button(enabled = !busy && secret.isNotBlank(), onClick = {
            busy = true
            scope.launch {
                try {
                    pending = DemoGatewayApi.next(secret)
                    message = if (pending == null) "No pending OTP requests" else "Pending SMS found"
                } catch (e: Exception) {
                    message = e.message ?: "Gateway unavailable"
                } finally { busy = false }
            }
        }) { Text("Fetch next approved OTP") }

        pending?.let { sms ->
            Spacer(Modifier.height(12.dp))
            Text("Recipient: ${sms.phone}")
            Text(sms.text)
            Button(onClick = {
                val intent = Intent(Intent.ACTION_SENDTO).apply {
                    data = Uri.parse("smsto:${sms.phone}")
                    putExtra("sms_body", sms.text)
                }
                try {
                    context.startActivity(intent)
                    message = "Confirm Send in SMS app. Then return and acknowledge."
                } catch (_: ActivityNotFoundException) {
                    message = "No SMS app installed"
                }
            }) { Text("Open SMS app to send") }
            OutlinedButton(enabled = !busy, onClick = {
                busy = true
                scope.launch {
                    try {
                        DemoGatewayApi.acknowledge(secret, sms.id)
                        pending = null
                        message = "Acknowledged. This does not prove SMS delivery."
                    } catch (e: Exception) {
                        message = e.message ?: "Acknowledgment failed"
                    } finally { busy = false }
                }
            }) { Text("I confirmed SMS sent — acknowledge") }
        }
        if (message.isNotBlank()) Text(message)
        TextButton(onClick = onBack) { Text("Back") }
    }
}
