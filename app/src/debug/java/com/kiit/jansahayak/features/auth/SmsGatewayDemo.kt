package com.kiit.jansahayak.features.auth

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.security.SecureRandom

/**
 * Explicitly user-confirmed SMS delivery smoke test.
 * This is NOT authentication: no backend verification or automatic sending occurs.
 */
@Composable
fun SmsGatewayDemo(onBack: () -> Unit) {
    val context = LocalContext.current
    var phone by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).imePadding().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.Center) {
        Text("SMS delivery demo", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(12.dp))
        Text("Send one test message using your Jio SIM. Review and tap Send in your SMS app.")
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = phone,
            onValueChange = { phone = it.filter(Char::isDigit).take(10) },
            label = { Text("Consenting recipient's 10-digit Indian number") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        Button(
            enabled = Regex("^[6-9][0-9]{9}$").matches(phone),
            onClick = {
                val otp = (SecureRandom().nextInt(900000) + 100000).toString()
                code = otp
                val intent = Intent(Intent.ACTION_SENDTO).apply {
                    data = Uri.parse("smsto:+91$phone")
                    putExtra("sms_body", "JanSahayak SMS delivery test code: $otp. Demo only; not a login OTP.")
                }
                try {
                    context.startActivity(intent)
                    status = "SMS app opened. Message is NOT sent until you tap Send."
                } catch (_: ActivityNotFoundException) {
                    status = "No SMS app found on this device."
                }
            }
        ) { Text("Open SMS app with test code") }
        if (status.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Text(status)
        }
        if (code.isNotBlank()) {
            Text("Generated test code: $code (not valid for sign-in)")
        }
        TextButton(onClick = onBack) { Text("Back to operator tools") }
    }
}
