package com.example.locknote

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.locknote.biometric.BiometricPromptManager
import com.example.locknote.navigation.Screen
import com.example.locknote.navigation.bottomNavigationItems
import com.example.locknote.notification.NotificationManager
import com.example.locknote.sensor.AccelerometerSensor
import com.example.locknote.ui.login.LoginScreen
import com.example.locknote.ui.notes.NoteDetailScreen
import com.example.locknote.ui.notes.NotesScreen
import com.example.locknote.ui.settings.SettingsScreen
import com.example.locknote.ui.tasks.TaskDetailScreen
import com.example.locknote.ui.tasks.TasksScreen
import com.example.locknote.ui.theme.LockNoteTheme
import com.example.locknote.viewmodel.NoteViewModel
import com.example.locknote.viewmodel.TaskViewModel
import com.example.locknote.viewmodel.CalendarViewModel
import com.example.locknote.viewmodel.HomeViewModel

class MainActivity : FragmentActivity() {

    private lateinit var biometricPromptManager: BiometricPromptManager
    private lateinit var accelerometerSensor: AccelerometerSensor

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        val application = application as LockNoteApplication
        val settingsRepository = application.settingsRepository

        biometricPromptManager = BiometricPromptManager(this)
        accelerometerSensor = AccelerometerSensor(this)
        
        // Observe settings for Shake to Lock
        lifecycleScope.launch {
            settingsRepository.shakeToLockEnabled.collect { enabled ->
                if (enabled) {
                    accelerometerSensor.startListening {
                        if (!isFinishing) {
                            finish() // Close app on shake
                        }
                    }
                } else {
                    accelerometerSensor.stopListening()
                }
            }
        }

        lifecycleScope.launch {
            settingsRepository.shakeSensitivity.collect { sensitivity ->
                accelerometerSensor.setSensitivity(sensitivity)
            }
        }

        val noteIdToOpen = intent.getIntExtra(NotificationManager.EXTRA_NOTE_ID_TO_OPEN, -1)
        val taskIdToOpen = intent.getIntExtra(NotificationManager.EXTRA_TASK_ID_TO_OPEN, -1)

