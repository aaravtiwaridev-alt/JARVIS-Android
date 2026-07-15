package com.example.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.camera.JarvisCameraPreview
import com.example.data.CommandHistory
import com.example.data.Memory
import com.example.services.JarvisNotificationListener
import com.example.ui.components.JarvisCore
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Screen Routes
object Routes {
    const val SPLASH = "splash"
    const val DASHBOARD = "dashboard"
    const val MEMORY = "memory"
    const val HISTORY = "history"
    const val CAMERA = "camera"
    const val SETTINGS = "settings"
    const val PRIVACY = "privacy"
    const val PERMISSIONS = "permissions"
}

@Composable
fun JarvisApp(
    viewModel: JarvisViewModel,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val backgroundServiceEnabled by viewModel.backgroundServiceEnabled.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            if (currentRoute != Routes.SPLASH) {
                JarvisBottomBar(navController = navController, currentRoute = currentRoute)
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.SPLASH,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Routes.SPLASH) {
                SplashScreen(navController = navController)
            }
            composable(Routes.DASHBOARD) {
                DashboardScreen(viewModel = viewModel, navController = navController)
            }
            composable(Routes.MEMORY) {
                MemoryScreen(viewModel = viewModel)
            }
            composable(Routes.HISTORY) {
                HistoryScreen(viewModel = viewModel)
            }
            composable(Routes.CAMERA) {
                CameraScreen(navController = navController)
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(viewModel = viewModel, navController = navController)
            }
            composable(Routes.PRIVACY) {
                PrivacyScreen(viewModel = viewModel, navController = navController)
            }
            composable(Routes.PERMISSIONS) {
                PermissionsScreen(navController = navController)
            }
        }
    }
}

// ---------------- SPLASH SCREEN ----------------
@Composable
fun SplashScreen(navController: NavController) {
    LaunchedEffect(Unit) {
        delay(2000)
        navController.navigate(Routes.DASHBOARD) {
            popUpTo(Routes.SPLASH) { inclusive = true }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(JarvisDarkBg),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "JARVIS",
                style = MaterialTheme.typography.displayMedium.copy(
                    color = JarvisCyan,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 12.sp,
                    fontFamily = FontFamily.Monospace
                ),
                modifier = Modifier.testTag("splash_title")
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "INITIALIZING NATIVE CORE...",
                color = JarvisBlue,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 2.sp
                )
            )
            Spacer(modifier = Modifier.height(24.dp))
            CircularProgressIndicator(color = JarvisCyan, strokeWidth = 2.dp)
        }
    }
}

// ---------------- BOTTOM NAVIGATION BAR ----------------
@Composable
fun JarvisBottomBar(navController: NavController, currentRoute: String?) {
    Box(
        modifier = Modifier
            .background(Color.Transparent)
            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp, top = 4.dp)
    ) {
        NavigationBar(
            containerColor = JarvisSurface.copy(alpha = 0.92f),
            tonalElevation = 8.dp,
            modifier = Modifier
                .clip(RoundedCornerShape(28.dp))
                .border(1.dp, JarvisDarkGray, RoundedCornerShape(28.dp))
        ) {
            NavigationBarItem(
                icon = { Icon(Icons.Default.Dashboard, contentDescription = "Dashboard") },
                label = { Text("Core", fontSize = 10.sp) },
                selected = currentRoute == Routes.DASHBOARD,
                onClick = { navController.navigate(Routes.DASHBOARD) { launchSingleTop = true } },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = JarvisCyan,
                    selectedTextColor = JarvisCyan,
                    indicatorColor = JarvisDarkBg
                )
            )
            NavigationBarItem(
                icon = { Icon(Icons.Default.Storage, contentDescription = "Memory") },
                label = { Text("Memory", fontSize = 10.sp) },
                selected = currentRoute == Routes.MEMORY,
                onClick = { navController.navigate(Routes.MEMORY) { launchSingleTop = true } },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = JarvisCyan,
                    selectedTextColor = JarvisCyan,
                    indicatorColor = JarvisDarkBg
                )
            )
            NavigationBarItem(
                icon = { Icon(Icons.Default.History, contentDescription = "History") },
                label = { Text("History", fontSize = 10.sp) },
                selected = currentRoute == Routes.HISTORY,
                onClick = { navController.navigate(Routes.HISTORY) { launchSingleTop = true } },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = JarvisCyan,
                    selectedTextColor = JarvisCyan,
                    indicatorColor = JarvisDarkBg
                )
            )
            NavigationBarItem(
                icon = { Icon(Icons.Default.CameraAlt, contentDescription = "Vision") },
                label = { Text("Vision", fontSize = 10.sp) },
                selected = currentRoute == Routes.CAMERA,
                onClick = { navController.navigate(Routes.CAMERA) { launchSingleTop = true } },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = JarvisCyan,
                    selectedTextColor = JarvisCyan,
                    indicatorColor = JarvisDarkBg
                )
            )
            NavigationBarItem(
                icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
                label = { Text("Settings", fontSize = 10.sp) },
                selected = currentRoute == Routes.SETTINGS || currentRoute == Routes.PRIVACY || currentRoute == Routes.PERMISSIONS,
                onClick = { navController.navigate(Routes.SETTINGS) { launchSingleTop = true } },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = JarvisCyan,
                    selectedTextColor = JarvisCyan,
                    indicatorColor = JarvisDarkBg
                )
            )
        }
    }
}

