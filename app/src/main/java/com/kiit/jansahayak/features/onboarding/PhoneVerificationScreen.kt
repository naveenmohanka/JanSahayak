
package com.kiit.jansahayak.features.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val ForestGreen = Color(0xFF174B37)
private val WarmIvory = Color(0xFFF7EBDD)

@Composable
fun PhoneVerificationScreen(
    selectedLanguage: String,
    onContinue: (String) -> Unit
) {
    var phoneNumber by remember { mutableStateOf("") }
    var otp by remember { mutableStateOf("") }
    var otpSent by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmIvory)
            .padding(24.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Spacer(modifier = Modifier.height(35.dp))

        Text(
            "JanSahayak",
            color = ForestGreen,
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(45.dp))

        Text(
            "Verify Your Mobile Number",
            color = ForestGreen,
            fontSize = 27.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            "Enter your mobile number to continue with JanSahayak.",
            color = Color(0xFF59645D),
            fontSize = 15.sp,
            lineHeight = 23.sp
        )

        Spacer(modifier = Modifier.height(30.dp))

        Text(
            "Mobile Number",
            color = ForestGreen,
            fontWeight = FontWeight.SemiBold
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.White
            ) {
                Text(
                    "+91",
                    modifier = Modifier.padding(
                        horizontal = 16.dp,
                        vertical = 18.dp
                    ),
                    color = ForestGreen,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            OutlinedTextField(
                value = phoneNumber,
                onValueChange = {
                    if (it.length <= 10 && it.all(Char::isDigit)) {
                        phoneNumber = it
                    }
                },
                modifier = Modifier.weight(1f),
                placeholder = { Text("10-digit number") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number
                ),
                shape = RoundedCornerShape(12.dp)
            )
        }

        if (!otpSent) {
            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = { otpSent = true },
                enabled = phoneNumber.length == 10,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ForestGreen
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Send OTP", fontSize = 16.sp)
            }
        }

        if (otpSent) {
            Spacer(modifier = Modifier.height(28.dp))

            Text(
                "Enter OTP",
                color = ForestGreen,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                "Enter the 6-digit code sent to +91 $phoneNumber",
                color = Color(0xFF59645D),
                fontSize = 14.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = otp,
                onValueChange = {
                    if (it.length <= 6 && it.all(Char::isDigit)) {
                        otp = it
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Enter 6-digit OTP") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number
                ),
                shape = RoundedCornerShape(12.dp)
            )

            TextButton(
                onClick = { otp = "" }
            ) {
                Text(
                    "Resend OTP",
                    color = ForestGreen
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            Button(
                onClick = { onContinue(phoneNumber) },
                enabled = otp.length == 6,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ForestGreen
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    "Verify & Continue",
                    fontSize = 16.sp
                )
            }
        } else {
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}
