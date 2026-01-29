package com.example.locknote.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.clickable
import androidx.compose.material3.Button
import androidx.compose.material3.Divider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.locknote.LockNoteApplication
import com.example.locknote.R
import androidx.compose.material3.Slider
import com.example.locknote.viewmodel.SettingsViewModel

@Composable
fun SettingsScreen(
    onNavigateToPinSetup: () -> Unit = {},
    onPrivacyPolicyClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val application = context.applicationContext as LockNoteApplication
    val viewModel: SettingsViewModel = viewModel(factory = application.viewModelFactory)
    val hasPin by viewModel.hasPin.collectAsState()
    val isPinPreferred by viewModel.isPinPreferred.collectAsState()
    val shakeToLockEnabled by viewModel.shakeToLockEnabled.collectAsState()
    val shakeSensitivity by viewModel.shakeSensitivity.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.refreshPinState()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = stringResource(R.string.settings_title),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.primary
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        Text(
            text = stringResource(R.string.security_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        
        Spacer(modifier = Modifier.height(8.dp))

        // Shake to Lock Section
        Text(
            text = stringResource(R.string.shake_to_lock_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.shake_to_lock_enable),
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = stringResource(R.string.shake_to_lock_summary),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = shakeToLockEnabled,
                onCheckedChange = { viewModel.setShakeToLockEnabled(it) }
            )
        }

        if (shakeToLockEnabled) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.shake_sensitivity),
                style = MaterialTheme.typography.bodyLarge
            )
            Slider(
                value = shakeSensitivity,
                onValueChange = { viewModel.setShakeSensitivity(it) },
                valueRange = 5f..20f,
                steps = 2
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween
            ) {
                Text(text = stringResource(R.string.sensitivity_high), style = MaterialTheme.typography.bodySmall)
                Text(text = stringResource(R.string.sensitivity_low), style = MaterialTheme.typography.bodySmall)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Divider()
        Spacer(modifier = Modifier.height(24.dp))
        
        Text(
            text = stringResource(R.string.security_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.use_app_pin),
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = stringResource(R.string.use_app_pin_summary),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = isPinPreferred,
                onCheckedChange = { isChecked ->
                    if (isChecked && !hasPin) {
                        onNavigateToPinSetup()
                    } else {
                        viewModel.setPinPreferred(isChecked)
                    }
                }
            )
        }
        
        if (hasPin) {
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onNavigateToPinSetup
            ) {
                Text(stringResource(R.string.change_pin))
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        androidx.compose.foundation.layout.Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.privacy_policy_title),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable { onPrivacyPolicyClick() }
            )
        }
    }
}