        setContent {
            LockNoteTheme {
                val context = LocalContext.current
                val privacyPolicyRepository = remember { com.example.locknote.data.PrivacyPolicyRepository(context.dataStore) }
                val isPrivacyPolicyAccepted by privacyPolicyRepository.isAccepted.collectAsState(initial = null)
                var showPrivacyPolicyDialog by remember { mutableStateOf(false) }
                var isAuthenticated by remember { mutableStateOf(false) }
                var justAcceptedPrivacyPolicy by remember { mutableStateOf(false) }

                val logout = { isAuthenticated = false }

                // Setup shake to logout
                LaunchedEffect(isAuthenticated) {
                    if (isAuthenticated) {
                        accelerometerSensor.startListening {
                            logout()
                        }
                    } else {
                        accelerometerSensor.stopListening()
                    }
                }
                // Ensure sensor is stopped when the activity is paused
                DisposableEffect(Unit) {
                    onDispose {
                        accelerometerSensor.stopListening()
                    }
                }


                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission(),
                    onResult = { isGranted ->
                        if (!isGranted) {
                            // Optionally show a rationale or message
                        }
                    }
                )


                var showExactAlarmDialog by remember { mutableStateOf(false) }


                if (showExactAlarmDialog) {
                    AlertDialog(
                        onDismissRequest = { showExactAlarmDialog = false },
                        title = { Text(stringResource(R.string.permission_required)) },
                        text = { Text(stringResource(R.string.alarm_permission_message)) },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    showExactAlarmDialog = false
                                    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                        data = Uri.parse("package:$packageName")
                                    }
                                    startActivity(intent)
                                }
                            ) {
                                Text(stringResource(R.string.open_settings))
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showExactAlarmDialog = false }) {
                                Text(stringResource(R.string.cancel))
                            }
                        }
                    )
                }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    if (isPrivacyPolicyAccepted == false) {
                        com.example.locknote.ui.components.PrivacyPolicyDialog(
                            onAccept = {
                                justAcceptedPrivacyPolicy = true
                                kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                                    privacyPolicyRepository.setAccepted(true)
                                }
                            },
                            onDecline = {
                                finish()
                            }
                        )
                    } else if (isPrivacyPolicyAccepted == true) {
                        // Permissions
                        LaunchedEffect(Unit) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            }
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
                                if (!alarmManager.canScheduleExactAlarms()) {
                                    showExactAlarmDialog = true
                                }
                            }
                        }

                        // Main App Content
                        val pinRepository = remember { com.example.locknote.data.PinRepository(context) }
                        var showPinLogin by remember { mutableStateOf(false) }
                        var showPinSetup by remember { mutableStateOf(false) }
                        var showSecuritySetupDialog by remember { mutableStateOf(false) }

                        if (showSecuritySetupDialog) {
                            AlertDialog(
                                onDismissRequest = { /* Prevent dismiss */ },
                                title = { Text(stringResource(R.string.security_setup_required)) },
                                text = {
                                    androidx.compose.foundation.layout.Column {
                                        Text(stringResource(R.string.security_setup_message))
                                        androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(8.dp))
                                        Text(
                                            text = stringResource(R.string.privacy_policy_title),
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.clickable {
                                                showPrivacyPolicyDialog = true
                                            }
                                        )
                                    }
                                },
                                confirmButton = {
                                    TextButton(
                                        onClick = {
                                            showSecuritySetupDialog = false
                                            val intent = Intent(android.app.admin.DevicePolicyManager.ACTION_SET_NEW_PASSWORD)
                                            startActivity(intent)
                                        }
                                    ) {
                                        Text(stringResource(R.string.setup_device_lock))
                                    }
                                },
                                dismissButton = {
                                    TextButton(
                                        onClick = {
                                            showSecuritySetupDialog = false
                                            showPinSetup = true
                                        }
                                    ) {
                                        Text(stringResource(R.string.create_app_pin))
                                    }
                                }
                            )
                        }

                        if (isAuthenticated) {
                            // Request permissions after successful login
                            LaunchedEffect(Unit) {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                }
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
                                    if (!alarmManager.canScheduleExactAlarms()) {
                                        showExactAlarmDialog = true
                                    }
                                }
                            }
                            LockNoteApp(noteIdToOpen, taskIdToOpen, onPrivacyPolicyClick = { showPrivacyPolicyDialog = true })
                        } else if (showPinSetup) {
                            com.example.locknote.ui.login.PinSetupScreen(
                                onPinSet = { pin ->
                                    pinRepository.savePin(pin)
                                    isAuthenticated = true
                                },
                                onPrivacyPolicyClick = { showPrivacyPolicyDialog = true }
                            )
                        } else if (showPinLogin) {
                            com.example.locknote.ui.login.PinLoginScreen(
                                onPinEntered = { pin ->
                                    pinRepository.verifyPin(pin)
                                },
                                onPrivacyPolicyClick = { showPrivacyPolicyDialog = true },
                                onSuccess = {
                                    isAuthenticated = true
                                }
                            )
                        } else {
                            val isPinPreferred = remember { pinRepository.isPinPreferred() }
                            if (isPinPreferred && pinRepository.hasPin()) {
                                com.example.locknote.ui.login.PinLoginScreen(
                                    onPinEntered = { pin ->
                                        pinRepository.verifyPin(pin)
                                    },
                                    onPrivacyPolicyClick = { showPrivacyPolicyDialog = true },
                                    onSuccess = {
                                        isAuthenticated = true
                                    }
                                )
                            } else {
                                LoginScreen(
                                    autoUnlock = !justAcceptedPrivacyPolicy,
                                    onUnlockClick = {
                                        showBiometricPrompt(
                                            onAuthenticated = { isAuthenticated = true },
                                            onFailed = {
                                                Toast.makeText(this@MainActivity, getString(R.string.authentication_failed), Toast.LENGTH_SHORT).show()
                                            },
                                            onError = { errorCode, errString ->
                                                if (errorCode == androidx.biometric.BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE ||
                                                    errorCode == androidx.biometric.BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED
                                                ) {
                                                    if (pinRepository.hasPin()) {
                                                        showPinLogin = true
                                                    } else {
                                                        showSecuritySetupDialog = true
                                                    }
                                                } else {
                                                    Toast.makeText(
                                                        this@MainActivity,
                                                        getString(R.string.authentication_error, errString),
                                                        Toast.LENGTH_LONG
                                                    ).show()
                                                }
                                            }
                                        )
                                    },
                                    onPrivacyPolicyClick = { showPrivacyPolicyDialog = true }
                                )
                            }
                        }

                        // Privacy Policy Overlay
                        if (showPrivacyPolicyDialog) {
                            com.example.locknote.ui.components.PrivacyPolicyDialog(
                                isViewOnly = true,
                                onDismiss = { showPrivacyPolicyDialog = false }
                            )
                        }
                    } else {
                        // Loading state (isPrivacyPolicyAccepted is null)
                        // You can add a loading indicator here if needed
                    }
                }
            }
        }
    }

    private fun showBiometricPrompt(
        onAuthenticated: () -> Unit,
        onFailed: () -> Unit,
        onError: (Int, CharSequence) -> Unit
    ) {
        biometricPromptManager.showBiometricPrompt(
            title = getString(R.string.biometric_title),
            subtitle = getString(R.string.biometric_subtitle),
            description = getString(R.string.biometric_description),
            onAuthenticated = onAuthenticated,
            onFailed = onFailed,
            onError = onError
        )
    }

    override fun onPause() {
        super.onPause()
        accelerometerSensor.stopListening()
    }

    override fun onResume() {
        super.onResume()
    }
}

