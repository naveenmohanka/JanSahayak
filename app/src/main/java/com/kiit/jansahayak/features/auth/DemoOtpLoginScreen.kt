package com.kiit.jansahayak.features.auth

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val AuthGreen = Color(0xFF174B37)
private val AuthCream = Color(0xFFF7EBDD)
private val AuthColors = lightColorScheme(
    primary = AuthGreen,
    background = AuthCream,
    surface = AuthCream,
    onSurface = Color(0xFF172D24),
    onBackground = Color(0xFF172D24)
)

@Composable
fun DemoOtpLoginScreen(onUseFirebase: () -> Unit, onVerified: () -> Unit) {
    val context = LocalContext.current
    DemoOtpForm(
        onUseFirebase = onUseFirebase,
        onVerified = onVerified,
        requestOtp = DemoOtpClient::request,
        verifyOtp = { phone, code -> DemoOtpClient.verify(context, phone, code) }
    )
}

@Composable
internal fun DemoOtpForm(
    onUseFirebase: () -> Unit,
    onVerified: () -> Unit,
    requestOtp: suspend (String) -> Unit,
    verifyOtp: suspend (String, String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var number by rememberSaveable { mutableStateOf("") }
    var requested by rememberSaveable { mutableStateOf(false) }
    var resendAt by rememberSaveable { mutableStateOf(0L) }
    var remaining by remember { mutableIntStateOf(0) }
    // Never save the verification code in activity state.
    var code by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val validNumber = Regex("^[6-9][0-9]{9}$").matches(number)

    LaunchedEffect(resendAt) {
        do {
            remaining = ((resendAt - SystemClock.elapsedRealtime() + 999) / 1000)
                .coerceIn(0L, 60L).toInt()
            if (remaining > 0) delay(1000)
        } while (remaining > 0)
    }

    fun sendOtp() {
        busy = true
        error = null
        scope.launch {
            try {
                requestOtp("+91$number")
                code = ""
                requested = true
                remaining = 60
                resendAt = SystemClock.elapsedRealtime() + 60_000
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                error = "Could not request an OTP. Check your connection or try again later."
            } finally {
                busy = false
            }
        }
    }

    fun verify() {
        busy = true
        error = null
        scope.launch {
            try {
                verifyOtp("+91$number", code)
                code = ""
                onVerified()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                error = "Could not verify the code. Check the OTP or request a new one."
            } finally {
                busy = false
            }
        }
    }

    MaterialTheme(colorScheme = AuthColors) {
        Column(
            modifier = Modifier.fillMaxSize().background(AuthCream)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text("JanSahayak", style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold, color = AuthGreen)
            Spacer(Modifier.height(24.dp))
            Text(
                if (requested) "Verify your mobile number" else "Login or sign up",
                style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(8.dp))
            Text(if (requested) "Enter the 6-digit code from your SMS." else
                "Enter your mobile number to continue. / अपना मोबाइल नंबर दर्ज करें।")
            Spacer(Modifier.height(24.dp))
            if (!requested) {
                OutlinedTextField(
                    value = number,
                    onValueChange = {
                        number = it.filter { ch -> ch in '0'..'9' }.take(10)
                        error = null
                    },
                    enabled = !busy,
                    label = { Text("Mobile number") },
                    prefix = { Text("+91") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth().testTag("authPhone"),
                    singleLine = true
                )
            } else {
                Text("+91 $number", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = code,
                    onValueChange = {
                        code = it.filter { ch -> ch in '0'..'9' }.take(6)
                        error = null
                    },
                    enabled = !busy,
                    label = { Text("6-digit OTP") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth().testTag("authCode"), singleLine = true
                )
                Spacer(Modifier.height(8.dp))
                Text("Request received. Wait for the SMS.", style = MaterialTheme.typography.bodySmall)
            }
            error?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = { if (requested) verify() else sendOtp() },
                enabled = !busy && validNumber && (!requested || code.length == 6),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                if (busy) CircularProgressIndicator(Modifier.size(20.dp), color = Color.White)
                else Text(if (requested) "Verify OTP" else "Send OTP")
            }
            if (requested) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(enabled = !busy, onClick = {
                        requested = false
                        code = ""
                        error = null
                    }) { Text("Change number") }
                    TextButton(enabled = !busy && remaining == 0, onClick = { sendOtp() }) {
                        Text(if (remaining > 0) "Resend in ${remaining}s" else "Resend OTP")
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "Demo access is limited to approved numbers. SMS delivery is manually assisted.",
                style = MaterialTheme.typography.bodySmall
            )
            TextButton(enabled = !busy, onClick = onUseFirebase) { Text("Use Firebase instead") }
        }
    }
}
