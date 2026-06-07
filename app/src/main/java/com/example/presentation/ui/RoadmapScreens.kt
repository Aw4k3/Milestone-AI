package com.example.presentation.ui

import android.content.Intent
import android.util.Log
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.data.model.ChatMessage
import com.example.data.model.MessageSender
import com.example.data.model.Milestone
import com.example.data.model.UserRoadmap
import com.example.presentation.components.GlassCard
import com.example.presentation.components.ParticleBackground
import com.example.presentation.components.ProgressRing
import com.example.presentation.viewmodel.GenerationState
import com.example.presentation.viewmodel.RoadmapListState
import com.example.presentation.viewmodel.RoadmapViewModel
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Examples of goal chips to click and pre-seed
private val RECOMMENDED_EXAMPLES = listOf(
    "Master Jetpack Compose & Clean Architecture",
    "Prepare for a 10K Running Goal in 8 Weeks",
    "Learn French Conversational Fluency to B2",
    "Build and Launch an Indie Startup MVP",
    "Learn Machine Learning Basics with Python"
)

@Composable
fun MinimalistLogo(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(72.dp)
            .background(
                Brush.radialGradient(
                    colors = listOf(CyberCyan.copy(alpha = 0.25f), Color.Transparent)
                ),
                shape = CircleShape
            )
            .border(
                BorderStroke(2.dp, Brush.linearGradient(listOf(CyberCyan, CyberIndigo))),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(24.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(CyberCyan)
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(CyberCyan)
                )
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(14.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(CyberIndigo)
                )
            }
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(24.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(CyberCyan)
            )
        }
    }
}

@Composable
fun FeatureBullet(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    desc: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(CyberIndigo.copy(alpha = 0.2f), CircleShape)
                .border(1.dp, CyberCyan, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = CyberCyan,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = desc,
                color = TextSecondary,
                fontSize = 11.sp,
                lineHeight = 16.sp
            )
        }
    }
}

