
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
    onBack: () -> Unit,
    onContinue: (String) -> Unit
) {
    var phoneNumber by remember { mutableStateOf("") }
    var otp by remember { mutableStateOf("") }
    var otpSent by remember { mutableStateOf(false) }

    val isHindi = selectedLanguage.equals("Hindi", ignoreCase = true)

    val title = if (isHindi) "मोबाइल नंबर सत्यापित करें"
    else "Verify Your Mobile Number"

    val description = if (isHindi)
        "JanSahayak जारी रखने के लिए अपना मोबाइल नंबर दर्ज करें।"
    else "Enter your mobile number to continue with JanSahayak."

    val mobileLabel = if (isHindi) "मोबाइल नंबर" else "Mobile Number"
    val sendOtp = if (isHindi) "OTP भेजें" else "Send OTP"
    val enterOtp = if (isHindi) "OTP दर्ज करें" else "Enter OTP"

    val otpDescription = if (isHindi)
        "+91 $phoneNumber पर भेजा गया 6 अंकों का कोड दर्ज करें"
    else "Enter the 6-digit code sent to +91 $phoneNumber"

    val resendOtp = if (isHindi) "OTP दोबारा भेजें" else "Resend OTP"
    val verify = if (isHindi) "सत्यापित करें और आगे बढ़ें"
    else "Verify & Continue"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmIvory)
            .padding(24.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Spacer(modifier = Modifier.height(20.dp))

        TextButton(
            onClick = onBack,
            contentPadding = PaddingValues(0.dp)
        ) {
            Text("←", fontSize = 28.sp, color = ForestGreen)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                if (isHindi) "वापस जाएँ" else "Back",
                color = ForestGreen
            )
        }

        Spacer(modifier = Modifier.height(15.dp))

        Text(
            "JanSahayak",
            color = ForestGreen,
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(35.dp))

        Text(
            title,
            color = ForestGreen,
            fontSize = 27.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            description,
            color = Color(0xFF59645D),
            fontSize = 15.sp,
            lineHeight = 23.sp
        )

        Spacer(modifier = Modifier.height(30.dp))

        Text(
            mobileLabel,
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
                placeholder = {
                    Text(if (isHindi) "10 अंकों का नंबर" else "10-digit number")
                },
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
                Text(sendOtp, fontSize = 16.sp)
            }
        }

        if (otpSent) {
            Spacer(modifier = Modifier.height(28.dp))

            Text(
                enterOtp,
                color = ForestGreen,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                otpDescription,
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
                placeholder = {
                    Text(if (isHindi) "6 अंकों का OTP" else "Enter 6-digit OTP")
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number
                ),
                shape = RoundedCornerShape(12.dp)
            )

            TextButton(onClick = { otp = "" }) {
                Text(resendOtp, color = ForestGreen)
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
                Text(verify, fontSize = 16.sp)
            }
        } else {
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}
