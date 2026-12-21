package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.DeveloperFooter
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.Navy700
import com.example.ui.theme.Navy900
import com.example.ui.theme.Navy950
import com.example.ui.theme.PlusJakartaFontFamily
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.StatusPaid

@Composable
fun PinLockScreen(
    showBiometricButton: Boolean,
    onRequestBiometric: () -> Unit,
    onVerifyPin: (String) -> Boolean
) {
    val s = LocalAppStrings.current
    var enteredPin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    // Automatically launch native fingerprint prompt when available & enabled
    LaunchedEffect(showBiometricButton) {
        if (showBiometricButton) {
            onRequestBiometric()
        }
    }

    fun submitPin() {
        if (enteredPin.length < 4) {
            errorMsg = s.pinDigitsError
            return
        }
        if (!onVerifyPin(enteredPin)) {
            errorMsg = s.pinWrongError
            enteredPin = ""
        }
    }

    fun onDigit(d: String) {
        if (enteredPin.length >= 6) return
        errorMsg = null
        val updated = enteredPin + d
        enteredPin = updated
        // Auto-unlock smoothly if 4..6 digit pin matches immediately at 6 digits
        if (updated.length == 6) {
            if (!onVerifyPin(updated)) {
                errorMsg = s.pinWrongError
                enteredPin = ""
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Navy950, Navy900, Navy700)))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .clip(CircleShape)
                    .background(SkyAccent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = SkyAccent, modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = s.pinEnterTitle,
                color = Color.White,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = s.pinEnterSubtitle,
                color = Color.White.copy(alpha = 0.78f),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(20.dp))

            // Up to 6 PIN Dots (works cleanly for 4, 5, or 6 digit PINs)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(6) { idx ->
                    val filled = idx < enteredPin.length
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(if (filled) SkyAccent else Color.Transparent)
                            .border(2.dp, if (filled) SkyAccent else Color.White.copy(alpha = 0.48f), CircleShape)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = errorMsg ?: "",
                color = Color(0xFFFCA5A5),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.height(20.dp)
            )
            Spacer(Modifier.height(10.dp))

            // Clean Numeric Keypad with OK/Checkmark button for 4–6 digit PINs
            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("DEL", "0", "OK")
            )
            Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                rows.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        row.forEach { key ->
                            when (key) {
                                "DEL" -> Surface(
                                    onClick = {
                                        if (enteredPin.isNotEmpty()) {
                                            enteredPin = enteredPin.dropLast(1)
                                            errorMsg = null
                                        }
                                    },
                                    color = Color.White.copy(alpha = 0.12f),
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .size(70.dp)
                                        .testTag("pin_key_del")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.Backspace,
                                            contentDescription = "Backspace",
                                            tint = Color.White,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                                "OK" -> Surface(
                                    onClick = { submitPin() },
                                    color = if (enteredPin.length >= 4) StatusPaid else Color.White.copy(alpha = 0.12f),
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .size(70.dp)
                                        .testTag("pin_key_ok")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = "Unlock",
                                            tint = Color.White,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }
                                else -> Surface(
                                    onClick = { onDigit(key) },
                                    color = Color.White.copy(alpha = 0.14f),
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .size(70.dp)
                                        .testTag("pin_key_$key")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = key,
                                            fontFamily = PlusJakartaFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 23.sp,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (showBiometricButton) {
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onRequestBiometric,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SkyAccent.copy(alpha = 0.2f),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("pin_biometric_btn")
                ) {
                    Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = SkyAccent, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.size(8.dp))
                    Text(s.fingerprintPromptTitle, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        DeveloperFooter()
    }
}