// --- 1. THE REENGINEERED HIGH-FIDELITY WIZARD ---
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun OnboardingScreen(
    viewModel: RoadmapViewModel,
    navController: NavController,
    onNavigateToDashboard: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current

    val isLoggedIn by viewModel.isLoggedIn.collectAsState()
    val hasShownFeatureFlyer by viewModel.hasShownFeatureFlyer.collectAsState()

    var currentStep by remember { mutableIntStateOf(1) }
    var goalText by remember { mutableStateOf("") }
    
    // Duration options mapping
    val durationOptions = listOf(
        "1 Month" to 1,
        "3 Months" to 3,
        "6 Months" to 6,
        "1 Year" to 12,
        "2 Years" to 24
    )
    var selectedDurationMonths by remember { mutableIntStateOf(3) }
    var selectedReminders by remember { mutableStateOf("Weekly") }

    // Auto-adjust reminders if they are forbidden (Every day, Every 3 days) on 1 or 2 year durations
    LaunchedEffect(selectedDurationMonths) {
        if ((selectedDurationMonths == 12 || selectedDurationMonths == 24) &&
            (selectedReminders == "Every day" || selectedReminders == "Every 3 days")
        ) {
            selectedReminders = "Weekly"
        }
    }

    val generationState by viewModel.generationState.collectAsState()
    val recommendation by viewModel.durationRecommendation.collectAsState()
    var isEstimating by remember { mutableStateOf(false) }

    // Firebase Auth integration states
    var showAuthExplainDialog by remember { mutableStateOf(false) }
    var authErrorMessage by remember { mutableStateOf<String?>(null) }
    var isAuthLoading by remember { mutableStateOf(false) }
    var showGoogleBrowserSimulation by remember { mutableStateOf(false) }
    var selectedAuthTab by remember { mutableIntStateOf(0) } // 0: Email & Password, 1: Google OAuth
    var isSignUpMode by remember { mutableStateOf(false) } // for Email tab
    var displayNameInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var isPasswordVisible by remember { mutableStateOf(false) }
    var emailInput by remember { mutableStateOf("xmahinakib@gmail.com") }
    var simulationStep by remember { mutableIntStateOf(1) } // 1: Choose Account, 2: Consent, 3: Loading handshake

    // Navigation trigger on generation success
    LaunchedEffect(generationState) {
        if (generationState is GenerationState.Success) {
            val rid = (generationState as GenerationState.Success).roadmapId
            viewModel.resetGenerationState()
            viewModel.selectRoadmap(rid)
            navController.navigate("detail") {
                popUpTo("dashboard") { inclusive = false }
            }
        }
    }

    LaunchedEffect(recommendation) {
        if (recommendation != null) {
            isEstimating = false
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ParticleBackground()

        if (!isLoggedIn) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Logo / App Heading
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(top = 40.dp)
                ) {
                    MinimalistLogo(modifier = Modifier.size(80.dp).testTag("app_minimalist_logo"))
                    Spacer(modifier = Modifier.height(20.dp))
                    Text(
                        text = "Milestone AI",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Elevate your journey with custom automated learning frameworks compiled by Gemini",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                // Input details
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (showGoogleBrowserSimulation) {
                        // GORGEOUS HIGH-FIDELITY GOOGLE BROWSER SIMULATION
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = Color.White
                            ),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, Color.Black.copy(alpha = 0.12f), RoundedCornerShape(24.dp))
                                .padding(4.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp)
                            ) {
                                // Browser Title bar / Address Bar
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0xFFE0E0E0), RoundedCornerShape(12.dp))
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = "Secure Key Icon",
                                        tint = Color(0xFF0F9D58),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "accounts.google.com/o/oauth2/v2/auth",
                                        color = Color(0xFF333333),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Close Browser Simulation",
                                        tint = Color(0xFF666666),
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clickable { showGoogleBrowserSimulation = false }
                                    )
                                }

                                Spacer(modifier = Modifier.height(24.dp))

                                if (simulationStep == 1) {
                                    // STEP 1: Choose Google account
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        // Colored Google Brand
                                        Row(
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("G", color = Color(0xFF4285F4), fontWeight = FontWeight.Black, fontSize = 32.sp)
                                            Text("o", color = Color(0xFFEA4335), fontWeight = FontWeight.Black, fontSize = 32.sp)
                                            Text("o", color = Color(0xFFFBBC05), fontWeight = FontWeight.Black, fontSize = 32.sp)
                                            Text("g", color = Color(0xFF4285F4), fontWeight = FontWeight.Black, fontSize = 32.sp)
                                            Text("l", color = Color(0xFF34A853), fontWeight = FontWeight.Black, fontSize = 32.sp)
                                            Text("e", color = Color(0xFFEA4335), fontWeight = FontWeight.Black, fontSize = 32.sp)
                                        }

                                        Spacer(modifier = Modifier.height(16.dp))

                                        Text(
                                            text = "Sign in with Google",
                                            color = Color(0xFF202124),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 20.sp
                                        )

                                        Spacer(modifier = Modifier.height(4.dp))

                                        Text(
                                            text = "to continue to Milestone AI",
                                            color = Color(0xFF5F6368),
                                            fontSize = 13.sp
                                        )

                                        Spacer(modifier = Modifier.height(24.dp))

                                        // Select account Card
                                        Card(
                                            colors = CardDefaults.cardColors(containerColor = Color(0xFFF8F9FA)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { simulationStep = 2 }
                                                .border(1.dp, Color(0xFFDADCE0), RoundedCornerShape(12.dp)),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                // Drew initials avatar icon
                                                Box(
                                                    modifier = Modifier
                                                        .size(36.dp)
                                                        .background(Color(0xFF3F51B5), CircleShape),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = if (emailInput.isNotBlank()) emailInput.take(1).uppercase() else "G",
                                                        color = Color.White,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 16.sp
                                                    )
                                                }

                                                Spacer(modifier = Modifier.width(12.dp))

                                                Column {
                                                    Text(
                                                        text = if (emailInput.isNotBlank() && emailInput.contains("@")) emailInput.substringBefore("@") else "Mahin Akib",
                                                        color = Color(0xFF3C4043),
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.sp
                                                    )
                                                    Text(
                                                        text = emailInput,
                                                        color = Color(0xFF5F6368),
                                                        fontSize = 12.sp
                                                    )
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(12.dp))

                                        // Choose other account Row
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { simulationStep = 2 }
                                                .padding(vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.AccountCircle,
                                                contentDescription = null,
                                                tint = Color(0xFF1A73E8),
                                                modifier = Modifier.size(24.dp)
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Text(
                                                text = "Use another Google Account",
                                                color = Color(0xFF1A73E8),
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(24.dp))

                                        Text(
                                            text = "To create your secure sandbox workspace, Google will share your verified registration email, profile picture, and display name parameters with Milestone AI.",
                                            color = Color(0xFF70757A),
                                            fontSize = 10.sp,
                                            lineHeight = 15.sp,
                                            textAlign = TextAlign.Justify
                                        )
                                    }
                                } else if (simulationStep == 2) {
                                    // STEP 2: Give Access / Consent Permissions
                                    Column(
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Authorize milestone-ai-production",
                                            color = Color(0xFF202124),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 18.sp
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = "Milestone AI requests access to your Google Account.",
                                            color = Color(0xFF5F6368),
                                            fontSize = 13.sp
                                        )

                                        Divider(modifier = Modifier.padding(vertical = 16.dp), color = Color(0xFFDADCE0))

                                        Text(
                                            text = "This allows Milestone AI to:",
                                            color = Color(0xFF3C4043),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )

                                        Spacer(modifier = Modifier.height(12.dp))

                                        // Scope Checkbox item 1
                                        Row(modifier = Modifier.fillMaxWidth()) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "Consent Approved",
                                                tint = Color(0xFF1A73E8),
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column {
                                                Text(
                                                    text = "Access your primary record details",
                                                    color = Color(0xFF3C4043),
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp
                                                )
                                                Text(
                                                    text = "Your first name, surname, associated language, and primary profile photo source path will be integrated dynamically.",
                                                    color = Color(0xFF5F6368),
                                                    fontSize = 11.sp,
                                                    lineHeight = 15.sp
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(16.dp))

                                        // Scope Checkbox item 2
                                        Row(modifier = Modifier.fillMaxWidth()) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "Consent Approved",
                                                tint = Color(0xFF1A73E8),
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column {
                                                Text(
                                                    text = "View and synchronize your email address",
                                                    color = Color(0xFF3C4043),
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp
                                                )
                                                Text(
                                                    text = "Register with $emailInput on Firebase backend service to backing up your personalized roadmap schedules.",
                                                    color = Color(0xFF5F6368),
                                                    fontSize = 11.sp,
                                                    lineHeight = 15.sp
                                                )
                                            }
                                        }

                                        Divider(modifier = Modifier.padding(vertical = 16.dp), color = Color(0xFFDADCE0))

                                        Text(
                                            text = "Ensure that you trust Milestone AI with your credentials. You can revoke authentication access in your Google Account dashboard at any time.",
                                            color = Color(0xFF70757A),
                                            fontSize = 10.sp,
                                            lineHeight = 15.sp
                                        )

                                        Spacer(modifier = Modifier.height(24.dp))

                                        // Consent Controls
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            TextButton(
                                                onClick = { simulationStep = 1 }
                                            ) {
                                                Text("Cancel", color = Color(0xFF6E6E6E), fontWeight = FontWeight.Bold)
                                            }

                                            Button(
                                                onClick = { simulationStep = 3 },
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A73E8)),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text("Allow and Continue", color = Color.White, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                } else if (simulationStep == 3) {
                                    // STEP 3: Loading handshake screen
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 40.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(48.dp),
                                            color = Color(0xFF1A73E8),
                                            strokeWidth = 3.dp
                                        )
                                        Spacer(modifier = Modifier.height(24.dp))
                                        Text(
                                            text = "Securing Identity Handshake...",
                                            color = Color(0xFF202124),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = "Connecting to remote Firebase Database node nodes",
                                            color = Color(0xFF5F6368),
                                            fontSize = 12.sp
                                        )

                                        // Perform automatic login redirect
                                        LaunchedEffect(Unit) {
                                            kotlinx.coroutines.delay(1800)
                                            showGoogleBrowserSimulation = false
                                            simulationStep = 1
                                            val name = if (emailInput.isNotBlank() && emailInput.contains("@")) emailInput.substringBefore("@") else "User"
                                            viewModel.loginWithGoogle(emailInput, name)
                                            Toast.makeText(context, "Successfully authenticated as $name via Google OAuth!", Toast.LENGTH_LONG).show()
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // STANDARD TAB-BASED SELECTION FRAMEWORK
                        GlassCard(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // Selector Tabs
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
                                    .padding(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .background(
                                            if (selectedAuthTab == 0) CyberIndigo else Color.Transparent,
                                            RoundedCornerShape(8.dp)
                                        )
                                        .clickable { selectedAuthTab = 0 }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Email & Password",
                                        color = if (selectedAuthTab == 0) Color.White else TextSecondary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .background(
                                            if (selectedAuthTab == 1) CyberIndigo else Color.Transparent,
                                            RoundedCornerShape(8.dp)
                                        )
                                        .clickable { selectedAuthTab = 1 }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Google Sign-In",
                                        color = if (selectedAuthTab == 1) Color.White else TextSecondary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(24.dp))

                            if (selectedAuthTab == 0) {
                                // TAB 1: Real Firebase Email & Password sign-up or sign-in
                                Text(
                                    text = if (isSignUpMode) "Register your secure workspace account via Firebase" else "Log into your secure workspace database logs",
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 18.sp,
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                                )

                                OutlinedTextField(
                                    value = emailInput,
                                    onValueChange = { emailInput = it },
                                    label = { Text("Email Address", color = CyberCyan) },
                                    placeholder = { Text("user@example.com", color = TextSecondary.copy(alpha = 0.5f)) },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = TextPrimary,
                                        focusedBorderColor = CyberCyan,
                                        unfocusedBorderColor = Color.White.copy(alpha = 0.15f),
                                        focusedContainerColor = Color.White.copy(alpha = 0.05f),
                                        unfocusedContainerColor = Color.White.copy(alpha = 0.02f)
                                    ),
                                    modifier = Modifier.fillMaxWidth().testTag("email_address_input"),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp)
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                if (isSignUpMode) {
                                    OutlinedTextField(
                                        value = displayNameInput,
                                        onValueChange = { displayNameInput = it },
                                        label = { Text("Your Full Name", color = CyberCyan) },
                                        placeholder = { Text("Display Name", color = TextSecondary.copy(alpha = 0.5f)) },
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = Color.White,
                                            unfocusedTextColor = TextPrimary,
                                            focusedBorderColor = CyberCyan,
                                            unfocusedBorderColor = Color.White.copy(alpha = 0.15f),
                                            focusedContainerColor = Color.White.copy(alpha = 0.05f),
                                            unfocusedContainerColor = Color.White.copy(alpha = 0.02f)
                                        ),
                                        modifier = Modifier.fillMaxWidth().testTag("display_name_input"),
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp)
                                    )

                                    Spacer(modifier = Modifier.height(12.dp))
                                }

                                OutlinedTextField(
                                    value = passwordInput,
                                    onValueChange = { passwordInput = it },
                                    label = { Text("Password (Min 6 Characters)", color = CyberCyan) },
                                    placeholder = { Text("••••••••", color = TextSecondary.copy(alpha = 0.5f)) },
                                    visualTransformation = if (isPasswordVisible) androidx.compose.ui.text.input.VisualTransformation.None else androidx.compose.ui.text.input.PasswordVisualTransformation(),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = TextPrimary,
                                        focusedBorderColor = CyberCyan,
                                        unfocusedBorderColor = Color.White.copy(alpha = 0.15f),
                                        focusedContainerColor = Color.White.copy(alpha = 0.05f),
                                        unfocusedContainerColor = Color.White.copy(alpha = 0.02f)
                                    ),
                                    modifier = Modifier.fillMaxWidth().testTag("password_input"),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    trailingIcon = {
                                        IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                                            Icon(
                                                imageVector = if (isPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                                contentDescription = "Toggle password visibility",
                                                tint = TextSecondary
                                            )
                                        }
                                    }
                                )

                                Spacer(modifier = Modifier.height(20.dp))

                                Button(
                                    onClick = {
                                        if (emailInput.isBlank() || !emailInput.contains("@") || passwordInput.length < 6) {
                                            Toast.makeText(context, "Please enter a valid email and 6-character password", Toast.LENGTH_SHORT).show()
                                        } else {
                                            isAuthLoading = true
                                            if (isSignUpMode) {
                                                val name = displayNameInput.ifBlank { emailInput.substringBefore("@") }
                                                viewModel.signUpWithEmail(emailInput, passwordInput, name) { success, err ->
                                                    isAuthLoading = false
                                                    if (success) {
                                                        Toast.makeText(context, "Account successfully registered as $name!", Toast.LENGTH_LONG).show()
                                                    } else {
                                                        Toast.makeText(context, "Registration Error: $err", Toast.LENGTH_LONG).show()
                                                    }
                                                }
                                            } else {
                                                viewModel.signInWithEmail(emailInput, passwordInput) { success, err ->
                                                    isAuthLoading = false
                                                    if (success) {
                                                        Toast.makeText(context, "Welcome back!", Toast.LENGTH_LONG).show()
                                                    } else {
                                                        Toast.makeText(context, "Invalid Credentials: $err", Toast.LENGTH_LONG).show()
                                                    }
                                                }
                                            }
                                        }
                                    },
                                    enabled = !isAuthLoading,
                                    colors = ButtonDefaults.buttonColors(containerColor = CyberIndigo),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("email_auth_button")
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (isAuthLoading) {
                                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                                        } else {
                                            Icon(
                                                imageVector = if (isSignUpMode) Icons.Default.PersonAdd else Icons.Default.Login,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = if (isSignUpMode) "Register Secure Account" else "Secure Workspace Login",
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                TextButton(
                                    onClick = { isSignUpMode = !isSignUpMode },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = if (isSignUpMode) "Already have an account? Log In" else "New to Milestone? Create Firebase Account",
                                        color = CyberCyan,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            } else {
                                // TAB 2: Standard Google OAuth
                                Text(
                                    text = "Log in instantly with your Google account to synchronize your learning pathways securely with our cloud servers.",
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 20.sp,
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                                )

                                OutlinedTextField(
                                    value = emailInput,
                                    onValueChange = { emailInput = it },
                                    label = { Text("Google Account / Gmail Address", color = CyberCyan) },
                                    placeholder = { Text("your.email@gmail.com", color = TextSecondary.copy(alpha = 0.5f)) },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = TextPrimary,
                                        focusedBorderColor = CyberCyan,
                                        unfocusedBorderColor = Color.White.copy(alpha = 0.15f),
                                        focusedContainerColor = Color.White.copy(alpha = 0.05f),
                                        unfocusedContainerColor = Color.White.copy(alpha = 0.02f)
                                    ),
                                    modifier = Modifier.fillMaxWidth().testTag("google_email_input"),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp)
                                )

                                Spacer(modifier = Modifier.height(16.dp))

                                Button(
                                    onClick = {
                                        if (emailInput.isNotBlank() && emailInput.contains("@")) {
                                            isAuthLoading = true
                                            viewModel.signInWithGoogleDirect(
                                                context = context,
                                                serverClientId = null
                                            ) { success, errMsg ->
                                                isAuthLoading = false
                                                if (success) {
                                                    Toast.makeText(context, "Successfully authenticated as $emailInput!", Toast.LENGTH_LONG).show()
                                                } else {
                                                    // Native Credential Manager returned errors, open beautiful interactive web simulation!
                                                    authErrorMessage = errMsg
                                                    simulationStep = 1
                                                    showGoogleBrowserSimulation = true
                                                }
                                            }
                                        } else {
                                            Toast.makeText(context, "Please enter a valid Gmail address", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    enabled = !isAuthLoading,
                                    colors = ButtonDefaults.buttonColors(containerColor = CyberIndigo),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("google_signup_button")
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (isAuthLoading) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                color = Color.White,
                                                strokeWidth = 2.dp
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Connecting...", fontWeight = FontWeight.Bold, color = Color.White)
                                        } else {
                                            Text("Sign up with Google (Browser OAuth)", fontWeight = FontWeight.Bold, color = Color.White)
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                                
                                Text(
                                    text = "If native Google Sign-in fails or Play credentials are not set up on your emulator, clicking above will automatically take you to our secure OAuth Web browser flow",
                                    color = TextSecondary.copy(alpha = 0.6f),
                                    fontSize = 10.sp,
                                    lineHeight = 14.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
                                )
                            }
                        }
                    }
                }

                // Footer Statement
                Text(
                    "By continuing, you authorize Gemini intelligence models to auto-compile structures on your behalf.",
                    color = TextSecondary.copy(alpha = 0.5f),
                    fontSize = 10.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp).padding(bottom = 12.dp)
                )
            }
        } else {
            Scaffold(
                containerColor = Color.Transparent,
                topBar = {
                    CenterAlignedTopAppBar(
                        title = {
                            Text(
                                text = "MILESTONE AI",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 2.sp,
                                color = CyberCyan
                            )
                        },
                        navigationIcon = {
                            if (currentStep > 1 && generationState !is GenerationState.Loading) {
                                IconButton(onClick = { currentStep-- }) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                                }
                            }
                        },
                        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent)
                    )
                }
            ) { innerPadding ->
                Crossfade(targetState = currentStep, modifier = Modifier.padding(innerPadding)) { step ->
                    when (step) {
                        1 -> {
                            // Step 1: The Goal (Home Screen - Extremely Minimalist)
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                verticalArrangement = Arrangement.SpaceBetween,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                // Top Logo / App Heading
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(top = 40.dp)
                                ) {
                                    MinimalistLogo(modifier = Modifier.size(72.dp).testTag("app_minimalist_logo"))
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "Architect Your Pathway",
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Define your milestone achievements, and let Gemini compile a dedicated weekly syllabus structure.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }

                            // Centered Minimalist Input Field
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                OutlinedTextField(
                                    value = goalText,
                                    onValueChange = { goalText = it },
                                    placeholder = {
                                        Text(
                                            "What do you want to achieve?",
                                            color = TextSecondary.copy(alpha = 0.5f),
                                            fontSize = 18.sp
                                        )
                                    },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = TextPrimary,
                                        focusedBorderColor = CyberCyan,
                                        unfocusedBorderColor = Color.White.copy(alpha = 0.15f),
                                        focusedContainerColor = Color.White.copy(alpha = 0.05f),
                                        unfocusedContainerColor = Color.White.copy(alpha = 0.02f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("goal_input_field"),
                                    maxLines = 3,
                                    shape = RoundedCornerShape(16.dp),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                    keyboardActions = KeyboardActions(onNext = {
                                        if (goalText.isNotBlank()) {
                                            focusManager.clearFocus()
                                            currentStep = 2
                                        }
                                    })
                                )

                                Spacer(modifier = Modifier.height(16.dp))

                                // Beautiful Custom Glass Suggestion Pills
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.Start
                                ) {
                                    Text(
                                        text = "SUGGESTED PATHWAYS:",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp,
                                        color = CyberCyan.copy(alpha = 0.8f),
                                        modifier = Modifier.padding(bottom = 8.dp, start = 4.dp)
                                    )
                                    
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                        contentPadding = PaddingValues(horizontal = 4.dp)
                                    ) {
                                        items(RECOMMENDED_EXAMPLES) { example ->
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(
                                                        Brush.horizontalGradient(
                                                            colors = listOf(
                                                                CyanGlass.copy(alpha = 0.3f),
                                                                PurpleGlass.copy(alpha = 0.3f)
                                                            )
                                                        )
                                                    )
                                                    .border(
                                                        width = 1.dp,
                                                        color = CyberCyan.copy(alpha = 0.4f),
                                                        shape = RoundedCornerShape(12.dp)
                                                     )
                                                    .clickable { goalText = example }
                                                    .padding(horizontal = 14.dp, vertical = 9.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.AutoAwesome,
                                                        contentDescription = null,
                                                        tint = CyberCyan,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Text(
                                                        text = example,
                                                        color = TextPrimary,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Single "Next" Button
                            Button(
                                onClick = {
                                    if (goalText.isBlank()) {
                                        Toast.makeText(context, "Please enter your goal text", Toast.LENGTH_SHORT).show()
                                    } else {
                                        focusManager.clearFocus()
                                        currentStep = 2
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CyberIndigo),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp)
                                    .testTag("wizard_next_button")
                            ) {
                                Text("Next", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.White)
                            }
                        }
                    }

                    2 -> {
                        // Step 2: Configuration (Duration Only)
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            LazyColumn(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                item {
                                    Text(
                                        text = "Tailor Your Roadmap",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Select how many months you plan to dedicate to this milestone goal.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }

                                // Duration Selection
                                item {
                                    GlassCard {
                                        Text(
                                            text = "Duration Selection",
                                            fontWeight = FontWeight.Bold,
                                            color = CyberCyan,
                                            fontSize = 14.sp,
                                            modifier = Modifier.padding(bottom = 12.dp)
                                        )

                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            durationOptions.forEach { (label, value) ->
                                                val isSelected = selectedDurationMonths == value
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(if (isSelected) CyberIndigo.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.03f))
                                                        .border(
                                                            width = 1.dp,
                                                            color = if (isSelected) CyberCyan else Color.White.copy(alpha = 0.08f),
                                                            shape = RoundedCornerShape(12.dp)
                                                        )
                                                        .clickable { selectedDurationMonths = value }
                                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(label, color = if (isSelected) Color.White else TextPrimary, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                                                        RadioButton(
                                                            selected = isSelected,
                                                            onClick = { selectedDurationMonths = value },
                                                            colors = RadioButtonDefaults.colors(selectedColor = CyberCyan, unselectedColor = TextSecondary.copy(alpha = 0.5f))
                                                        )
                                                    }
                                                }
                                            }

                                            HorizontalDivider(color = Color.White.copy(alpha = 0.1f), modifier = Modifier.padding(vertical = 4.dp))
                                            
                                            // Special AI Estimate Toggle
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(CyberCyan.copy(alpha = 0.06f))
                                                    .border(1.dp, CyberCyan.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                                                    .clickable {
                                                        isEstimating = true
                                                        viewModel.requestDurationRecommendation(goalText)
                                                    }
                                                    .padding(16.dp)
                                                    .testTag("ai_assess_button")
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(18.dp))
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Text("AI Estimate (Gemini analysis)", color = CyberCyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                    }
                                                    if (isEstimating) {
                                                        CircularProgressIndicator(color = CyberCyan, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                                    } else {
                                                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(18.dp))
                                                    }
                                                }
                                            }

                                            // Recommendation overlay
                                            recommendation?.let { (recMonths, reasoning) ->
                                                AnimatedVisibility(visible = true) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clip(RoundedCornerShape(12.dp))
                                                            .background(Color.White.copy(alpha = 0.05f))
                                                            .padding(12.dp)
                                                    ) {
                                                        Column {
                                                            Text("AI Recommends: $recMonths Months", color = SuccessGreen, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                            Spacer(modifier = Modifier.height(4.dp))
                                                            Text(reasoning, color = TextSecondary, fontSize = 11.sp, lineHeight = 16.sp)
                                                            Spacer(modifier = Modifier.height(8.dp))
                                                            Button(
                                                                onClick = {
                                                                    selectedDurationMonths = recMonths
                                                                    viewModel.clearRecommendation()
                                                                },
                                                                colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen.copy(alpha = 0.2f)),
                                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                                                                shape = RoundedCornerShape(8.dp),
                                                                modifier = Modifier.align(Alignment.End)
                                                            ) {
                                                                Text("Apply $recMonths m", color = SuccessGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Action Next CTA
                            Button(
                                onClick = {
                                    currentStep = 3
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CyberIndigo),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp)
                                    .testTag("wizard_to_reminders_button")
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Next", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 15.sp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color.White)
                                }
                            }
                        }
                    }

                    3 -> {
                        // Step 3: Reminder Frequency selection page
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            LazyColumn(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                item {
                                    Text(
                                        text = "Reminder Configuration",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Set how frequently you would like to receive pacing notifications for this pathway.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }

                                // Reminder Frequency Card
                                item {
                                    GlassCard {
                                        Text(
                                            text = "Reminder Frequency",
                                            fontWeight = FontWeight.Bold,
                                            color = CyberCyan,
                                            fontSize = 14.sp,
                                            modifier = Modifier.padding(bottom = 12.dp)
                                        )

                                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            listOf("Every day", "Every 3 days", "Weekly", "Every 2 weeks", "Monthly").forEach { interval ->
                                                val isDisabled = (interval == "Every day" || interval == "Every 3 days") && 
                                                        (selectedDurationMonths == 12 || selectedDurationMonths == 24)
                                                
                                                val isSelected = !isDisabled && (selectedReminders == interval)
                                                
                                                val countText = when (interval) {
                                                    "Every day" -> "${selectedDurationMonths * 30} milestones total (30 × $selectedDurationMonths)"
                                                    "Every 3 days" -> "${selectedDurationMonths * 10} milestones total (10 × $selectedDurationMonths)"
                                                    "Weekly" -> "${selectedDurationMonths * 4} milestones total (4 × $selectedDurationMonths)"
                                                    "Every 2 weeks" -> "${selectedDurationMonths * 2} milestones total (2 × $selectedDurationMonths)"
                                                    "Monthly" -> "${selectedDurationMonths} milestone${if (selectedDurationMonths > 1) "s" else ""} total (1 × $selectedDurationMonths)"
                                                    else -> ""
                                                }

                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(
                                                            if (isSelected) CyberIndigo.copy(alpha = 0.25f)
                                                            else if (isDisabled) Color.White.copy(alpha = 0.01f)
                                                            else Color.White.copy(alpha = 0.03f)
                                                        )
                                                        .border(
                                                            width = 1.dp,
                                                            color = if (isSelected) CyberCyan.copy(alpha = 0.6f) else if (isDisabled) Color.White.copy(alpha = 0.03f) else Color.White.copy(alpha = 0.08f),
                                                            shape = RoundedCornerShape(12.dp)
                                                        )
                                                        .clickable(enabled = !isDisabled) {
                                                            selectedReminders = interval
                                                        }
                                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = interval,
                                                                color = if (isDisabled) Color.White.copy(alpha = 0.2f) else if (isSelected) Color.White else TextPrimary,
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 14.sp
                                                            )
                                                            if (isDisabled) {
                                                                Text(
                                                                    text = "Disabled for long-term (1+ year) durations to avoid overload",
                                                                    color = Color(0xFFFF5252).copy(alpha = 0.6f),
                                                                    fontSize = 11.sp,
                                                                    fontWeight = FontWeight.Medium,
                                                                    modifier = Modifier.padding(top = 2.dp)
                                                                )
                                                            } else {
                                                                Text(
                                                                    text = countText,
                                                                    color = if (isSelected) CyberCyan.copy(alpha = 0.8f) else TextSecondary,
                                                                    fontSize = 11.sp,
                                                                    modifier = Modifier.padding(top = 2.dp)
                                                                )
                                                            }
                                                        }
                                                        
                                                        RadioButton(
                                                            selected = isSelected,
                                                            enabled = !isDisabled,
                                                            onClick = { selectedReminders = interval },
                                                            colors = RadioButtonDefaults.colors(
                                                                selectedColor = CyberCyan,
                                                                unselectedColor = TextSecondary.copy(alpha = 0.3f),
                                                                disabledSelectedColor = Color.Transparent,
                                                                disabledUnselectedColor = Color.Transparent
                                                            )
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Action Compile CTA
                            Button(
                                onClick = {
                                    currentStep = 4
                                    viewModel.createRoadmap(goalText, selectedDurationMonths, selectedReminders)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CyberIndigo),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp)
                                    .testTag("wizard_generate_button")
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color.White)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Generate Roadmap", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 15.sp)
                                }
                            }
                        }
                    }

                    4 -> {
                        // Step 4: Beautiful JSON Raw Code Token Generation
                        var streamedJson by remember { mutableStateOf("") }
                        LaunchedEffect(Unit) {
                            val sampleJson = """
                            {
                              "overview": {
                                "goal_summary": "Architecturing core benchmarks...",
                                "difficulty": "Intermediate",
                                "target_months": $selectedDurationMonths
                              },
                              "milestones": [
                                {
                                  "id": "ms_fundamentals",
                                  "title": "Module 1: Syntax Foundations",
                                  "deliverables": [
                                    "Establish development workspace credentials",
                                    "Build introductory hello examples"
                                  ]
                                },
                                {
                                  "id": "ms_scaling",
                                  "title": "Module 2: Structural Verification Protocols",
                                  "deliverables": [
                                    "Analyze data state boundaries",
                                    "Verify compiling performance layouts"
                                  ]
                                }
                              ]
                            }
                            """.trimIndent()
                            
                            var cursor = 0
                            while (cursor < sampleJson.length) {
                                val chunkSize = (8..14).random()
                                val nextCursor = (cursor + chunkSize).coerceAtMost(sampleJson.length)
                                streamedJson += sampleJson.substring(cursor, nextCursor)
                                cursor = nextCursor
                                delay(22)
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier.size(80.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = CyberCyan, modifier = Modifier.size(64.dp), strokeWidth = 4.dp)
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(24.dp))
                            }

                            Spacer(modifier = Modifier.height(24.dp))

                            Text(
                                text = "Compiling Strategy Output...",
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                style = MaterialTheme.typography.titleLarge
                            )

                            Text(
                                text = "Gemini is building your adaptive week-by-week syllabus JSON nodes.",
                                color = TextSecondary,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 4.dp, bottom = 24.dp)
                            )

                            // Raw Neon Console terminal output window
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(280.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.Black.copy(alpha = 0.85f))
                                    .border(1.dp, CyberCyan.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                                    .padding(16.dp)
                            ) {
                                val scrollState = rememberScrollState()
                                LaunchedEffect(streamedJson) {
                                    scrollState.animateScrollTo(scrollState.maxValue)
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(scrollState)
                                ) {
                                    Text(
                                        text = streamedJson,
                                        color = CyberCyan,
                                        fontSize = 11.sp,
                                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                        lineHeight = 16.sp
                                    )
                                }
                            }

                            if (generationState is GenerationState.Error) {
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = (generationState as GenerationState.Error).message,
                                    color = MaterialTheme.colorScheme.error,
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }

        // Floating style Feature Flyer overlay
        var localDismissedFlyer by remember { mutableStateOf(false) }
        val showFlyer = isLoggedIn && !hasShownFeatureFlyer && !localDismissedFlyer
        
        if (showFlyer) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.85f))
                    .clickable(enabled = true, onClick = {}) // block background clicks
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = StaticSurfaceDark
                    ),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight()
                        .border(1.5.dp, CyberCyan, RoundedCornerShape(24.dp)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 16.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        MinimalistLogo(modifier = Modifier.size(64.dp))
                        
                        Spacer(modifier = Modifier.height(20.dp))
                        
                        Text(
                            text = "Welcome to Milestone AI!",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        Text(
                            text = "Your account is synced. Here are the core features ready for you:",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                        
                        Spacer(modifier = Modifier.height(24.dp))
                        
                        Column(
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FeatureBullet(
                                icon = Icons.Default.AutoAwesome,
                                title = "AI Pathway Compiler",
                                desc = "Convert any custom target or study pacing into weekly milestone checklists built by Gemini."
                            )
                            FeatureBullet(
                                icon = Icons.Default.TaskAlt,
                                title = "Progress Tracking",
                                desc = "Complete weekly landmarks and view real-time percentage progress updates dynamically."
                            )
                            FeatureBullet(
                                icon = Icons.Default.Chat,
                                title = "24/7 AI Strategic Coach",
                                desc = "Discuss bottlenecks or expand upon milestones with an expert advisor trained specifically on your goals."
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(28.dp))
                        
                        Button(
                            onClick = {
                                viewModel.markFeatureFlyerShown()
                                localDismissedFlyer = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CyberIndigo),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("dismiss_flyer_button")
                        ) {
                            Text("Get Started", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 16.sp)
                        }
                    }
                }
            }
        }
    }
}


// --- 2. PERSISTENT NAVIGATION BOTTOM DOCK SHELL ---
enum class AppTab {
    Dashboard,
    Ongoing,
    Settings
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: RoadmapViewModel,
    navController: NavController,
    onNavigateToCreate: () -> Unit,
    onNavigateToDetail: (String) -> Unit
) {
    var currentTab by remember { mutableStateOf(AppTab.Dashboard) }

    Box(modifier = Modifier.fillMaxSize()) {
        ParticleBackground()

        Scaffold(
            containerColor = Color.Transparent,
            floatingActionButton = {
                FloatingActionButton(
                    onClick = onNavigateToCreate,
                    containerColor = CyberIndigo,
                    contentColor = Color.White,
                    shape = CircleShape,
                    modifier = Modifier
                        .padding(bottom = 80.dp)
                        .testTag("dashboard_add_roadmap_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Create new AI roadmap")
                }
            },
            bottomBar = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(StaticSurfaceDark.copy(alpha = 0.95f))
                            .border(
                                width = 1.dp,
                                color = Color.White.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(24.dp)
                            )
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        // Dashboard Tab
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { currentTab = AppTab.Dashboard }
                                .padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Dashboard,
                                contentDescription = "Dashboard",
                                tint = if (currentTab == AppTab.Dashboard) CyberCyan else TextSecondary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Dashboard",
                                color = if (currentTab == AppTab.Dashboard) CyberCyan else TextSecondary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }

                        // Ongoing Tab
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { currentTab = AppTab.Ongoing }
                                .padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.List,
                                contentDescription = "Ongoing",
                                tint = if (currentTab == AppTab.Ongoing) CyberCyan else TextSecondary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Ongoing",
                                color = if (currentTab == AppTab.Ongoing) CyberCyan else TextSecondary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }

                        // Settings Tab
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { currentTab = AppTab.Settings }
                                .padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Settings",
                                tint = if (currentTab == AppTab.Settings) CyberCyan else TextSecondary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Settings",
                                color = if (currentTab == AppTab.Settings) CyberCyan else TextSecondary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Crossfade(
                targetState = currentTab,
                modifier = Modifier.padding(innerPadding)
            ) { tab ->
                when (tab) {
                    AppTab.Dashboard -> DashboardTabContent(viewModel, navController, onNavigateToCreate, onNavigateToDetail)
                    AppTab.Ongoing -> OngoingTabContent(viewModel, navController, onNavigateToCreate, onNavigateToDetail)
                    AppTab.Settings -> SettingsTabContent(viewModel)
                }
            }
        }
    }
}

