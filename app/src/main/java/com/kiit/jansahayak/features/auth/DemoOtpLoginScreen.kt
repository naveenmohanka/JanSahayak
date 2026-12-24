package com.kiit.jansahayak.features.auth

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@Composable
fun DemoOtpLoginScreen(onBack: () -> Unit, onVerified: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showGateway by remember { mutableStateOf(false) }
    var number by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var requested by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    val validNumber = Regex("^[6-9][0-9]{9}$").matches(number)
    if (showGateway) {
        SmsGatewayOperatorScreen(onBack = { showGateway = false })
        return
    }

    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
        Text("JanSahayak demo login", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        Text("Only approved test numbers. A gateway operator must manually send the SMS.")
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = number,
            onValueChange = { number = it.filter(Char::isDigit).take(10) },
            enabled = !requested && !busy,
            label = { Text("Mobile number (+91)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier.fillMaxWidth(), singleLine = true
        )
        if (requested) {
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = code,
                onValueChange = { code = it.filter(Char::isDigit).take(6) },
                label = { Text("6-digit SMS OTP") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                modifier = Modifier.fillMaxWidth(), singleLine = true
            )
        }
        Spacer(Modifier.height(12.dp))
        Button(
            enabled = !busy && validNumber && (!requested || code.length == 6),
            onClick = {
                busy = true
                message = ""
                scope.launch {
                    try {
                        if (!requested) {
                            DemoOtpClient.request("+91$number")
                            requested = true
                            message = "OTP queued. Send it using the gateway operator screen."
                        } else {
                            DemoOtpClient.verify(context, "+91$number", code)
                            onVerified()
                        }
                    } catch (e: Exception) {
                        message = e.message ?: "Request failed"
                    } finally { busy = false }
                }
            }
        ) { Text(if (busy) "Please wait..." else if (requested) "Verify & Continue" else "Send demo OTP") }
        if (requested) {
            TextButton(onClick = { showGateway = true }) {
                Text("Open gateway operator to send SMS")
            }
            TextButton(enabled = !busy, onClick = {
                requested = false
                code = ""
                message = ""
            }) { Text("Change number / request new OTP") }
        }
        if (message.isNotBlank()) Text(message)
        TextButton(onClick = onBack) { Text("Back to Firebase login") }
    }
}