@Composable
fun LockNoteApp(noteIdToOpen: Int = -1, taskIdToOpen: Int = -1, onPrivacyPolicyClick: () -> Unit) {
    val navController = rememberNavController()
    val application = LocalContext.current.applicationContext as LockNoteApplication

    MainContent(
        noteIdToOpen, 
        taskIdToOpen, 
        navController, 
        application,
        onPrivacyPolicyClick
    )
}

@Composable
fun MainContent(
    noteIdToOpen: Int,
    taskIdToOpen: Int,
    navController: NavHostController,
    application: LockNoteApplication,
    onPrivacyPolicyClick: () -> Unit
) {
    var hasNavigated by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(noteIdToOpen, taskIdToOpen) {
        if (!hasNavigated) {
            if (noteIdToOpen != -1) {
                navController.navigate(Screen.NoteDetail.createRoute(noteIdToOpen))
                hasNavigated = true
            } else if (taskIdToOpen != -1) {
                navController.navigate(Screen.TaskDetail.createRoute(taskIdToOpen))
                hasNavigated = true
            }
        }
    }

    Scaffold(
        bottomBar = {
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentDestination = navBackStackEntry?.destination
            val showBottomBar = currentDestination?.route !in listOf(Screen.NoteDetail.route, Screen.TaskDetail.route)

            if (showBottomBar) {
                NavigationBar {
                    bottomNavigationItems.forEach { screen ->
                        NavigationBarItem(
                            icon = { Icon(screen.icon, contentDescription = null) },
                            label = { 
                                Text(stringResource(screen.titleResId))
                            },
                            selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true,
                            onClick = {
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ),
                            alwaysShowLabel = false
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(navController, startDestination = Screen.Home.route, Modifier.padding(innerPadding)) {
            composable(Screen.Home.route) { 
                com.example.locknote.ui.home.HomeScreen(
                    navController = navController, 
                    viewModel = viewModel(factory = application.viewModelFactory)
                ) 
            }
            // Notes and Tasks screens are removed as they are merged into Home
            // composable(Screen.Notes.route) { NotesScreen(navController = navController, noteViewModel = viewModel(factory = application.viewModelFactory)) }
            // composable(Screen.Tasks.route) { TasksScreen(navController = navController, taskViewModel = viewModel(factory = application.viewModelFactory)) }
            composable(Screen.Generator.route) { com.example.locknote.ui.generator.GeneratorScreen() }
            composable(Screen.Settings.route) { 
                SettingsScreen(
                    onNavigateToPinSetup = {
                        navController.navigate(Screen.PinSetup.route)
                    },
                    onPrivacyPolicyClick = onPrivacyPolicyClick
                ) 
            }
            composable(Screen.PinSetup.route) {
                val context = LocalContext.current
                val pinRepository = remember { com.example.locknote.data.PinRepository(context) }
                com.example.locknote.ui.login.PinSetupScreen(
                    onPinSet = { pin ->
                        pinRepository.savePin(pin)
                        pinRepository.setPinPreferred(true)
                        navController.popBackStack()
                    },
                    onPrivacyPolicyClick = onPrivacyPolicyClick
                )
            }
            composable(Screen.NoteDetail.route) { backStackEntry ->
                val noteId = backStackEntry.arguments?.getString("noteId")?.toIntOrNull()
                val date = backStackEntry.arguments?.getString("date")?.toLongOrNull()
                NoteDetailScreen(noteId = noteId, initialDate = date, navController = navController, noteViewModel = viewModel(factory = application.viewModelFactory))
            }
            composable(Screen.TaskDetail.route) { backStackEntry ->
                val taskId = backStackEntry.arguments?.getString("taskId")?.toIntOrNull()
                val date = backStackEntry.arguments?.getString("date")?.toLongOrNull()
                TaskDetailScreen(taskId = taskId, initialDate = date, navController = navController, taskViewModel = viewModel(factory = application.viewModelFactory))
            }
            composable(Screen.Calendar.route) {
                com.example.locknote.ui.calendar.CalendarScreen(
                    navController = navController,
                    viewModel = viewModel(factory = application.viewModelFactory)
                )
            }
            composable(Screen.Gallery.route) {
                com.example.locknote.ui.gallery.GalleryScreen(
                    viewModel = viewModel(factory = application.viewModelFactory),
                    onImageClick = { imageId ->
                        navController.navigate(Screen.ImageViewer.createRoute(imageId))
                    }
                )
            }
            composable(Screen.ImageViewer.route) { backStackEntry ->
                val imageId = backStackEntry.arguments?.getString("imageId")?.toIntOrNull()
                if (imageId != null) {
                    com.example.locknote.ui.gallery.ImageViewerScreen(
                        imageId = imageId,
                        viewModel = viewModel(factory = application.viewModelFactory),
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun DefaultPreview() {
    LockNoteTheme {
        LockNoteApp(onPrivacyPolicyClick = {})
    }
}