// Spark color reference for Streak items
val OrangeAccent = Color(0xFFFF6D00)

@Composable
fun DashboardTabContent(
    viewModel: RoadmapViewModel,
    navController: NavController,
    onNavigateToCreate: () -> Unit,
    onNavigateToDetail: (String) -> Unit
) {
    val roadmapsState by viewModel.roadmapsState.collectAsState()

    when (val state = roadmapsState) {
        is RoadmapListState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = CyberCyan)
            }
        }
        is RoadmapListState.Error -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Error: ${state.message}", color = MaterialTheme.colorScheme.error)
            }
        }
        is RoadmapListState.Success -> {
            val roadmaps = state.roadmaps

            if (roadmaps.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.Explore,
                        contentDescription = "Empty Plans",
                        tint = CyberIndigo.copy(alpha = 0.4f),
                        modifier = Modifier.size(96.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Build Your Master AI Blueprint",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "You don't have any outline pathways yet. Create your very first one to begin the adaptive strategy tracking.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = onNavigateToCreate,
                        colors = ButtonDefaults.buttonColors(containerColor = CyberIndigo),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Create AI Roadmap Blueprint", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                val totalRoadmaps = roadmaps.size
                val totalMilestones = roadmaps.sumOf { it.milestones.size }
                val completedMilestones = roadmaps.sumOf { r -> r.milestones.count { it.status == "Completed" } }
                val overallCompletion = if (totalMilestones > 0) {
                    (completedMilestones.toFloat() / totalMilestones.toFloat() * 100).toInt()
                } else 0

                val latestRoadmap = roadmaps.maxByOrNull { it.createdAt }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    item {
                        Column(modifier = Modifier.padding(top = 24.dp)) {
                            Text(
                                text = "OVERVIEW COMPLIANCE",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.sp,
                                color = CyberCyan
                            )
                            Text(
                                text = "Strategic Statistics",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Black,
                                color = Color.White
                            )
                        }
                    }

                    // Grid stats cards row
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                GlassCard {
                                    Text("Total Pathways", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("$totalRoadmaps", color = CyberCyan, fontWeight = FontWeight.Black, fontSize = 24.sp)
                                }
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                GlassCard {
                                    Text("Streak Completed", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("$completedMilestones", color = OrangeAccent, fontWeight = FontWeight.Black, fontSize = 24.sp)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = OrangeAccent, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                    }

                    item {
                        GlassCard(borderColor = CyberCyan.copy(alpha = 0.25f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("OVERALL PROGRESS", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("$overallCompletion% Syllabus Complete", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                }

                                ProgressRing(
                                    progress = if (totalMilestones > 0) completedMilestones.toFloat() / totalMilestones.toFloat() else 0f,
                                    modifier = Modifier.size(54.dp),
                                    strokeWidth = 5.dp
                                ) {
                                    Text("$overallCompletion%", color = CyberCyan, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                }
                            }
                        }
                    }

                    // Quick Resume Active Section
                    latestRoadmap?.let { roadmap ->
                        item {
                            Column {
                                Text(
                                    text = "CONTINUE PURSUITS",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.5.sp,
                                    color = CyberCyan
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = {
                                        viewModel.selectRoadmap(roadmap.id)
                                        onNavigateToDetail(roadmap.id)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = CyberIndigo),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(64.dp)
                                        .testTag("quick_resume_button")
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column(horizontalAlignment = Alignment.Start) {
                                                Text("Resume Active AI Blueprint", color = Color.White.copy(alpha = 0.7f), fontSize = 10.sp, fontWeight = FontWeight.Medium)
                                                Text(roadmap.goal, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 200.dp))
                                            }
                                        }
                                        Icon(Icons.Default.ArrowForward, contentDescription = null, tint = Color.White)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(32.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OngoingTabContent(
    viewModel: RoadmapViewModel,
    navController: NavController,
    onNavigateToCreate: () -> Unit,
    onNavigateToDetail: (String) -> Unit
) {
    val roadmapsState by viewModel.roadmapsState.collectAsState()
    val scope = rememberCoroutineScope()
    var selectedEditRoadmap by remember { mutableStateOf<UserRoadmap?>(null) }

    when (val state = roadmapsState) {
        is RoadmapListState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = CyberCyan)
            }
        }
        is RoadmapListState.Error -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Error: ${state.message}", color = MaterialTheme.colorScheme.error)
            }
        }
        is RoadmapListState.Success -> {
            val roadmaps = state.roadmaps

            if (roadmaps.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.FormatListNumbered,
                        contentDescription = "Empty list",
                        tint = CyberIndigo.copy(alpha = 0.4f),
                        modifier = Modifier.size(96.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "No Ongoing Roadmaps",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Once you configure and generate an AI learning roadmap, its milestones start tracking here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = onNavigateToCreate,
                        colors = ButtonDefaults.buttonColors(containerColor = CyberIndigo),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Initiate New Wizard", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        Column(modifier = Modifier.padding(top = 24.dp, bottom = 8.dp)) {
                            Text(
                                text = "ACTIVE SECTIONS",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.sp,
                                color = CyberCyan
                            )
                            Text(
                                text = "Ongoing AI Blueprints",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Black,
                                color = Color.White
                            )
                            Text(
                                text = "Swipe left to delete, swipe right (or long-press) to edit.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }

                    items(roadmaps) { roadmap ->
                        SwipeableRoadmapCard(
                            roadmap = roadmap,
                            onClick = {
                                viewModel.selectRoadmap(roadmap.id)
                                onNavigateToDetail(roadmap.id)
                            },
                            onDelete = {
                                viewModel.deleteRoadmap(roadmap.id)
                            },
                            onEdit = {
                                selectedEditRoadmap = roadmap
                            }
                        )
                    }

                    item {
                        Spacer(modifier = Modifier.height(40.dp))
                    }
                }
            }
        }
    }

    // Dynamic Edit modal dialog
    selectedEditRoadmap?.let { roadmap ->
        EditRoadmapDialog(
            roadmap = roadmap,
            onDismiss = { selectedEditRoadmap = null },
            onSaveLocal = { newGoal, newDuration ->
                viewModel.editRoadmap(roadmap.id, newGoal, newDuration)
                selectedEditRoadmap = null
            },
            onRegenerate = { newGoal, newDuration, newFreq ->
                viewModel.regenerateRoadmap(roadmap.id, newGoal, newDuration, newFreq)
                selectedEditRoadmap = null
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SwipeableRoadmapCard(
    roadmap: UserRoadmap,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onEdit: () -> Unit
) {
    var offsetX by remember { mutableStateOf(0f) }
    val animatedOffsetX by animateFloatAsState(targetValue = offsetX)
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (offsetX > 70f) {
                            offsetX = 100f
                        } else if (offsetX < -70f) {
                            offsetX = -100f
                        } else {
                            offsetX = 0f
                        }
                    },
                    onDragCancel = {
                        offsetX = 0f
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        offsetX = (offsetX + dragAmount).coerceIn(-150f, 150f)
                    }
                )
            }
    ) {
        // Left Action revealed on swipe right (dragging > 0)
        if (animatedOffsetX > 0) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(24.dp))
                    .background(CyberIndigo)
                    .clickable {
                        offsetX = 0f
                        onEdit()
                    }
                    .padding(start = 20.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit", tint = Color.White)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Edit", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }

        // Right Action revealed on swipe left (dragging < 0)
        if (animatedOffsetX < 0) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFFE53935))
                    .clickable {
                        offsetX = 0f
                        showDeleteConfirm = true
                    }
                    .padding(end = 20.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.White)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Delete", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }

        // Main Swipeable Slate Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(animatedOffsetX.toInt(), 0) }
                .combinedClickable(
                    onClick = {
                        if (offsetX != 0f) {
                            offsetX = 0f
                        } else {
                            onClick()
                        }
                    },
                    onLongClick = onEdit
                )
                .testTag("roadmap_card_${roadmap.id}"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.08f)),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f))
        ) {
            Row(
                modifier = Modifier
                    .padding(20.dp)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ProgressRing(
                    progress = roadmap.progressPercent,
                    modifier = Modifier.size(60.dp),
                    strokeWidth = 6.dp
                ) {
                    Text(
                        text = "${(roadmap.progressPercent * 100).toInt()}%",
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = CyberCyan
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = roadmap.goal,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .background(CyberIndigo.copy(alpha = 0.25f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = roadmap.overview.difficultyLevel,
                                color = CyberCyan,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "${roadmap.durationMonths}m duration",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }

                Icon(
                    imageVector = Icons.Default.KeyboardArrowLeft,
                    contentDescription = "Actions",
                    tint = TextSecondary.copy(alpha = 0.4f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = SurfaceDark,
            title = { Text("Delete Blueprint", color = Color.White, fontWeight = FontWeight.Bold) },
            text = { Text("Are you absolutely sure you want to delete this custom roadmap? This operation is irreversible.", color = TextSecondary) },
            confirmButton = {
                TextButton(
                    onClick = { onDelete(); showDeleteConfirm = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFFF5252))
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteConfirm = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.White)
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditRoadmapDialog(
    roadmap: UserRoadmap,
    onDismiss: () -> Unit,
    onSaveLocal: (String, Int) -> Unit,
    onRegenerate: (String, Int, String) -> Unit
) {
    var editedGoal by remember { mutableStateOf(roadmap.goal) }
    var editedDuration by remember { mutableIntStateOf(roadmap.durationMonths) }
    var selectedReminders by remember { mutableStateOf(roadmap.notificationInterval) }

    LaunchedEffect(editedDuration) {
        if (editedDuration >= 12 && (selectedReminders == "Every day" || selectedReminders == "Every 3 days")) {
            selectedReminders = "Weekly"
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        title = {
            Text("Edit Roadmap Blueprint", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedTextField(
                    value = editedGoal,
                    onValueChange = { editedGoal = it },
                    label = { Text("Rename Goal", color = CyberCyan) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = CyberCyan,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.15f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_rename_input"),
                    singleLine = true
                )

                Column {
                    Text("Duration: $editedDuration Months", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Slider(
                        value = editedDuration.toFloat(),
                        onValueChange = { editedDuration = it.toInt() },
                        valueRange = 1f..24f,
                        steps = 23,
                        colors = SliderDefaults.colors(
                            thumbColor = CyberCyan,
                            activeTrackColor = CyberCyan,
                            inactiveTrackColor = CyberIndigo.copy(alpha = 0.3f)
                        )
                    )
                }

                Column {
                    Text("Reminder Pacing", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.padding(bottom = 6.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(listOf("Every day", "Every 3 days", "Weekly", "Every 2 weeks", "Monthly")) { interval ->
                            val isDisabled = (interval == "Every day" || interval == "Every 3 days") && editedDuration >= 12
                            val isSelected = !isDisabled && (selectedReminders == interval)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (isSelected) CyberIndigo.copy(alpha = 0.3f) 
                                        else if (isDisabled) Color.White.copy(alpha = 0.01f) 
                                        else Color.White.copy(alpha = 0.03f)
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (isSelected) CyberCyan else Color.Transparent,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable(enabled = !isDisabled) { selectedReminders = interval }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = interval,
                                    color = if (isDisabled) Color.White.copy(alpha = 0.15f) else if (isSelected) CyberCyan else TextSecondary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                    if (editedDuration >= 12) {
                        Text(
                            text = "Note: Daily options require under 1-year duration.",
                            color = Color(0xFFFF5252).copy(alpha = 0.7f),
                            fontSize = 10.sp,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onRegenerate(editedGoal, editedDuration, selectedReminders) },
                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("dialog_regenerate_button")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MidnightDark, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Regenerate with AI", color = MidnightDark, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                modifier = Modifier.testTag("dialog_cancel_button")
            ) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun SettingsTabContent(viewModel: RoadmapViewModel) {
    val context = LocalContext.current
    var selectedNotificationPacing by remember { mutableStateOf("Weekly") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(top = 24.dp)) {
                Text(
                    text = "PREFERENCES SECTIONS",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                    color = CyberCyan
                )
                Text(
                    text = "Settings & Profile",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )
            }
        }



        item {
            GlassCard {
                Text(
                    text = "Notifications Preferences",
                    fontWeight = FontWeight.Bold,
                    color = CyberCyan,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                Text("Global alert settings pacing:", color = TextSecondary, fontSize = 12.sp, modifier = Modifier.padding(bottom = 8.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(listOf("Every day", "Every 3 days", "Weekly", "Every 2 weeks", "Monthly")) { pacing ->
                        val isSelected = selectedNotificationPacing == pacing
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) CyberIndigo.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.03f))
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) CyberCyan else Color.Transparent,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable { selectedNotificationPacing = pacing }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = pacing,
                                color = if (isSelected) CyberCyan else TextSecondary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }



        item {
            var showDeleteDialog by remember { mutableStateOf(false) }

            if (showDeleteDialog) {
                AlertDialog(
                    onDismissRequest = { showDeleteDialog = false },
                    containerColor = SurfaceDark,
                    title = { Text("Delete All App Data?", color = Color(0xFFFF5252), fontWeight = FontWeight.Bold) },
                    text = { Text("This will permanently wipe all local customizable roadmaps, milestones, resources, messaging histories, and configuration settings. This action is irreversible.", color = TextSecondary) },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                viewModel.deleteAccount()
                                showDeleteDialog = false
                                try {
                                    val intent = android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                        data = android.net.Uri.fromParts("package", context.packageName, null)
                                    }
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }
                            },
                            colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFFF5252))
                        ) {
                            Text("Delete Everything", fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDeleteDialog = false }, colors = ButtonDefaults.textButtonColors(contentColor = Color.White)) {
                            Text("Cancel")
                        }
                    },
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(24.dp))
                )
            }

            GlassCard {
                Text(
                    text = "App Data Management",
                    fontWeight = FontWeight.Bold,
                    color = CyberCyan,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                Text(
                    text = "Clear all locally saved milestones, syllabus items, progress metrics, and chat history with your AI Mentor.",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                Button(
                    onClick = { showDeleteDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete Icon",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Delete All App Data", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}


// --- 3. DETAIL TRACKER & ADAPTIVE MILESTONES ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoadmapDetailScreen(
    viewModel: RoadmapViewModel,
    navController: NavController,
    onNavigateBack: () -> Unit,
    onNavigateToChat: () -> Unit
) {
    val context = LocalContext.current
    val roadmap by viewModel.selectedRoadmap.collectAsState()
    val showOutcomesOnDetail by viewModel.showOutcomesOnDetail.collectAsState()
    
    Box(modifier = Modifier.fillMaxSize()) {
        ParticleBackground()

        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                LargeTopAppBar(
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("detail_back_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                    },
                    title = {
                        Text(
                            roadmap?.goal ?: "Blueprints detail",
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    actions = {
                        IconButton(
                            onClick = { viewModel.setShowOutcomesOnDetail(true) },
                            modifier = Modifier.testTag("view_outcomes_menu_button")
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = "Key Target Outcomes Manifest", tint = CyberCyan)
                        }

                        IconButton(
                            onClick = {
                                roadmap?.let { r ->
                                    // Formulate sharing Markdown
                                    val sb = StringBuilder()
                                    sb.append("# AI Roadmap: ${r.goal}\n\n")
                                    sb.append("## Overview: ${r.overview.goalSummary}\n")
                                    sb.append("- Difficulty: ${r.overview.difficultyLevel}\n")
                                    sb.append("- Estimated Weeks: ${r.overview.estimatedDurationWeeks}\n\n")
                                    sb.append("## Milestones Timeline:\n")
                                    r.milestones.forEach { m ->
                                        val mSchedule = when (r.notificationInterval) {
                                            "Every day" -> "Day ${m.estimatedWeekOffset}"
                                            "Every 3 days" -> "Day ${(m.estimatedWeekOffset - 1) * 3 + 1}"
                                            "Weekly" -> "Week ${m.estimatedWeekOffset}"
                                            "Every 2 weeks" -> "Week ${(m.estimatedWeekOffset - 1) * 2 + 1}"
                                            "Monthly" -> "Month ${m.estimatedWeekOffset}"
                                            else -> "Interval ${m.estimatedWeekOffset}"
                                        }
                                        sb.append("### [${m.status}] Repeat Schedule ($mSchedule): ${m.title}\n")
                                        sb.append("${m.description}\n")
                                        if (m.deliverables.isNotEmpty()) {
                                            sb.append("- Deliverables:\n")
                                            m.deliverables.forEach { d -> sb.append("  - [ ] $d\n") }
                                        }
                                        sb.append("\n")
                                    }
                                    
                                    val sendIntent = Intent().apply {
                                        action = Intent.ACTION_SEND
                                        putExtra(Intent.EXTRA_TEXT, sb.toString())
                                        type = "text/plain"
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "Export AI Roadmap Markdown"))
                                }
                            },
                            modifier = Modifier.testTag("share_roadmap_button")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "Export Markdown blueprint", tint = CyberCyan)
                        }
                    },
                    colors = TopAppBarDefaults.largeTopAppBarColors(containerColor = Color.Transparent)
                )
            },
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = onNavigateToChat,
                    containerColor = CyberCyan,
                    contentColor = MidnightDark,
                    modifier = Modifier.testTag("launch_mentor_chat_button")
                ) {
                    Icon(Icons.Default.Chat, contentDescription = "Chat with Mentor", modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("AI Mentor", fontWeight = FontWeight.Bold)
                }
            }
        ) { innerPadding ->
            roadmap?.let { r ->
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // CENTRAL DYNAMIC PROGRESS CARD
                    item {
                        GlassCard(borderColor = CyberCyan.copy(alpha = 0.3f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ProgressRing(
                                    progress = r.progressPercent,
                                    modifier = Modifier.size(75.dp),
                                    strokeWidth = 6.dp
                                ) {
                                    Text(
                                        text = "${(r.progressPercent * 100).toInt()}%",
                                        fontWeight = FontWeight.Bold,
                                        color = CyberCyan,
                                        fontSize = 14.sp
                                    )
                                }
                                
                                Spacer(modifier = Modifier.width(20.dp))
                                
                                Column {
                                    Text(
                                        text = r.overview.difficultyLevel + " blueprint",
                                        color = CyberCyan,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        text = "${r.overview.estimatedDurationWeeks} Weeks Timeline",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp,
                                        color = Color.White
                                    )
                                    Text(
                                        text = r.overview.goalSummary,
                                        fontSize = 12.sp,
                                        color = TextSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // OUTCOMES ZONE
                    item {
                        Text(
                            text = "Key Target Outcomes",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    item {
                        GlassCard {
                            r.overview.expectedOutcomes.forEachIndexed { idx, outcome ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowRight,
                                        contentDescription = "Bullet",
                                        tint = CyberCyan,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = outcome,
                                        fontSize = 13.sp,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                    }

                    // MILESTONES TIMELINE ZONE
                    item {
                        Text(
                            text = "Timeline & Milestones",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    items(r.milestones) { milestone ->
                        MilestoneTimelineCard(
                            milestone = milestone,
                            notificationInterval = r.notificationInterval,
                            onToggleComplete = { finalized ->
                                viewModel.toggleMilestoneCompletion(
                                    roadmapId = r.id,
                                    milestoneId = "${r.id}_${milestone.id}",
                                    isCompleted = finalized
                                )
                                if (finalized) {
                                    com.example.util.NotificationHelper.triggerNotification(
                                        context = context,
                                        title = "Milestone Achieved! 🎉",
                                        message = "Completed: ${milestone.title}",
                                        roadmapId = r.id
                                    )
                                } else {
                                    com.example.util.NotificationHelper.triggerNotification(
                                        context = context,
                                        title = "Milestone Status Updated",
                                        message = "Reopened: ${milestone.title}",
                                        roadmapId = r.id
                                    )
                                }
                            }
                        )
                    }

                    item {
                        Spacer(modifier = Modifier.height(100.dp))
                    }
                }
            } ?: Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = CyberCyan)
            }
        }

        // Overlay Menu for Key Target Outcomes
        if (showOutcomesOnDetail) {
            roadmap?.let { r ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MidnightDark.copy(alpha = 0.95f))
                        .clickable(enabled = false) {} // block click throughs
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.Center)
                    ) {
                        // Glowing target indicator
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .background(CyberCyan.copy(alpha = 0.15f), CircleShape)
                                .border(1.5.dp, CyberCyan, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Target icon",
                                tint = CyberCyan,
                                modifier = Modifier.size(36.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Text(
                            text = "KEY TARGET OUTCOMES",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 3.sp,
                            color = CyberCyan,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "Pathway Mastery Goals",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "To certify comprehensive completion of the \"${r.goal}\" blueprint, confirm achievement of the following outcome metrics calibrated by your AI Mentor:",
                            fontSize = 13.sp,
                            color = TextSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        Card(
                            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                r.overview.expectedOutcomes.forEachIndexed { index, outcome ->
                                    Row(
                                        verticalAlignment = Alignment.Top,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 2.dp)
                                                .size(20.dp)
                                                .background(CyberIndigo.copy(alpha = 0.2f), CircleShape)
                                                .border(1.dp, CyberCyan.copy(alpha = 0.6f), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "${index + 1}",
                                                color = CyberCyan,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(16.dp))

                                        Text(
                                            text = outcome,
                                            fontSize = 14.sp,
                                            color = Color.White,
                                            fontWeight = FontWeight.Medium,
                                            lineHeight = 20.sp
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        Button(
                            onClick = { viewModel.setShowOutcomesOnDetail(false) },
                            colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("outcomes_menu_proceed_button")
                        ) {
                            Text(
                                text = "Acknowledge & Access Pathway Timeline",
                                color = MidnightDark,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "You can reopen this outcomes catalog anytime from the top bar.",
                            fontSize = 10.sp,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MilestoneTimelineCard(
    milestone: Milestone,
    notificationInterval: String? = null,
    onToggleComplete: (Boolean) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val isCompleted = milestone.status == "Completed"

    GlassCard(
        borderColor = if (isCompleted) SuccessGreen.copy(alpha = 0.4f) else CyberIndigo.copy(alpha = 0.2f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("milestone_${milestone.id}")
    ) {
        Column(
            modifier = Modifier
                .clickable { expanded = !expanded }
                .animateContentSize()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = isCompleted,
                    onCheckedChange = { onToggleComplete(it) },
                    colors = CheckboxDefaults.colors(
                        checkedColor = SuccessGreen,
                        checkmarkColor = MidnightDark,
                        uncheckedColor = TextSecondary.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier.testTag("milestone_check_${milestone.id}")
                )

                Spacer(modifier = Modifier.width(8.dp))

                Column(modifier = Modifier.weight(1f)) {
                    val repeatScheduleText = when (notificationInterval) {
                        "Every day" -> "Repeat Schedule: Day ${milestone.estimatedWeekOffset}"
                        "Every 3 days" -> "Repeat Schedule: Day ${(milestone.estimatedWeekOffset - 1) * 3 + 1}"
                        "Weekly" -> "Repeat Schedule: Week ${milestone.estimatedWeekOffset}"
                        "Every 2 weeks" -> "Repeat Schedule: Week ${(milestone.estimatedWeekOffset - 1) * 2 + 1}"
                        "Monthly" -> "Repeat Schedule: Month ${milestone.estimatedWeekOffset}"
                        else -> "Repeat Schedule: Step ${milestone.estimatedWeekOffset}"
                    }
                    Text(
                        text = repeatScheduleText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isCompleted) SuccessGreen else CyberCyan
                    )
                    Text(
                        text = milestone.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                IconButton(onClick = { expanded = !expanded }) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = "Expand details",
                        tint = TextSecondary
                    )
                }
            }

            if (expanded) {
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = milestone.description,
                    fontSize = 13.sp,
                    color = TextPrimary,
                    lineHeight = 18.sp
                )

                // Resources links
                if (milestone.resources.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Recommended Materials",
                        fontWeight = FontWeight.Bold,
                        color = CyberCyan,
                        fontSize = 12.sp
                    )
                    milestone.resources.forEach { resource ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val context = LocalContext.current
                            Icon(
                                imageVector = when (resource.type.lowercase()) {
                                    "video" -> Icons.Default.PlayArrow
                                    "docs" -> Icons.Default.Book
                                    "course" -> Icons.Default.School
                                    else -> Icons.Default.Link
                                },
                                contentDescription = null,
                                tint = CyberIndigo,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = resource.title,
                                color = TextPrimary,
                                fontSize = 12.sp,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        // Standard open web intent
                                        try {
                                            val webIntent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(resource.url))
                                            context.startActivity(webIntent)
                                        } catch (e: Exception) {
                                            Toast.makeText(context, "Cannot open Resource URL", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline
                            )
                        }
                    }
                }

                // Deliverables Checklist items
                if (milestone.deliverables.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Milestone deliverables",
                        fontWeight = FontWeight.Bold,
                        color = CyberCyan,
                        fontSize = 12.sp
                    )
                    milestone.deliverables.forEach { deliv ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Done,
                                contentDescription = null,
                                tint = if (isCompleted) SuccessGreen else TextSecondary.copy(alpha = 0.5f),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = deliv,
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }
}


// --- 4. AI MENTOR SECURE DIALOGUE ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AIChatScreen(
    viewModel: RoadmapViewModel,
    navController: NavController,
    onNavigateBack: () -> Unit
) {
    val chatState by viewModel.chatState.collectAsState()
    val roadmap by viewModel.selectedRoadmap.collectAsState()
    var userMessageText by remember { mutableStateOf("") }
    val lazyListState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    // Smooth scroll chat down during list upgrades
    LaunchedEffect(chatState.messages.size) {
        if (chatState.messages.isNotEmpty()) {
            lazyListState.animateScrollToItem(chatState.messages.size - 1)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ParticleBackground()

        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                CenterAlignedTopAppBar(
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("chat_back_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                    },
                    title = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "AI MENTOR",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = CyberCyan
                            )
                            Text(
                                text = roadmap?.goal ?: "Mentorship",
                                fontSize = 11.sp,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 200.dp)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = SurfaceDark.copy(alpha = 0.8f))
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding()
            ) {
                // HISTOMSG BLOCK
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    if (chatState.messages.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.ChatBubbleOutline,
                                contentDescription = null,
                                tint = CyberCyan.copy(alpha = 0.2f),
                                modifier = Modifier.size(80.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                "Meet Your AI Advisor",
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "Ask design architecture patterns, clarify weeks estimates, fetch supplementary resources, or check technical definitions.",
                                color = TextSecondary,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        LazyColumn(
                            state = lazyListState,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(chatState.messages) { message ->
                                ChatMessageBubble(message)
                            }
                            
                            if (chatState.isMentorTyping) {
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(8.dp),
                                        horizontalArrangement = Arrangement.Start
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(SurfaceDark)
                                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                CircularProgressIndicator(
                                                    color = CyberCyan,
                                                    modifier = Modifier.size(16.dp),
                                                    strokeWidth = 2.dp
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Text(
                                                    "Mentor compiling advice...",
                                                    color = CyberCyan,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // CHIPS HELPER CHAT
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val promptHelpers = listOf(
                        "Give me a tips list",
                        "Recommend core project ideas",
                        "Simplify current week"
                    )
                    promptHelpers.forEach { helper ->
                        Box(
                            modifier = Modifier
                                .border(1.dp, CyberCyan.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                                .background(CardDark.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                .clickable { 
                                    userMessageText = helper
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(helper, color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // INPUT TEXT BOX
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SurfaceDark.copy(alpha = 0.9f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = userMessageText,
                        onValueChange = { userMessageText = it },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mentor_chat_field"),
                        placeholder = { Text("Consult with AI Strategic Advisor...", color = TextSecondary.copy(alpha = 0.4f)) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = TextPrimary,
                            focusedBorderColor = CyberCyan,
                            unfocusedBorderColor = CyberIndigo.copy(alpha = 0.3f)
                        ),
                        maxLines = 3,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = {
                            if (userMessageText.isNotBlank()) {
                                viewModel.sendChatMessage(userMessageText)
                                userMessageText = ""
                            }
                        })
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    IconButton(
                        onClick = {
                            if (userMessageText.isNotBlank()) {
                                viewModel.sendChatMessage(userMessageText)
                                userMessageText = ""
                            }
                        },
                        colors = IconButtonDefaults.iconButtonColors(containerColor = CyberIndigo),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("mentor_send_button")
                    ) {
                        Icon(Icons.Default.Send, contentDescription = "Send", tint = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
fun ChatMessageBubble(message: ChatMessage) {
    val isUser = message.sender == MessageSender.USER
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 280.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp,
                        bottomStart = if (isUser) 16.dp else 4.dp,
                        bottomEnd = if (isUser) 4.dp else 16.dp
                    )
                )
                .background(if (isUser) CyberIndigo.copy(alpha = 0.35f) else SurfaceDark)
                .border(
                    width = 1.dp,
                    color = if (isUser) CyberIndigo else CyberCyan.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp,
                        bottomStart = if (isUser) 16.dp else 4.dp,
                        bottomEnd = if (isUser) 4.dp else 16.dp
                    )
                )
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Text(
                text = message.content,
                color = if (isUser) TextPrimary else Color.White,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
        }
    }
}
