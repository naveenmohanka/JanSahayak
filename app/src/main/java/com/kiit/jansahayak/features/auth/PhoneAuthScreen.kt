package com.kiit.jansahayak.features.auth

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.FirebaseException
import com.google.firebase.auth.*
import java.util.concurrent.TimeUnit

private val Green = Color(0xFF174B37)
private val Cream = Color(0xFFF7EBDD)

@Composable
fun PhoneAuthScreen(onVerified: () -> Unit) {
    var showDemoLogin by remember { mutableStateOf(false) }
    var showSmsDemo by remember { mutableStateOf(false) }
    if (showDemoLogin) {
        DemoOtpLoginScreen(onBack = { showDemoLogin = false }, onVerified = onVerified)
        return
    }
    var showGateway by remember { mutableStateOf(false) }
    if (showGateway) {
        SmsGatewayOperatorScreen(onBack = { showGateway = false })
        return
    }
    if (showSmsDemo) {
        SmsGatewayDemo(onBack = { showSmsDemo = false })
        return
    }
    val activity = LocalActivity.current
    val auth = remember { FirebaseAuth.getInstance() }
    var number by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var verificationId by remember { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun signIn(credential: PhoneAuthCredential) {
        busy = true
        auth.signInWithCredential(credential).addOnCompleteListener { task ->
            busy = false
            if (task.isSuccessful && auth.currentUser != null) onVerified()
            else error = task.exception?.localizedMessage ?: "Verification failed."
        }
    }

    fun sendOtp(resend: Boolean = false) {
        if (activity == null) {
            error = "Phone verification needs an Android activity."
            return
        }
        if (!Regex("^[6-9][0-9]{9}$").matches(number)) {
            error = "Enter a valid 10-digit Indian mobile number."
            return
        }
        busy = true
        error = null
        val builder = PhoneAuthOptions.newBuilder(auth)
            .setPhoneNumber("+91$number")
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                    signIn(credential)
                }
                override fun onVerificationFailed(exception: FirebaseException) {
                    busy = false
                    error = exception.localizedMessage ?: "Could not send OTP."
                }
                override fun onCodeSent(
                    id: String,
                    token: PhoneAuthProvider.ForceResendingToken
                ) {
                    verificationId = id
                    resendToken = token
                    busy = false
                }
            })
        if (resend) resendToken?.let { builder.setForceResendingToken(it) }
        PhoneAuthProvider.verifyPhoneNumber(builder.build())
    }

    Column(
        Modifier.fillMaxSize().background(Cream)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text("JanSahayak", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Green)
        Spacer(Modifier.height(14.dp))
        Text("Login or Sign Up", fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
        Text("लॉगिन या नया खाता बनाएँ", color = Color.DarkGray)
        Spacer(Modifier.height(20.dp))
        OutlinedTextField(
            value = number,
            onValueChange = { if (verificationId == null) number = it.filter(Char::isDigit).take(10) },
            label = { Text("Mobile number (+91)") },
            singleLine = true,
            enabled = !busy && verificationId == null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier.fillMaxWidth()
        )
        if (verificationId != null) {
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = code,
                onValueChange = { code = it.filter(Char::isDigit).take(6) },
                label = { Text("6-digit OTP / ओटीपी") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        error?.let {
            Spacer(Modifier.height(10.dp))
            Text(it, color = MaterialTheme.colorScheme.error)
        }
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = {
                val id = verificationId
                if (id == null) sendOtp()
                else if (code.length == 6) signIn(PhoneAuthProvider.getCredential(id, code))
                else error = "Enter the 6-digit OTP."
            },
            enabled = !busy,
            colors = ButtonDefaults.buttonColors(containerColor = Green),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            if (busy) CircularProgressIndicator(Modifier.size(20.dp), color = Color.White)
            else Text(if (verificationId == null) "Send OTP" else "Verify & Continue")
        }
        if (verificationId != null) {
            TextButton(onClick = {
                verificationId = null
                code = ""
                resendToken = null
                error = null
            }) { Text("Change number") }
            TextButton(onClick = { sendOtp(resend = true) }, enabled = !busy) {
                Text("Resend OTP")
            }
        }
        TextButton(onClick = { showDemoLogin = true }) {
            Text("Login with demo SMS OTP")
        }
        TextButton(onClick = { showGateway = true }) {
            Text("Demo OTP gateway operator (advanced)")
        }
        TextButton(onClick = { showSmsDemo = true }) {
            Text("Test Jio SIM SMS delivery (demo only)")
        }
        Text(
            "OTP is sent by Firebase. SMS limits and charges may apply.",
            color = Color.DarkGray,
            fontSize = 12.sp
        )
    }
}
