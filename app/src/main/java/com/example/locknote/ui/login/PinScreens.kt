package com.example.locknote.ui.login

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.locknote.R

@Composable
fun PinSetupScreen(
    onPinSet: (String) -> Unit,
    onPrivacyPolicyClick: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var confirmedPin by remember { mutableStateOf("") }
    var isConfirming by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val mismatchError = stringResource(R.string.pin_mismatch)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(R.string.pin_setup_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = if (error != null) error!! else if (isConfirming) stringResource(R.string.pin_confirm_instruction) else stringResource(R.string.pin_setup_instruction),
            style = MaterialTheme.typography.bodyLarge,
            color = if (error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(32.dp))

        PinDots(pinLength = if (isConfirming) confirmedPin.length else pin.length)

        Spacer(modifier = Modifier.height(48.dp))

        PinKeypad(
            onDigitClick = { digit ->
                error = null
                if (isConfirming) {
                    if (confirmedPin.length < 4) {
                        confirmedPin += digit
                        if (confirmedPin.length == 4) {
                            if (pin == confirmedPin) {
                                onPinSet(pin)
                            } else {
                                error = mismatchError
                                pin = ""
                                confirmedPin = ""
                                isConfirming = false
                            }
                        }
                    }
                } else {
                    if (pin.length < 4) {
                        pin += digit
                        if (pin.length == 4) {
                            isConfirming = true
                        }
                    }
                }
            },
            onDeleteClick = {
                error = null
                if (isConfirming) {
                    if (confirmedPin.isNotEmpty()) confirmedPin = confirmedPin.dropLast(1)
                } else {
                    if (pin.isNotEmpty()) pin = pin.dropLast(1)
                }
            }
        )
        
        Spacer(modifier = Modifier.height(32.dp))
        Text(
            text = stringResource(R.string.privacy_policy_title),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.clickable { onPrivacyPolicyClick() }
        )
    }
}

@Composable
fun PinLoginScreen(
    onPinEntered: (String) -> Boolean, // Returns true if correct
    onPrivacyPolicyClick: () -> Unit,
    onSuccess: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val incorrectPinError = stringResource(R.string.pin_incorrect)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(R.string.pin_login_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = if (error != null) error!! else stringResource(R.string.pin_login_instruction),
            style = MaterialTheme.typography.bodyLarge,
            color = if (error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(32.dp))

        PinDots(pinLength = pin.length)

        Spacer(modifier = Modifier.height(48.dp))

        PinKeypad(
            onDigitClick = { digit ->
                error = null
                if (pin.length < 4) {
                    pin += digit
                    if (pin.length == 4) {
                        if (onPinEntered(pin)) {
                            onSuccess()
                        } else {
                            error = incorrectPinError
                            pin = ""
                        }
                    }
                }
            },
            onDeleteClick = {
                error = null
                if (pin.isNotEmpty()) pin = pin.dropLast(1)
            }
        )
        
        Spacer(modifier = Modifier.height(32.dp))
        Text(
            text = stringResource(R.string.privacy_policy_title),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.clickable { onPrivacyPolicyClick() }
        )
    }
}

@Composable
fun PinDots(pinLength: Int) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        repeat(4) { index ->
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(
                        if (index < pinLength) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                    )
                    .border(
                        width = 1.dp,
                        color = if (index < pinLength) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        shape = CircleShape
                    )
            )
        }
    }
}

@Composable
fun PinKeypad(
    onDigitClick: (String) -> Unit,
    onDeleteClick: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("", "0", "del")
        )

        for (row in rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                for (key in row) {
                    if (key == "del") {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .clickable { onDeleteClick() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Backspace,
                                contentDescription = stringResource(R.string.delete),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    } else if (key.isEmpty()) {
                        Spacer(modifier = Modifier.size(72.dp))
                    } else {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { onDigitClick(key) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = key,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