// ---------------- DASHBOARD SCREEN ----------------
@Composable
fun DashboardScreen(viewModel: JarvisViewModel, navController: NavController) {
    val state by viewModel.assistantState.collectAsStateWithLifecycle()
    val rms by viewModel.visualRms.collectAsStateWithLifecycle()
    val textResponse by viewModel.lastResponseText.collectAsStateWithLifecycle()
    val partialSpeech by viewModel.partialSpeechResult.collectAsStateWithLifecycle()
    val assistantName by viewModel.assistantName.collectAsStateWithLifecycle()

    var textInput by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(JarvisDarkBg)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Status Indicators & Title (Sophisticated Dark Style)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = assistantName.uppercase(),
                    style = MaterialTheme.typography.titleLarge.copy(
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp,
                        fontFamily = FontFamily.Monospace
                    )
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val pulseAlpha by rememberInfiniteTransition(label = "indicator").animateFloat(
                        initialValue = 0.4f,
                        targetValue = 1.0f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(1000, easing = LinearEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "dot_pulse"
                    )
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(
                                when (state) {
                                    AssistantState.LISTENING -> JarvisCyan.copy(alpha = pulseAlpha)
                                    AssistantState.SPEAKING -> JarvisGreen.copy(alpha = pulseAlpha)
                                    AssistantState.PROCESSING -> JarvisBlue.copy(alpha = pulseAlpha)
                                    AssistantState.ERROR -> JarvisAmber.copy(alpha = pulseAlpha)
                                    AssistantState.OFFLINE -> Color.Gray
                                    else -> JarvisCyan.copy(alpha = pulseAlpha)
                                }
                            )
                    )
                    Text(
                        text = if (state == AssistantState.OFFLINE) "SYSTEM OFFLINE" else "SYSTEM ACTIVE",
                        color = if (state == AssistantState.OFFLINE) Color.Gray else JarvisCyan,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp
                        )
                    )
                }
            }

            // High-tech circular reactor node container
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(JarvisDarkGray)
                    .border(1.dp, Color.White.copy(alpha = 0.15f), CircleShape)
                    .clickable { navController.navigate(Routes.SETTINGS) },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .border(1.5.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(2.dp))
                )
            }
        }

        Spacer(modifier = Modifier.weight(0.5f))

        // Center animated energy core with high-tech HUD overlays
        Box(
            modifier = Modifier
                .size(240.dp)
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "SYNC_STABLE",
                color = JarvisCyan.copy(alpha = 0.8f),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                ),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .background(JarvisDarkBg)
                    .padding(horizontal = 6.dp)
            )

            JarvisCore(state = state, rms = rms)

            Text(
                text = "LOCAL_MEM_ON",
                color = JarvisCyan.copy(alpha = 0.8f),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                ),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .background(JarvisDarkBg)
                    .padding(horizontal = 6.dp)
            )
        }

        Spacer(modifier = Modifier.weight(0.5f))

        // Partial speech transcript display
        if (partialSpeech.isNotEmpty()) {
            Text(
                text = partialSpeech,
                color = JarvisCyan.copy(alpha = 0.9f),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Conversation / Text reply block with Slate and light typography
        Card(
            colors = CardDefaults.cardColors(containerColor = JarvisSurface.copy(alpha = 0.75f)),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1.3f)
                .border(1.dp, JarvisDarkGray.copy(alpha = 0.8f), RoundedCornerShape(16.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    reverseLayout = true,
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    item {
                        val formattedResponse = if (textResponse.startsWith("\"") && textResponse.endsWith("\"")) {
                            textResponse
                        } else {
                            "\"$textResponse\""
                        }
                        Text(
                            text = formattedResponse,
                            color = Color(0xFFCBD5E1), // slate-300
                            style = MaterialTheme.typography.bodyLarge.copy(
                                lineHeight = 24.sp,
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                fontWeight = FontWeight.Light,
                                textAlign = TextAlign.Center
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("jarvis_response_text")
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Input Controls (Text Input on Left, Mic Button on Right)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Text input field on left
            OutlinedTextField(
                value = textInput,
                onValueChange = { textInput = it },
                placeholder = { Text("Ask JARVIS...", color = Color.Gray) },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("text_command_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedContainerColor = JarvisSurface,
                    unfocusedContainerColor = JarvisSurface,
                    focusedBorderColor = JarvisCyan,
                    unfocusedBorderColor = JarvisDarkGray
                ),
                shape = CircleShape,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (textInput.isNotBlank()) {
                            viewModel.executeCommand(textInput, isVoice = false)
                            textInput = ""
                        }
                    }
                ),
                trailingIcon = {
                    if (textInput.isNotBlank()) {
                        IconButton(
                            onClick = {
                                viewModel.executeCommand(textInput, isVoice = false)
                                textInput = ""
                            },
                            modifier = Modifier.testTag("send_button")
                        ) {
                            Icon(Icons.Default.Send, contentDescription = "Send text command", tint = JarvisCyan)
                        }
                    }
                }
            )

            Spacer(modifier = Modifier.width(12.dp))

            // Action Mic Button on right
            IconButton(
                onClick = {
                    if (state == AssistantState.LISTENING) {
                        viewModel.stopListening()
                    } else {
                        viewModel.startListening()
                    }
                },
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(if (state == AssistantState.LISTENING) JarvisCyan else JarvisSurface)
                    .border(2.dp, JarvisCyan, CircleShape)
                    .testTag("microphone_button")
            ) {
                Icon(
                    imageVector = if (state == AssistantState.LISTENING) Icons.Default.MicOff else Icons.Default.Mic,
                    contentDescription = "Voice Recognition Button",
                    tint = if (state == AssistantState.LISTENING) Color.Black else JarvisCyan
                )
            }
        }
    }
}

// ---------------- MEMORY SCREEN ----------------
@Composable
fun MemoryScreen(viewModel: JarvisViewModel) {
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    var categoryInput by remember { mutableStateOf("Note") }
    var contentInput by remember { mutableStateOf("") }

    val categories = listOf("Note", "Fact", "Reminder", "Custom Command")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(JarvisDarkBg)
            .padding(16.dp)
    ) {
        Text(
            text = "LOCAL DATA MEMORY",
            style = MaterialTheme.typography.titleMedium.copy(
                color = JarvisCyan,
                fontWeight = FontWeight.Bold,
                letterSpacing = 4.sp,
                fontFamily = FontFamily.Monospace
            )
        )
        Spacer(modifier = Modifier.height(16.dp))

        // Form to add memory
        Card(
            colors = CardDefaults.cardColors(containerColor = JarvisSurface),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, JarvisDarkGray, RoundedCornerShape(12.dp))
                .padding(12.dp)
        ) {
            Column {
                Text("Store approved user information:", color = JarvisBlue, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(8.dp))

                // Category selector row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    categories.forEach { cat ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (categoryInput == cat) JarvisCyan.copy(alpha = 0.2f) else JarvisDarkBg)
                                .border(1.dp, if (categoryInput == cat) JarvisCyan else Color.Transparent, RoundedCornerShape(8.dp))
                                .clickable { categoryInput = cat }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text(cat, color = if (categoryInput == cat) JarvisCyan else Color.Gray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = contentInput,
                    onValueChange = { contentInput = it },
                    placeholder = { Text("Memory details...", color = Color.Gray) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = JarvisCyan,
                        unfocusedBorderColor = JarvisDarkGray
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = {
                        if (contentInput.isNotBlank()) {
                            viewModel.addMemory(categoryInput, contentInput)
                            contentInput = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = JarvisCyan),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("ADD MEMORY DATA", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // List of stored memories
        Text("CURRENT ENCRYPTED DATA", color = JarvisBlue, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))

        if (memories.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No local memories stored.", color = Color.Gray)
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(memories) { mem ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = JarvisSurface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .border(1.dp, JarvisDarkGray, RoundedCornerShape(8.dp))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(JarvisCyan.copy(alpha = 0.15f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = mem.category.uppercase(),
                                        color = JarvisCyan,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(mem.content, color = Color.White, fontSize = 14.sp)
                            }
                            IconButton(onClick = { viewModel.deleteMemory(mem.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete memory", tint = JarvisAmber)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------- HISTORY SCREEN ----------------
@Composable
fun HistoryScreen(viewModel: JarvisViewModel) {
    val history by viewModel.history.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(JarvisDarkBg)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "COMMAND LOGS",
                style = MaterialTheme.typography.titleMedium.copy(
                    color = JarvisCyan,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 4.sp,
                    fontFamily = FontFamily.Monospace
                )
            )
            TextButton(onClick = { viewModel.clearAllHistory() }) {
                Text("CLEAR ALL", color = JarvisAmber, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        if (history.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No session commands logged.", color = Color.Gray)
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(history) { log ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = JarvisSurface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .border(1.dp, JarvisDarkGray, RoundedCornerShape(8.dp))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (log.isVoice) Icons.Default.Mic else Icons.Default.Keyboard,
                                        contentDescription = "Command Mode",
                                        tint = JarvisBlue,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Command:", color = JarvisBlue, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                IconButton(
                                    onClick = { viewModel.deleteHistoryItem(log.id) },
                                    modifier = Modifier.size(20.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Delete", tint = Color.Gray, modifier = Modifier.size(14.dp))
                                }
                            }
                            Text(log.command, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)

                            Divider(color = JarvisDarkGray, modifier = Modifier.padding(vertical = 8.dp))

                            Text("JARVIS:", color = JarvisGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(log.response, color = Color.LightGray, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

// ---------------- VISION (CAMERA) SCREEN ----------------
@Composable
fun CameraScreen(navController: NavController) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(JarvisDarkBg)
    ) {
        if (hasCameraPermission) {
            Box(modifier = Modifier.fillMaxSize()) {
                JarvisCameraPreview(modifier = Modifier.fillMaxSize())

                // HUD overlay
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "JARVIS COGNITIVE HUD",
                            color = JarvisCyan,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            modifier = Modifier
                                .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                                .padding(6.dp)
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(JarvisGreen.copy(alpha = 0.2f))
                                .border(1.dp, JarvisGreen, RoundedCornerShape(4.dp))
                                .padding(6.dp)
                        ) {
                            Text("ACTIVE", color = JarvisGreen, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                        }
                    }

                    // Sci-fi crosshair drawing in HUD center
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .align(Alignment.CenterHorizontally)
                            .border(2.dp, JarvisCyan.copy(alpha = 0.5f), CircleShape)
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                            .padding(12.dp)
                    ) {
                        Text("COMPUTER VISION & OBJECT DETECTION MODULE", color = JarvisBlue, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        Text("Architecture set up for future scene interpretation and object recognition.", color = Color.White, fontSize = 12.sp)
                    }
                }
            }
        } else {
            // Permission request block
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Default.CameraAlt, contentDescription = null, tint = JarvisCyan, modifier = Modifier.size(64.dp))
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "CAMERA ACCESS REQUIRED",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 2.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "JARVIS needs permission to access the camera to run optical tracking and vision intelligence modules.",
                    color = Color.Gray,
                    textAlign = TextAlign.Center,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                    colors = ButtonDefaults.buttonColors(containerColor = JarvisCyan)
                ) {
                    Text("GRANT PERMISSION", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ---------------- SETTINGS SCREEN ----------------
@Composable
fun SettingsScreen(viewModel: JarvisViewModel, navController: NavController) {
    val userName by viewModel.userName.collectAsStateWithLifecycle()
    val assistantName by viewModel.assistantName.collectAsStateWithLifecycle()
    val language by viewModel.language.collectAsStateWithLifecycle()
    val speechEnabled by viewModel.speechEnabled.collectAsStateWithLifecycle()
    val backgroundServiceEnabled by viewModel.backgroundServiceEnabled.collectAsStateWithLifecycle()

    var editUser by remember { mutableStateOf("") }
    var editAssistant by remember { mutableStateOf("") }

    LaunchedEffect(userName, assistantName) {
        editUser = userName
        editAssistant = assistantName
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(JarvisDarkBg)
            .padding(16.dp)
    ) {
        Text(
            text = "SYSTEM SETTINGS",
            style = MaterialTheme.typography.titleMedium.copy(
                color = JarvisCyan,
                fontWeight = FontWeight.Bold,
                letterSpacing = 4.sp,
                fontFamily = FontFamily.Monospace
            )
        )
        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = JarvisSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, JarvisDarkGray, RoundedCornerShape(12.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("IDENTITY CONFIGURATION", color = JarvisBlue, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = editUser,
                            onValueChange = { editUser = it },
                            label = { Text("User Name", color = Color.Gray) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = JarvisCyan,
                                unfocusedBorderColor = JarvisDarkGray
                            ),
                            trailingIcon = {
                                IconButton(onClick = { viewModel.updateUserName(editUser) }) {
                                    Icon(Icons.Default.Save, contentDescription = "Save", tint = JarvisCyan)
                                }
                            }
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = editAssistant,
                            onValueChange = { editAssistant = it },
                            label = { Text("Assistant Name", color = Color.Gray) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = JarvisCyan,
                                unfocusedBorderColor = JarvisDarkGray
                            ),
                            trailingIcon = {
                                IconButton(onClick = { viewModel.updateAssistantName(editAssistant) }) {
                                    Icon(Icons.Default.Save, contentDescription = "Save", tint = JarvisCyan)
                                }
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = JarvisSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, JarvisDarkGray, RoundedCornerShape(12.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("VOICE & ACCESSIBILITY", color = JarvisBlue, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Speech Output", color = Color.White)
                                Text("Speak responses aloud using native TTS", color = Color.Gray, fontSize = 11.sp)
                            }
                            Switch(
                                checked = speechEnabled,
                                onCheckedChange = { viewModel.updateSpeechEnabled(it) },
                                colors = SwitchDefaults.colors(checkedThumbColor = JarvisCyan)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text("Language Profile: ${language.uppercase()}", color = Color.White)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            listOf("en" to "English", "hi" to "Hindi", "hinglish" to "Hinglish").forEach { (code, label) ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (language == code) JarvisCyan.copy(alpha = 0.2f) else JarvisDarkBg)
                                        .border(1.dp, if (language == code) JarvisCyan else Color.Transparent, RoundedCornerShape(8.dp))
                                        .clickable { viewModel.updateLanguage(code) }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(label, color = if (language == code) JarvisCyan else Color.Gray, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = JarvisSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, JarvisDarkGray, RoundedCornerShape(12.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("AI PROVIDER", color = JarvisBlue, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text("Choose any provider — not locked to Gemini", color = Color.Gray, fontSize = 11.sp)
                        Spacer(modifier = Modifier.height(12.dp))

                        val aiProvider by viewModel.aiProvider.collectAsStateWithLifecycle()
                        val aiApiKey by viewModel.aiApiKey.collectAsStateWithLifecycle()
                        val aiModel by viewModel.aiModel.collectAsStateWithLifecycle()
                        val aiBaseUrl by viewModel.aiBaseUrl.collectAsStateWithLifecycle()

                        var selectedProvider by remember { mutableStateOf(aiProvider) }
                        var editApiKey by remember { mutableStateOf("") }
                        var editModel by remember { mutableStateOf("") }
                        var editBaseUrl by remember { mutableStateOf("") }

                        LaunchedEffect(aiProvider, aiApiKey, aiModel, aiBaseUrl) {
                            selectedProvider = aiProvider
                            editApiKey = aiApiKey
                            editModel = aiModel
                            editBaseUrl = aiBaseUrl
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            com.example.data.ProviderDefaults.map.forEach { (key, meta) ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selectedProvider == key) JarvisCyan.copy(alpha = 0.2f) else JarvisDarkBg)
                                        .border(1.dp, if (selectedProvider == key) JarvisCyan else Color.Transparent, RoundedCornerShape(8.dp))
                                        .clickable { selectedProvider = key }
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Text(meta.label, color = if (selectedProvider == key) JarvisCyan else Color.Gray, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        if (selectedProvider == "custom") {
                            OutlinedTextField(
                                value = editBaseUrl,
                                onValueChange = { editBaseUrl = it },
                                label = { Text("Base URL (OpenAI-compatible endpoint)", color = Color.Gray) },
                                placeholder = { Text("e.g. https://openrouter.ai/api or http://10.0.2.2:11434", color = Color.DarkGray, fontSize = 11.sp) },
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = JarvisCyan,
                                    unfocusedBorderColor = JarvisDarkGray
                                )
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                        }

                        OutlinedTextField(
                            value = editModel,
                            onValueChange = { editModel = it },
                            label = { Text("Model (optional — blank = provider default)", color = Color.Gray) },
                            placeholder = { Text(com.example.data.ProviderDefaults.map[selectedProvider]?.defaultModel?.ifBlank { "e.g. llama-3.1-70b" } ?: "", color = Color.DarkGray, fontSize = 11.sp) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = JarvisCyan,
                                unfocusedBorderColor = JarvisDarkGray
                            )
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = editApiKey,
                            onValueChange = { editApiKey = it },
                            label = { Text(if (selectedProvider == "custom") "API Key (optional for local endpoints)" else "API Key", color = Color.Gray) },
                            placeholder = { Text("Paste your API key", color = Color.DarkGray, fontSize = 11.sp) },
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = JarvisCyan,
                                unfocusedBorderColor = JarvisDarkGray
                            ),
                            trailingIcon = {
                                Row {
                                    IconButton(onClick = {
                                        viewModel.updateAiProvider(selectedProvider)
                                        viewModel.updateAiApiKey(editApiKey.trim())
                                        viewModel.updateAiModel(editModel.trim())
                                        viewModel.updateAiBaseUrl(editBaseUrl.trim())
                                    }) {
                                        Icon(Icons.Default.Save, contentDescription = "Save", tint = JarvisCyan)
                                    }
                                    IconButton(onClick = {
                                        viewModel.deleteAiApiKey()
                                        editApiKey = ""
                                    }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete key", tint = JarvisAmber)
                                    }
                                }
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = JarvisSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, JarvisDarkGray, RoundedCornerShape(12.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("DASHBOARDS & SECURE LINKS", color = JarvisBlue, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = { navController.navigate(Routes.PRIVACY) },
                            colors = ButtonDefaults.buttonColors(containerColor = JarvisDarkGray),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Security, contentDescription = null, tint = JarvisCyan)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("GO TO PRIVACY DASHBOARD", color = Color.White)
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Button(
                            onClick = { navController.navigate(Routes.PERMISSIONS) },
                            colors = ButtonDefaults.buttonColors(containerColor = JarvisDarkGray),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = JarvisCyan)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("GO TO PERMISSIONS MANAGER", color = Color.White)
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))

                Card(
                    colors = CardDefaults.cardColors(containerColor = JarvisSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, JarvisDarkGray, RoundedCornerShape(12.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("AI CONNECTION STATUS", color = JarvisBlue, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(12.dp))

                        val statusState by viewModel.geminiStatus.collectAsStateWithLifecycle()
                        val activeProvider by viewModel.aiProvider.collectAsStateWithLifecycle()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                com.example.data.ProviderDefaults.map[activeProvider]?.label ?: "AI Provider",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                            
                            val statusText: String
                            val statusColor: Color
                            when (statusState) {
                                "NOT CONFIGURED" -> {
                                    statusText = "NOT CONFIGURED"
                                    statusColor = JarvisAmber
                                }
                                "AUTHENTICATION ERROR" -> {
                                    statusText = "AUTHENTICATION ERROR"
                                    statusColor = Color.Red
                                }
                                "CONNECTED" -> {
                                    statusText = "CONNECTED"
                                    statusColor = JarvisGreen
                                }
                                else -> {
                                    statusText = statusState
                                    statusColor = JarvisBlue
                                }
                            }

                            Text(
                                text = statusText,
                                color = statusColor,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier
                                    .background(statusColor.copy(alpha = 0.1f), RoundedCornerShape(4.dp))
                                    .border(1.dp, statusColor, RoundedCornerShape(4.dp))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------------- PRIVACY DASHBOARD SCREEN ----------------
@Composable
fun PrivacyScreen(viewModel: JarvisViewModel, navController: NavController) {
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val backgroundServiceEnabled by viewModel.backgroundServiceEnabled.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(JarvisDarkBg)
            .padding(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            IconButton(onClick = { navController.popBackStack() }) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = JarvisCyan)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "PRIVACY DASHBOARD",
                style = MaterialTheme.typography.titleMedium.copy(
                    color = JarvisCyan,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 4.sp,
                    fontFamily = FontFamily.Monospace
                )
            )
        }
        Spacer(modifier = Modifier.height(16.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = JarvisSurface),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, JarvisDarkGray, RoundedCornerShape(12.dp))
                .padding(16.dp)
        ) {
            Column {
                Text("PRIVACY MATRIX STATUS", color = JarvisBlue, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Microphone State", color = Color.White)
                    Text("IDLE / BOUND", color = JarvisGreen, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                Divider(color = JarvisDarkGray, modifier = Modifier.padding(vertical = 12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Camera Access", color = Color.White)
                    Text("EXPLICIT ONLY", color = JarvisCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                Divider(color = JarvisDarkGray, modifier = Modifier.padding(vertical = 12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Stored Memory Facts", color = Color.White)
                    Text("${memories.size} Items", color = JarvisCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                Divider(color = JarvisDarkGray, modifier = Modifier.padding(vertical = 12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Logged Command History", color = Color.White)
                    Text("${history.size} Entries", color = JarvisCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                Divider(color = JarvisDarkGray, modifier = Modifier.padding(vertical = 12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Background Service Status", color = Color.White)
                    Text(
                        if (backgroundServiceEnabled) "RUNNING" else "STOPPED",
                        color = if (backgroundServiceEnabled) JarvisGreen else Color.Gray,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Privacy Controls
        Text("SECURE CONTROLS", color = JarvisBlue, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = { viewModel.clearAllMemories() },
            colors = ButtonDefaults.buttonColors(containerColor = JarvisDarkGray),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, JarvisAmber, RoundedCornerShape(24.dp))
        ) {
            Icon(Icons.Default.DeleteForever, contentDescription = null, tint = JarvisAmber)
            Spacer(modifier = Modifier.width(8.dp))
            Text("DELETE ALL MEMORIES", color = JarvisAmber, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = { viewModel.clearAllHistory() },
            colors = ButtonDefaults.buttonColors(containerColor = JarvisDarkGray),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, JarvisAmber, RoundedCornerShape(24.dp))
        ) {
            Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = JarvisAmber)
            Spacer(modifier = Modifier.width(8.dp))
            Text("CLEAR LOGGED HISTORY", color = JarvisAmber, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = { viewModel.deleteAiApiKey() },
            colors = ButtonDefaults.buttonColors(containerColor = JarvisDarkGray),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, JarvisAmber, RoundedCornerShape(24.dp))
        ) {
            Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = JarvisAmber)
            Spacer(modifier = Modifier.width(8.dp))
            Text("DELETE STORED API KEY", color = JarvisAmber, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = { viewModel.updateBackgroundServiceEnabled(false) },
            colors = ButtonDefaults.buttonColors(containerColor = JarvisDarkGray),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color.Gray, RoundedCornerShape(24.dp))
        ) {
            Icon(Icons.Default.StopCircle, contentDescription = null, tint = Color.Gray)
            Spacer(modifier = Modifier.width(8.dp))
            Text("STOP JARVIS BACKGROUND SYSTEMS", color = Color.White)
        }
    }
}

// ---------------- PERMISSIONS MANAGER SCREEN ----------------
@Composable
fun PermissionsScreen(navController: NavController) {
    val context = LocalContext.current

    var audioGranted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }
    var cameraGranted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var notificationsGranted by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    // Checking Notification Listener Service Binding Access
    var notificationListenerGranted by remember {
        mutableStateOf(JarvisNotificationListener.isConnected)
    }

    val audioLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { audioGranted = it }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { cameraGranted = it }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { notificationsGranted = it }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(JarvisDarkBg)
            .padding(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            IconButton(onClick = { navController.popBackStack() }) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = JarvisCyan)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "PERMISSIONS CENTER",
                style = MaterialTheme.typography.titleMedium.copy(
                    color = JarvisCyan,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 4.sp,
                    fontFamily = FontFamily.Monospace
                )
            )
        }
        Spacer(modifier = Modifier.height(16.dp))

        // Audio mic permission
        PermissionItem(
            title = "Microphone Access",
            description = "Required for standard voice command parsing and wake-phrase monitoring operations.",
            statusLabel = if (audioGranted) "GRANTED" else "REQUIRED",
            statusColor = if (audioGranted) JarvisGreen else JarvisAmber,
            onActionClick = { audioLauncher.launch(Manifest.permission.RECORD_AUDIO) }
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Camera permission
        PermissionItem(
            title = "Camera Intelligence",
            description = "Optional permission required to activate JARVIS optical vision scanning HUD.",
            statusLabel = if (cameraGranted) "GRANTED" else "OPTIONAL",
            statusColor = if (cameraGranted) JarvisGreen else JarvisBlue,
            onActionClick = { cameraLauncher.launch(Manifest.permission.CAMERA) }
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Post Notifications permission (Android 13+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            PermissionItem(
                title = "Notification Delivery",
                description = "Required to display persistent background monitoring channels in status drawer.",
                statusLabel = if (notificationsGranted) "GRANTED" else "REQUIRED",
                statusColor = if (notificationsGranted) JarvisGreen else JarvisAmber,
                onActionClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
            )

            Spacer(modifier = Modifier.height(12.dp))
        }

        // Notification Listener dangerous access
        PermissionItem(
            title = "System Notification Listener",
            description = "Allows JARVIS to securely parse messages, read out notifications aloud and handle direct remote inputs.",
            statusLabel = if (notificationListenerGranted) "ACTIVE" else "NOT CONNECTED",
            statusColor = if (notificationListenerGranted) JarvisGreen else JarvisBlue,
            onActionClick = {
                val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
        )
    }
}

@Composable
fun PermissionItem(
    title: String,
    description: String,
    statusLabel: String,
    statusColor: Color,
    onActionClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = JarvisSurface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, JarvisDarkGray, RoundedCornerShape(12.dp))
            .padding(14.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(statusColor.copy(alpha = 0.15f))
                        .border(1.dp, statusColor, RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(statusLabel, color = statusColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(description, color = Color.Gray, fontSize = 12.sp)
            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = onActionClick,
                colors = ButtonDefaults.buttonColors(containerColor = JarvisDarkBg),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, JarvisCyan, RoundedCornerShape(24.dp))
            ) {
                Text("CONFIGURE / AUTHORIZE", color = JarvisCyan, fontWeight = FontWeight.Bold)
            }
        }
    }
}
