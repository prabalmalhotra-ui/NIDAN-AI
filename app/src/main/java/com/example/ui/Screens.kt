package com.example.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import android.speech.RecognizerIntent
import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.data.ChatMessage
import com.example.data.VitalRecord
import com.example.data.MedicineReminder
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

// Navigation Routes
object Routes {
    const val WELCOME = "welcome"
    const val CHAT = "chat"
    const val SYMPTOM_CHECKER = "symptom_checker"
    const val HEALTH_TRACKING = "health_tracking"
    const val HOSPITALS = "hospitals"
    const val MEDICINE_REMINDER = "medicine_reminder"
}

@Composable
fun NidanAppNavigation(viewModel: HealthViewModel) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Routes.WELCOME
    ) {
        composable(Routes.WELCOME) {
            WelcomeScreen(navController = navController, viewModel = viewModel)
        }
        composable(Routes.CHAT) {
            ChatScreen(navController = navController, viewModel = viewModel)
        }
        composable(Routes.SYMPTOM_CHECKER) {
            SymptomCheckerScreen(navController = navController, viewModel = viewModel)
        }
        composable(Routes.HEALTH_TRACKING) {
            HealthTrackingScreen(navController = navController, viewModel = viewModel)
        }
        composable(Routes.HOSPITALS) {
            NearbyHospitalsScreen(navController = navController, viewModel = viewModel)
        }
        composable(Routes.MEDICINE_REMINDER) {
            MedicineReminderScreen(navController = navController, viewModel = viewModel)
        }
    }
}

// ==========================================
// WELCOME SCREEN
// ==========================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WelcomeScreen(navController: NavController, viewModel: HealthViewModel) {
    val context = LocalContext.current
    var showAuthDialog by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var privacyTitle by remember { mutableStateOf("") }
    var privacyBody by remember { mutableStateOf("") }

    val userEmail by viewModel.currentUserEmail.collectAsStateWithLifecycle()
    val isUserLoggedIn by viewModel.isUserLoggedIn.collectAsStateWithLifecycle()

    val pdfFile by viewModel.pdfFileState.collectAsStateWithLifecycle()
    val pdfStatus by viewModel.pdfStatusMessage.collectAsStateWithLifecycle()

    LaunchedEffect(pdfFile) {
        pdfFile?.let { file ->
            try {
                val uri = androidx.core.content.FileProvider.getUriForFile(
                    context,
                    "com.example.fileprovider",
                    file
                )
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "Share Health Report PDF"))
            } catch (e: Exception) {
                Toast.makeText(context, "Error sharing PDF: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        }
    }

    LaunchedEffect(pdfStatus) {
        pdfStatus?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearPdfStatus()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MedicalServices,
                            contentDescription = "Medical Services Logo",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "Nidan AI",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            if (isUserLoggedIn) {
                                showProfileDialog = true
                            } else {
                                showAuthDialog = true
                            }
                        },
                        modifier = Modifier.testTag("account_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountCircle,
                            contentDescription = "Profile Details",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(32.dp),
            contentPadding = PaddingValues(bottom = 40.dp)
        ) {
            // Hero Header
            item {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Glow Heart Container
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(140.dp)
                            .shadow(
                                elevation = 16.dp,
                                shape = RoundedCornerShape(32.dp),
                                clip = false,
                                ambientColor = Color(0x220052CC),
                                spotColor = Color(0x330052CC)
                            )
                            .background(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primaryContainer,
                                        MaterialTheme.colorScheme.primary
                                    )
                                ),
                                shape = RoundedCornerShape(32.dp)
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = "Clinical Heart Shield",
                            tint = Color.White,
                            modifier = Modifier.size(64.dp)
                        )
                    }

                    Text(
                        text = "Nidan AI",
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 8.dp)
                    )

                    Text(
                        text = "Your AI-Powered Medical Assistant",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "Get instant medical guidance, check symptoms, track your health, and find nearby care — all in one clinical-grade app.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.outline,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .widthIn(max = 500.dp)
                            .padding(horizontal = 16.dp),
                        lineHeight = 26.sp
                    )
                }
            }

            // Bento Feature Grid
            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        BentoCard(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chat_card"),
                            title = "AI Medical Chat",
                            desc = "Real-time intelligent diagnostic assistance.",
                            icon = Icons.Default.Psychology,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.15f),
                            iconColor = MaterialTheme.colorScheme.secondary,
                            onClick = { navController.navigate(Routes.CHAT) }
                        )

                        BentoCard(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tracking_card"),
                            title = "Health Tracking",
                            desc = "Continuous vital metrics monitoring.",
                            icon = Icons.Default.Analytics,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.15f),
                            iconColor = MaterialTheme.colorScheme.secondary,
                            onClick = { navController.navigate(Routes.HEALTH_TRACKING) }
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        BentoCard(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("symptom_card"),
                            title = "Symptom Checker",
                            desc = "Analyze symptoms with clinical precision.",
                            icon = Icons.Default.MedicalInformation,
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.15f),
                            iconColor = MaterialTheme.colorScheme.tertiary,
                            onClick = { navController.navigate(Routes.SYMPTOM_CHECKER) }
                        )

                        BentoCard(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("hospitals_card"),
                            title = "Nearby Hospitals",
                            desc = "Find verified care facilities near you.",
                            icon = Icons.Default.LocationOn,
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f),
                            iconColor = MaterialTheme.colorScheme.primary,
                            onClick = { navController.navigate(Routes.HOSPITALS) }
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        BentoCard(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("medicine_reminder_card"),
                            title = "Medicine Reminders",
                            desc = "Track dosages and schedule intake logs.",
                            icon = Icons.Default.MedicalServices,
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f),
                            iconColor = MaterialTheme.colorScheme.primary,
                            onClick = { navController.navigate(Routes.MEDICINE_REMINDER) }
                        )

                        BentoCard(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_pdf_card"),
                            title = "Clinical Report PDF",
                            desc = "Generate clinical report of metrics & reminders.",
                            icon = Icons.Default.PictureAsPdf,
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.15f),
                            iconColor = MaterialTheme.colorScheme.tertiary,
                            onClick = { viewModel.generatePdfReport(context) }
                        )
                    }
                }
            }

            // How It Works
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(24.dp)
                        )
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Text(
                        text = "How it Works",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    Column(
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        WorkflowStepCard(
                            stepNumber = "1",
                            icon = Icons.Default.Chat,
                            title = "Describe Symptoms",
                            desc = "Tell Nidan AI how you're feeling in natural, conversational language."
                        )

                        WorkflowStepCard(
                            stepNumber = "2",
                            icon = Icons.Default.Analytics,
                            title = "Clinical Analysis",
                            desc = "Our AI analyzes your inputs against secure peer-reviewed medical databases."
                        )

                        WorkflowStepCard(
                            stepNumber = "3",
                            icon = Icons.Default.MedicalServices,
                            title = "Get Guidance",
                            desc = "Receive immediate advice or find verified nearby urgent care clinics."
                        )
                    }
                }
            }

            // Call to Actions
            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = { navController.navigate(Routes.SYMPTOM_CHECKER) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("get_started_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(text = "Get Started", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                            Icon(imageVector = Icons.Default.ArrowForward, contentDescription = "Arrow Right")
                        }
                    }

                    OutlinedButton(
                        onClick = { showAuthDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("sign_in_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = ButtonDefaults.outlinedButtonBorder.copy(width = 2.dp)
                    ) {
                        Text(text = "Sign In", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Trust badging
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TrustBadgeItem(icon = Icons.Default.VerifiedUser, text = "HIPAA COMPLIANT")
                    TrustBadgeItem(icon = Icons.Default.Security, text = "AES-256 ENCRYPTION")
                    TrustBadgeItem(icon = Icons.Default.AssignmentTurnedIn, text = "PROVIDER VERIFIED")
                }
            }

            // Footer
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Divider(color = MaterialTheme.colorScheme.outlineVariant)

                    Text(
                        text = "Nidan AI",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "© 2026 Nidan AI. Clinical Precision.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Privacy Policy",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline,
                            modifier = Modifier
                                .clickable {
                                    privacyTitle = "Privacy Policy"
                                    privacyBody = "At Nidan AI, your health privacy is absolute. All diagnostic conversations and vital recordings are fully encrypted with AES-256 protocols and local SQLite silos. We strictly comply with HIPAA regulations, meaning your personal health records are never leased, distributed, or exposed to third-party commercial databases. Your secure parameters belong only to you."
                                    showPrivacyDialog = true
                                }
                                .padding(4.dp)
                        )
                        Text(text = "•", color = MaterialTheme.colorScheme.outline, style = MaterialTheme.typography.labelSmall)
                        Text(
                            text = "Terms of Service",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline,
                            modifier = Modifier
                                .clickable {
                                    privacyTitle = "Terms of Service"
                                    privacyBody = "Nidan AI is an experimental clinical triage simulator utilizing machine-learning models (Gemini-3.5-flash). By using this app, you acknowledge that all AI diagnostics reports, symptoms checking, and recommendations are strictly informational and educational. Nidan AI is NOT a doctor, medical device, or diagnostic platform, and must not replace professional advice, physical consult, or emergency room triage."
                                    showPrivacyDialog = true
                                }
                                .padding(4.dp)
                        )
                        Text(text = "•", color = MaterialTheme.colorScheme.outline, style = MaterialTheme.typography.labelSmall)
                        Text(
                            text = "Contact Support",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline,
                            modifier = Modifier
                                .clickable {
                                    val intent = Intent(Intent.ACTION_SENDTO).apply {
                                        data = Uri.parse("mailto:support@nidanai.com")
                                        putExtra(Intent.EXTRA_SUBJECT, "Nidan AI App Feedback")
                                    }
                                    try {
                                        context.startActivity(intent)
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "Email support at: support@nidanai.com", Toast.LENGTH_LONG).show()
                                    }
                                }
                                .padding(4.dp)
                        )
                    }
                }
            }
        }
    }

    // --- Authentication Dialog ---
    if (showAuthDialog) {
        var emailInput by remember { mutableStateOf(userEmail) }
        Dialog(onDismissRequest = { showAuthDialog = false }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Secure Lock Icon",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp)
                    )

                    Text(
                        text = "Clinical Secure Login",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        text = "Log in to link your clinical profiles securely. We implement AES-256 state encryption.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.outline,
                        textAlign = TextAlign.Center
                    )

                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = { emailInput = it },
                        label = { Text("Physician / Patient Email") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_email_input"),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showAuthDialog = false },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = {
                                if (emailInput.isNotBlank()) {
                                    viewModel.login(emailInput)
                                    showAuthDialog = false
                                    Toast.makeText(context, "Successfully logged in as $emailInput", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("auth_submit_button")
                        ) {
                            Text("Confirm")
                        }
                    }
                }
            }
        }
    }

    // --- User Profile / Settings Dialog ---
    if (showProfileDialog) {
        Dialog(onDismissRequest = { showProfileDialog = false }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.AccountCircle,
                        contentDescription = "User Portrait",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(64.dp)
                    )

                    Text(
                        text = "Patient Portal Profile",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Registered Email:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                            Text(userEmail, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Data Policy:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                            Text("Silo Encryption", style = MaterialTheme.typography.labelMedium, color = Color(0xFF00875A))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Compliance:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                            Text("HIPAA Verified", style = MaterialTheme.typography.labelMedium, color = Color(0xFF00875A))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                viewModel.logout()
                                showProfileDialog = false
                                Toast.makeText(context, "Logged out", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("logout_button"),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) {
                            Text("Log Out")
                        }

                        Button(
                            onClick = { showProfileDialog = false },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Close")
                        }
                    }
                }
            }
        }
    }

    // --- Legal/Privacy/Terms Dialog ---
    if (showPrivacyDialog) {
        Dialog(onDismissRequest = { showPrivacyDialog = false }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = privacyTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Text(
                        text = privacyBody,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 22.sp,
                        textAlign = TextAlign.Justify
                    )

                    Button(
                        onClick = { showPrivacyDialog = false },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("I Understand")
                    }
                }
            }
        }
    }
}

@Composable
fun BentoCard(
    modifier: Modifier = Modifier,
    title: String,
    desc: String,
    icon: ImageVector,
    containerColor: Color,
    iconColor: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .height(180.dp)
            .clickable { onClick() }
            .shadow(4.dp, shape = RoundedCornerShape(20.dp)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.Start
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .background(containerColor, shape = RoundedCornerShape(12.dp))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = "$title Icon",
                    tint = iconColor,
                    modifier = Modifier.size(24.dp)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = desc,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.outline,
                    lineHeight = 16.sp
                )
            }
        }
    }
}

@Composable
fun WorkflowStepCard(
    stepNumber: String,
    icon: ImageVector,
    title: String,
    desc: String
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, shape = RoundedCornerShape(16.dp)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .background(MaterialTheme.colorScheme.primary, shape = CircleShape)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Step $stepNumber: $title",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = desc,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.outline,
                    lineHeight = 18.sp
                )
            }
        }
    }
}

@Composable
fun TrustBadgeItem(icon: ImageVector, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.alpha(0.7f)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = text,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.outline,
            letterSpacing = 0.5.sp
        )
    }
}

// ==========================================
// CHAT SCREEN
// ==========================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(navController: NavController, viewModel: HealthViewModel) {
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val isChatLoading by viewModel.isChatLoading.collectAsStateWithLifecycle()
    var textInput by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val lazyListState = rememberLazyListState()

    // Scroll to bottom when new messages arrive
    LaunchedEffect(chatMessages.size) {
        if (chatMessages.isNotEmpty()) {
            lazyListState.animateScrollToItem(chatMessages.size - 1)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("AI Medical Chat", fontWeight = FontWeight.Bold)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(Color(0xFF00875A), CircleShape)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Clinical Guidance AI", fontSize = 11.sp, color = MaterialTheme.colorScheme.outline)
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.clearChatMessages() },
                        modifier = Modifier.testTag("clear_chat_button")
                    ) {
                        Icon(imageVector = Icons.Default.DeleteSweep, contentDescription = "Clear Chat", tint = MaterialTheme.colorScheme.error)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
        ) {
            // Medical Warning Banner
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f)),
                shape = RoundedCornerShape(0.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Medical Disclaimer",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Disclaimer: Nidan AI provides automated triage guidance and clinical education. It is not an alternative to an in-person diagnostic evaluation.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 15.sp
                    )
                }
            }

            // Chat Messages List
            LazyColumn(
                state = lazyListState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(top = 16.dp, bottom = 16.dp)
            ) {
                items(chatMessages) { msg ->
                    ChatBubble(message = msg)
                }

                if (isChatLoading) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .background(
                                    MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(16.dp, 16.dp, 16.dp, 0.dp)
                                )
                                .padding(12.dp)
                                .widthIn(max = 280.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Text("Analyzing symptoms...", fontSize = 13.sp, color = MaterialTheme.colorScheme.outline)
                        }
                    }
                }
            }

            // Quick Symptom Chips
            if (chatMessages.size <= 2 && !isChatLoading) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val prompt1 = "I have a sudden headache and feel nauseous."
                    val prompt2 = "What are early signs of hypertension?"

                    SuggestionChip(
                        onClick = {
                            textInput = prompt1
                            viewModel.sendChatMessage(prompt1)
                            textInput = ""
                        },
                        label = { Text("Sudden headache", fontSize = 12.sp) },
                        modifier = Modifier.testTag("symptom_chip_1")
                    )

                    SuggestionChip(
                        onClick = {
                            textInput = prompt2
                            viewModel.sendChatMessage(prompt2)
                            textInput = ""
                        },
                        label = { Text("Hypertension signs", fontSize = 12.sp) },
                        modifier = Modifier.testTag("symptom_chip_2")
                    )
                }
            }

            // Bottom Input Row
            val context = LocalContext.current
            val speechRecognizerLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult()
            ) { result ->
                if (result.resultCode == Activity.RESULT_OK) {
                    val spokenText = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
                    if (!spokenText.isNullOrBlank()) {
                        textInput = spokenText
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = textInput,
                    onValueChange = { textInput = it },
                    placeholder = { Text("Consult with clinical intelligence...") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_input_field"),
                    maxLines = 3,
                    shape = RoundedCornerShape(24.dp),
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                try {
                                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                                        putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your symptom or health query...")
                                    }
                                    speechRecognizerLauncher.launch(intent)
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Voice input not supported on this device.", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.testTag("chat_voice_input_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = "Voice Input",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                )

                IconButton(
                    onClick = {
                        if (textInput.isNotBlank()) {
                            viewModel.sendChatMessage(textInput)
                            textInput = ""
                        }
                    },
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                        .size(48.dp)
                        .testTag("chat_send_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Send,
                        contentDescription = "Send Chat",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ChatBubble(message: ChatMessage) {
    val isUser = message.sender == "user"
    val alignment = if (isUser) Alignment.End else Alignment.Start
    val bg = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
    val textColor = if (isUser) Color.White else MaterialTheme.colorScheme.onSurface
    val shape = if (isUser) {
        RoundedCornerShape(16.dp, 16.dp, 0.dp, 16.dp)
    } else {
        RoundedCornerShape(16.dp, 16.dp, 16.dp, 0.dp)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        Box(
            modifier = Modifier
                .background(bg, shape)
                .border(
                    width = if (!isUser) 1.dp else 0.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                    shape = shape
                )
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .widthIn(max = 280.dp)
        ) {
            Text(
                text = message.text,
                color = textColor,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )
        }
    }
}

// ==========================================
// SYMPTOM CHECKER SCREEN
// ==========================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SymptomCheckerScreen(navController: NavController, viewModel: HealthViewModel) {
    val symptoms by viewModel.symptomsDescription.collectAsStateWithLifecycle()
    val duration by viewModel.symptomsDuration.collectAsStateWithLifecycle()
    val severity by viewModel.symptomsSeverity.collectAsStateWithLifecycle()
    val age by viewModel.userAge.collectAsStateWithLifecycle()
    val gender by viewModel.userGender.collectAsStateWithLifecycle()
    val notes by viewModel.additionalNotes.collectAsStateWithLifecycle()

    val analysisResult by viewModel.symptomAnalysisResult.collectAsStateWithLifecycle()
    val analysisState by viewModel.symptomAnalysisState.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val speechRecognizerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spokenText = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spokenText.isNullOrBlank()) {
                viewModel.symptomsDescription.value = spokenText
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Clinical Triage Portal", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 40.dp)
        ) {
            if (analysisState != "Success") {
                // Intro Header
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Symptom Checker Form",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Complete your symptoms profile. Our AI clinical triage analyzes pathways to guide care requirements.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }

                // Symptoms Text Input
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("1. Describe Symptoms", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                        OutlinedTextField(
                            value = symptoms,
                            onValueChange = { viewModel.symptomsDescription.value = it },
                            placeholder = { Text("E.g. Mild headache, chest congestion, sore throat...") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp)
                                .testTag("symptoms_input"),
                            maxLines = 5,
                            trailingIcon = {
                                IconButton(
                                    onClick = {
                                        try {
                                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                                                putExtra(RecognizerIntent.EXTRA_PROMPT, "Describe your symptoms aloud...")
                                            }
                                            speechRecognizerLauncher.launch(intent)
                                        } catch (e: Exception) {
                                            Toast.makeText(context, "Voice input not supported on this device.", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier.testTag("symptoms_voice_input_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Mic,
                                        contentDescription = "Voice Input",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        )
                    }
                }

                // Age and Duration
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Age", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                            OutlinedTextField(
                                value = age,
                                onValueChange = { viewModel.userAge.value = it },
                                placeholder = { Text("e.g. 28") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("symptoms_age"),
                                singleLine = true
                            )
                        }

                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Duration (Days)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                            OutlinedTextField(
                                value = duration,
                                onValueChange = { viewModel.symptomsDuration.value = it },
                                placeholder = { Text("e.g. 3") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("symptoms_duration"),
                                singleLine = true
                            )
                        }
                    }
                }

                // Severity Selection
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("2. Severity Level", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            listOf("Mild", "Moderate", "Severe").forEach { level ->
                                val selected = severity == level
                                val color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .background(
                                            color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f) else Color.Transparent,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .border(2.dp, color, RoundedCornerShape(12.dp))
                                        .clickable { viewModel.symptomsSeverity.value = level }
                                        .testTag("symptoms_severity_$level")
                                ) {
                                    Text(
                                        text = level,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Gender Selection
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("3. Biological Gender", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            listOf("Female", "Male", "Other").forEach { gend ->
                                val selected = gender == gend
                                val color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .background(
                                            color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f) else Color.Transparent,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .border(2.dp, color, RoundedCornerShape(12.dp))
                                        .clickable { viewModel.userGender.value = gend }
                                ) {
                                    Text(
                                        text = gend,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Additional History
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("4. Medical History / Notes (Optional)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { viewModel.additionalNotes.value = it },
                            placeholder = { Text("E.g. Diabetes history, on blood thinners...") },
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 3
                        )
                    }
                }

                // Run Analysis Button
                item {
                    Button(
                        onClick = { viewModel.runSymptomChecker() },
                        enabled = symptoms.isNotBlank() && analysisState != "Analyzing",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("run_analysis_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (analysisState == "Analyzing") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White)
                                Text("Analyzing Symptoms...")
                            }
                        } else {
                            Text("Analyze Symptoms with AI", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            } else {
                // Analysis Report Display
                item {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(8.dp, shape = RoundedCornerShape(24.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AssignmentTurnedIn,
                                        contentDescription = "Clinical Diagnostic Badge",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Text(
                                        text = "AI Clinical Diagnostics Report",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                Divider(color = MaterialTheme.colorScheme.outlineVariant)

                                Text(
                                    text = analysisResult ?: "No results returned. Try checking the format.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    lineHeight = 24.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        // CTA buttons for Report
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.resetSymptomChecker() },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(56.dp)
                                    .testTag("reset_checker_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("New Diagnostics check")
                            }

                            Button(
                                onClick = { navController.navigate(Routes.HOSPITALS) },
                                modifier = Modifier
                                    .weight(1.2f)
                                    .height(56.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.LocalHospital, contentDescription = "Hospital Icon")
                                    Text("Find Nearby Care")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// HEALTH TRACKING (VITALS) SCREEN
// ==========================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HealthTrackingScreen(navController: NavController, viewModel: HealthViewModel) {
    val vitalsList by viewModel.vitalRecords.collectAsStateWithLifecycle()
    val vitalsLoggedSuccess by viewModel.vitalsLogSuccess.collectAsStateWithLifecycle()

    val sysVal by viewModel.systolicInput.collectAsStateWithLifecycle()
    val diaVal by viewModel.diastolicInput.collectAsStateWithLifecycle()
    val hrVal by viewModel.heartRateInput.collectAsStateWithLifecycle()
    val sugarVal by viewModel.bloodSugarInput.collectAsStateWithLifecycle()
    val tempVal by viewModel.temperatureInput.collectAsStateWithLifecycle()
    val noteVal by viewModel.vitalNoteInput.collectAsStateWithLifecycle()

    var showLogForm by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Clinical Vital Tracker", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (vitalsList.isNotEmpty()) {
                        IconButton(
                            onClick = { viewModel.clearAllVitals() },
                            modifier = Modifier.testTag("clear_vitals_button")
                        ) {
                            Icon(imageVector = Icons.Default.Delete, contentDescription = "Clear Vitals", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showLogForm = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                modifier = Modifier.testTag("open_log_form_button")
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Log Vital Record")
            }
        },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 80.dp)
        ) {
            // Summary Dashboard Vitals Card
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Vitals Dashboard",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Real-time vitals monitoring logs. Red highlights values out of physiological safe ranges.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }

            // Cards showing latest vital stats
            item {
                val latest = vitalsList.firstOrNull()
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val sys = latest?.systolic ?: 0
                    val dia = latest?.diastolic ?: 0
                    val bpCategory = getBPCategory(sys, dia)

                    VitalStatusMiniCard(
                        modifier = Modifier.weight(1f),
                        title = "Blood Pressure",
                        value = if (latest != null) "$sys/$dia" else "--",
                        unit = "mmHg",
                        status = bpCategory.first,
                        statusColor = bpCategory.second,
                        icon = Icons.Default.Favorite
                    )

                    val hr = latest?.heartRate ?: 0
                    val hrCategory = getHRCategory(hr)
                    VitalStatusMiniCard(
                        modifier = Modifier.weight(1f),
                        title = "Heart Rate",
                        value = if (latest != null) "$hr" else "--",
                        unit = "bpm",
                        status = hrCategory.first,
                        statusColor = hrCategory.second,
                        icon = Icons.Default.FavoriteBorder
                    )
                }
            }

            item {
                val latest = vitalsList.firstOrNull()
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val sugar = latest?.bloodSugar ?: 0
                    val sugarCategory = getSugarCategory(sugar)
                    VitalStatusMiniCard(
                        modifier = Modifier.weight(1f),
                        title = "Blood Sugar",
                        value = if (latest != null) "$sugar" else "--",
                        unit = "mg/dL",
                        status = sugarCategory.first,
                        statusColor = sugarCategory.second,
                        icon = Icons.Default.WaterDrop
                    )

                    val temp = latest?.temperature ?: 0.0
                    val tempCategory = getTempCategory(temp)
                    VitalStatusMiniCard(
                        modifier = Modifier.weight(1f),
                        title = "Temperature",
                        value = if (latest != null) String.format("%.1f", temp) else "--",
                        unit = "°F",
                        status = tempCategory.first,
                        statusColor = tempCategory.second,
                        icon = Icons.Default.Thermostat
                    )
                }
            }

            // Vitals Trend Analytics Card (Data Visualization)
            if (vitalsList.isNotEmpty()) {
                item {
                    VitalsTrendChart(vitalsList = vitalsList)
                }
            }

            // Historic Data Logs Title
            item {
                Text(
                    text = "Historic Clinical Logs",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            if (vitalsList.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.WarningAmber,
                                contentDescription = "No Records Badge",
                                tint = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                "No registered vital records. Click '+' to log your first bp, pulse, temperature, or blood sugar.",
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                    }
                }
            } else {
                items(vitalsList) { record ->
                    HistoricVitalItem(record = record, onDelete = { viewModel.deleteVitalRecord(record.id) })
                }
            }
        }
    }

    // --- Log Vitals Form Dialog ---
    if (showLogForm) {
        Dialog(onDismissRequest = { showLogForm = false }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .widthIn(max = 450.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Log Clinical Vitals",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Divider(color = MaterialTheme.colorScheme.outlineVariant)

                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Systolic & Diastolic BP Row
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(
                                value = sysVal,
                                onValueChange = { viewModel.systolicInput.value = it },
                                label = { Text("Systolic BP") },
                                placeholder = { Text("e.g. 120") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("systolic_input"),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = diaVal,
                                onValueChange = { viewModel.diastolicInput.value = it },
                                label = { Text("Diastolic BP") },
                                placeholder = { Text("e.g. 80") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("diastolic_input"),
                                singleLine = true
                            )
                        }

                        // Heart Rate & Blood Sugar Row
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(
                                value = hrVal,
                                onValueChange = { viewModel.heartRateInput.value = it },
                                label = { Text("Pulse (bpm)") },
                                placeholder = { Text("e.g. 72") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("heart_rate_input"),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = sugarVal,
                                onValueChange = { viewModel.bloodSugarInput.value = it },
                                label = { Text("Sugar (mg/dL)") },
                                placeholder = { Text("e.g. 95") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("blood_sugar_input"),
                                singleLine = true
                            )
                        }

                        // Temp
                        OutlinedTextField(
                            value = tempVal,
                            onValueChange = { viewModel.temperatureInput.value = it },
                            label = { Text("Temperature (°F)") },
                            placeholder = { Text("e.g. 98.6") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("temp_input"),
                            singleLine = true
                        )

                        // General note
                        OutlinedTextField(
                            value = noteVal,
                            onValueChange = { viewModel.vitalNoteInput.value = it },
                            label = { Text("Symptoms / Lifestyle Notes") },
                            placeholder = { Text("e.g. Logged fasting, slight fatigue...") },
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 2
                        )
                    }

                    if (vitalsLoggedSuccess) {
                        Text(
                            "Record logged in clinical silos successfully!",
                            color = Color(0xFF00875A),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showLogForm = false },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Cancel")
                        }

                        Button(
                            onClick = {
                                viewModel.saveVitalRecord()
                                scope.launch {
                                    kotlinx.coroutines.delay(800)
                                    showLogForm = false
                                }
                            },
                            modifier = Modifier
                                .weight(1.2f)
                                .testTag("save_vitals_button")
                        ) {
                            Text("Save Vitals")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VitalStatusMiniCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    unit: String,
    status: String,
    statusColor: Color,
    icon: ImageVector
) {
    Card(
        modifier = modifier
            .height(130.dp)
            .shadow(2.dp, shape = RoundedCornerShape(16.dp)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = title, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.outline)
                Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
            }

            Column {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(text = value, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = unit, fontSize = 11.sp, color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(bottom = 2.dp))
                }

                Box(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .background(statusColor.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(text = status, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = statusColor)
                }
            }
        }
    }
}

@Composable
fun HistoricVitalItem(record: VitalRecord, onDelete: () -> Unit) {
    val dateString = remember(record.timestamp) {
        val sdf = SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.getDefault())
        sdf.format(Date(record.timestamp))
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, shape = RoundedCornerShape(16.dp)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = dateString, fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Delete record",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .size(16.dp)
                        .clickable { onDelete() }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Blood Pressure & HR info
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    HistoricItemStat(label = "BP", value = "${record.systolic}/${record.diastolic}", unit = "mmHg")
                    HistoricItemStat(label = "Pulse", value = "${record.heartRate}", unit = "bpm")
                    HistoricItemStat(label = "Sugar", value = "${record.bloodSugar}", unit = "mg/dL")
                    HistoricItemStat(label = "Temp", value = String.format("%.1f", record.temperature), unit = "°F")
                }
            }

            if (record.note.isNotBlank()) {
                Divider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = "Physiologist Notes: ${record.note}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.outline,
                    lineHeight = 16.sp
                )
            }
        }
    }
}

@Composable
fun HistoricItemStat(label: String, value: String, unit: String) {
    Column {
        Text(text = label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.outline)
        Row(verticalAlignment = Alignment.Bottom) {
            Text(text = value, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            Spacer(modifier = Modifier.width(2.dp))
            Text(text = unit, fontSize = 9.sp, color = MaterialTheme.colorScheme.outline)
        }
    }
}

// Logical categories for vitals
private fun getBPCategory(systolic: Int, diastolic: Int): Pair<String, Color> {
    if (systolic == 0 && diastolic == 0) return Pair("No Data", Color(0xFF737685))
    return when {
        systolic < 120 && diastolic < 80 -> Pair("Normal", Color(0xFF00875A))
        systolic in 120..129 && diastolic < 80 -> Pair("Elevated", Color(0xFFE5A93C))
        systolic in 130..139 || diastolic in 80..89 -> Pair("Stage 1 Hypertension", Color(0xFFDE350B))
        systolic >= 140 || diastolic >= 90 -> Pair("Stage 2 Hypertension", Color(0xFFDE350B))
        else -> Pair("Normal", Color(0xFF00875A))
    }
}

private fun getHRCategory(hr: Int): Pair<String, Color> {
    if (hr == 0) return Pair("No Data", Color(0xFF737685))
    return when {
        hr < 60 -> Pair("Bradycardia (Low)", Color(0xFF0052CC))
        hr in 60..100 -> Pair("Normal (Resting)", Color(0xFF00875A))
        else -> Pair("Tachycardia (High)", Color(0xFFDE350B))
    }
}

private fun getSugarCategory(sugar: Int): Pair<String, Color> {
    if (sugar == 0) return Pair("No Data", Color(0xFF737685))
    return when {
        sugar < 70 -> Pair("Hypoglycemia (Low)", Color(0xFFDE350B))
        sugar in 70..100 -> Pair("Normal (Fasting)", Color(0xFF00875A))
        sugar in 101..125 -> Pair("Prediabetes", Color(0xFFE5A93C))
        else -> Pair("Diabetes Range", Color(0xFFDE350B))
    }
}

private fun getTempCategory(temp: Double): Pair<String, Color> {
    if (temp == 0.0) return Pair("No Data", Color(0xFF737685))
    return when {
        temp < 97.0 -> Pair("Hypothermia", Color(0xFF0052CC))
        temp in 97.0..99.0 -> Pair("Normal", Color(0xFF00875A))
        temp in 99.1..100.4 -> Pair("Low-grade Fever", Color(0xFFE5A93C))
        else -> Pair("High Fever", Color(0xFFDE350B))
    }
}

// ==========================================
// VITALS TREND CHART DATA VISUALIZATION
// ==========================================

@Composable
fun VitalsTrendChart(vitalsList: List<VitalRecord>, modifier: Modifier = Modifier) {
    var selectedMetric by remember { mutableStateOf("Blood Pressure") } // "Blood Pressure", "Heart Rate", "Blood Sugar"
    
    // Get last 7 entries and reverse them so they are in chronological order
    val chartData = remember(vitalsList, selectedMetric) {
        vitalsList.take(7).reversed()
    }
    
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(24.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)), RoundedCornerShape(24.dp))
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Clinical Trends",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Visualization of your last ${chartData.size} logs",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = Icons.Default.Analytics,
                    contentDescription = "Trend Icon",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }
            
            // Selection Tabs (Blood Pressure, Heart Rate, Blood Sugar)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Blood Pressure", "Heart Rate", "Blood Sugar").forEach { metric ->
                    val isSelected = selectedMetric == metric
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            )
                            .border(
                                BorderStroke(
                                    1.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                ),
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { selectedMetric = metric }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = metric,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            
            if (chartData.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No logs available for trends.", color = MaterialTheme.colorScheme.outline)
                }
            } else {
                // Let's render the Custom Canvas Chart!
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .padding(vertical = 8.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val width = size.width
                        val height = size.height
                        
                        // Draw grid lines (horizontal background lines)
                        val gridLineCount = 4
                        val gridStepY = height / (gridLineCount + 1)
                        for (i in 1..gridLineCount) {
                            val y = gridStepY * i
                            drawLine(
                                color = Color(0xFF49454F).copy(alpha = 0.3f),
                                start = Offset(0f, y),
                                end = Offset(width, y),
                                strokeWidth = 1.dp.toPx()
                            )
                        }
                        
                        val pointsCount = chartData.size
                        val stepX = if (pointsCount > 1) width / (pointsCount - 1) else width
                        
                        if (selectedMetric == "Blood Pressure") {
                            // Two lines: Systolic and Diastolic
                            // We normalize between min=40, max=200
                            val minVal = 40.0
                            val maxVal = 200.0
                            val range = maxVal - minVal
                            
                            val systolicPoints = chartData.mapIndexed { idx, item ->
                                val sys = item.systolic.toDouble().coerceIn(40.0, 200.0)
                                val x = if (pointsCount > 1) idx * stepX else width / 2
                                val y = height - (((sys - minVal) / range) * height).toFloat()
                                Offset(x, y)
                            }
                            
                            val diastolicPoints = chartData.mapIndexed { idx, item ->
                                val dia = item.diastolic.toDouble().coerceIn(40.0, 200.0)
                                val x = if (pointsCount > 1) idx * stepX else width / 2
                                val y = height - (((dia - minVal) / range) * height).toFloat()
                                Offset(x, y)
                            }
                            
                            // Draw Systolic Gradient Fill & Path
                            if (systolicPoints.size > 1) {
                                val sysPath = Path().apply {
                                    moveTo(systolicPoints.first().x, systolicPoints.first().y)
                                    for (i in 1 until systolicPoints.size) {
                                        lineTo(systolicPoints[i].x, systolicPoints[i].y)
                                    }
                                }
                                drawPath(
                                    path = sysPath,
                                    color = Color(0xFFD0BCFF),
                                    style = Stroke(width = 3.dp.toPx())
                                )
                                
                                // Draw Area under Systolic path
                                val sysFillPath = Path().apply {
                                    moveTo(systolicPoints.first().x, height)
                                    lineTo(systolicPoints.first().x, systolicPoints.first().y)
                                    for (i in 1 until systolicPoints.size) {
                                        lineTo(systolicPoints[i].x, systolicPoints[i].y)
                                    }
                                    lineTo(systolicPoints.last().x, height)
                                    close()
                                }
                                drawPath(
                                    path = sysFillPath,
                                    brush = Brush.verticalGradient(
                                        colors = listOf(Color(0xFFD0BCFF).copy(alpha = 0.25f), Color.Transparent),
                                        startY = 0f,
                                        endY = height
                                    )
                                )
                            }
                            
                            // Draw Diastolic Path
                            if (diastolicPoints.size > 1) {
                                val diaPath = Path().apply {
                                    moveTo(diastolicPoints.first().x, diastolicPoints.first().y)
                                    for (i in 1 until diastolicPoints.size) {
                                        lineTo(diastolicPoints[i].x, diastolicPoints[i].y)
                                    }
                                }
                                drawPath(
                                    path = diaPath,
                                    color = Color(0xFFE8DEF8),
                                    style = Stroke(
                                        width = 2.dp.toPx(),
                                        pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                                    )
                                )
                            }
                            
                            // Draw points
                            systolicPoints.forEach { offset ->
                                drawCircle(
                                    color = Color(0xFFD0BCFF),
                                    radius = 5.dp.toPx(),
                                    center = offset
                                )
                                drawCircle(
                                    color = Color(0xFF1C1B1F),
                                    radius = 2.5.dp.toPx(),
                                    center = offset
                                )
                            }
                            
                            diastolicPoints.forEach { offset ->
                                drawCircle(
                                    color = Color(0xFFE8DEF8),
                                    radius = 4.5.dp.toPx(),
                                    center = offset
                                )
                                drawCircle(
                                    color = Color(0xFF1C1B1F),
                                    radius = 2.0.dp.toPx(),
                                    center = offset
                                )
                            }
                        } else {
                            // Single line for Pulse (Heart Rate) or Blood Sugar
                            val isPulse = selectedMetric == "Heart Rate"
                            val values = chartData.map {
                                if (isPulse) it.heartRate.toDouble() else it.bloodSugar.toDouble()
                            }
                            val minVal = ((values.minOrNull() ?: 60.0).coerceAtMost(if (isPulse) 50.0 else 70.0) - 10.0).coerceAtLeast(0.0)
                            val maxVal = (values.maxOrNull() ?: 120.0).coerceAtLeast(if (isPulse) 110.0 else 140.0) + 15.0
                            val range = if (maxVal > minVal) maxVal - minVal else 1.0
                            
                            val pathPoints = chartData.mapIndexed { idx, item ->
                                val v = if (isPulse) item.heartRate.toDouble() else item.bloodSugar.toDouble()
                                val x = if (pointsCount > 1) idx * stepX else width / 2
                                val y = height - (((v - minVal) / range) * height).toFloat()
                                Offset(x, y)
                            }
                            
                            if (pathPoints.size > 1) {
                                val trendPath = Path().apply {
                                    moveTo(pathPoints.first().x, pathPoints.first().y)
                                    for (i in 1 until pathPoints.size) {
                                        lineTo(pathPoints[i].x, pathPoints[i].y)
                                    }
                                }
                                drawPath(
                                    path = trendPath,
                                    color = Color(0xFFD0BCFF),
                                    style = Stroke(width = 3.dp.toPx())
                                )
                                
                                val fillPath = Path().apply {
                                    moveTo(pathPoints.first().x, height)
                                    lineTo(pathPoints.first().x, pathPoints.first().y)
                                    for (i in 1 until pathPoints.size) {
                                        lineTo(pathPoints[i].x, pathPoints[i].y)
                                    }
                                    lineTo(pathPoints.last().x, height)
                                    close()
                                }
                                drawPath(
                                    path = fillPath,
                                    brush = Brush.verticalGradient(
                                        colors = listOf(Color(0xFFD0BCFF).copy(alpha = 0.3f), Color.Transparent),
                                        startY = 0f,
                                        endY = height
                                    )
                                )
                            }
                            
                            pathPoints.forEach { offset ->
                                drawCircle(
                                    color = Color(0xFFD0BCFF),
                                    radius = 5.dp.toPx(),
                                    center = offset
                                )
                                drawCircle(
                                    color = Color(0xFF1C1B1F),
                                    radius = 2.5.dp.toPx(),
                                    center = offset
                                )
                            }
                        }
                    }
                }
                
                // Bottom Labels (Dates/Timestamps)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val sdf = SimpleDateFormat("MM/dd HH:mm", Locale.getDefault())
                    chartData.forEach { item ->
                        Text(
                            text = sdf.format(Date(item.timestamp)),
                            fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(44.dp)
                        )
                    }
                }
                
                // Color Legends
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (selectedMetric == "Blood Pressure") {
                        Box(modifier = Modifier.size(8.dp).background(Color(0xFFD0BCFF), CircleShape))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Systolic (mmHg)", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.width(16.dp))
                        Box(modifier = Modifier.size(8.dp).background(Color(0xFFE8DEF8), CircleShape))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Diastolic (mmHg)", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Box(modifier = Modifier.size(8.dp).background(Color(0xFFD0BCFF), CircleShape))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            if (selectedMetric == "Heart Rate") "Pulse (bpm)" else "Blood Sugar (mg/dL)",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

// ==========================================
// NEARBY HOSPITALS SCREEN
// ==========================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NearbyHospitalsScreen(navController: NavController, viewModel: HealthViewModel) {
    val hospitalsList by viewModel.filteredHospitals.collectAsStateWithLifecycle()
    val searchQuery by viewModel.hospitalSearchQuery.collectAsStateWithLifecycle()
    val categoryFilter by viewModel.hospitalCategoryFilter.collectAsStateWithLifecycle()

    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Nearby Care Facilities", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
        ) {
            // Intro
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Find Verified Facilities",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Contact certified medical centers and hospitals. Verify active 24/7 emergency rooms below.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.outline
                )
            }

            // Search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.hospitalSearchQuery.value = it },
                placeholder = { Text("Search by speciality or hospital name...") },
                leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = "Search Icon") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .testTag("hospital_search"),
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )

            // Category filters horizontal row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf("All", "Emergency", "Cardiology", "Pediatrics").forEach { category ->
                    val selected = categoryFilter == category
                    val containerColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                    val textColor = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .background(containerColor, RoundedCornerShape(16.dp))
                            .clickable { viewModel.hospitalCategoryFilter.value = category }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                            .testTag("filter_${category.lowercase()}")
                    ) {
                        Text(
                            text = category,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = textColor
                        )
                    }
                }
            }

            // Facilities list
            if (hospitalsList.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.SearchOff, contentDescription = "No Results", tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(48.dp))
                        Text("No verified care facilities match your filter.", color = MaterialTheme.colorScheme.outline)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 40.dp)
                ) {
                    items(hospitalsList) { hospital ->
                        HospitalCardItem(
                            hospital = hospital,
                            onCallClick = {
                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${hospital.phone}"))
                                context.startActivity(intent)
                            },
                            onDirectionsClick = {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=${hospital.name}, ${hospital.address}"))
                                context.startActivity(intent)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HospitalCardItem(
    hospital: Hospital,
    onCallClick: () -> Unit,
    onDirectionsClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(4.dp, shape = RoundedCornerShape(20.dp)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = hospital.name,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Icon(
                            imageVector = Icons.Default.Verified,
                            contentDescription = "Verified Clinic",
                            tint = Color(0xFF00875A),
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Text(
                        text = hospital.address,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                Text(
                    text = hospital.distance,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Specialties list chips
            Text(
                text = "Specialities: ${hospital.specialties}",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 16.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(imageVector = Icons.Default.AccessTime, contentDescription = null, tint = Color(0xFF00875A), modifier = Modifier.size(14.dp))
                    Text(text = hospital.openStatus, fontSize = 12.sp, color = Color(0xFF00875A), fontWeight = FontWeight.Bold)
                }

                if (hospital.hasEmergency) {
                    Box(
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.errorContainer, RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(text = "24/7 ER EMERGENCY", fontSize = 10.sp, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Divider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { onCallClick() },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Phone, contentDescription = "Call", modifier = Modifier.size(16.dp))
                        Text("Call Center")
                    }
                }

                Button(
                    onClick = { onDirectionsClick() },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Navigation, contentDescription = "Navigation", modifier = Modifier.size(16.dp))
                        Text("Directions")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MedicineReminderScreen(navController: NavController, viewModel: HealthViewModel) {
    val reminders by viewModel.medicineReminders.collectAsStateWithLifecycle()
    val medName by viewModel.medNameInput.collectAsStateWithLifecycle()
    val medDosage by viewModel.medDosageInput.collectAsStateWithLifecycle()
    val medTime by viewModel.medTimeInput.collectAsStateWithLifecycle()
    val medFrequency by viewModel.medFrequencyInput.collectAsStateWithLifecycle()

    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Medicine Reminders", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (reminders.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                viewModel.clearAllReminders()
                                Toast.makeText(context, "All reminders cleared", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.testTag("clear_reminders_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = "Clear All Reminders",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 40.dp)
        ) {
            // Form Card to Add Medication
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "Add Scheduled Medication",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        OutlinedTextField(
                            value = medName,
                            onValueChange = { viewModel.medNameInput.value = it },
                            label = { Text("Medication Name") },
                            placeholder = { Text("E.g. Metformin, Atorvastatin...") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("med_name_input"),
                            singleLine = true,
                            leadingIcon = {
                                Icon(imageVector = Icons.Default.Healing, contentDescription = null)
                            }
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = medDosage,
                                onValueChange = { viewModel.medDosageInput.value = it },
                                label = { Text("Dosage") },
                                placeholder = { Text("E.g. 500mg, 1 Pill") },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("med_dosage_input"),
                                singleLine = true
                            )

                            OutlinedTextField(
                                value = medTime,
                                onValueChange = { viewModel.medTimeInput.value = it },
                                label = { Text("Scheduled Time") },
                                placeholder = { Text("E.g. 08:00 AM") },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("med_time_input"),
                                singleLine = true,
                                leadingIcon = {
                                    Icon(imageVector = Icons.Default.Schedule, contentDescription = null)
                                }
                            )
                        }

                        // Frequency dropdown simulated choice
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Frequency Pattern", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("Daily", "Weekly", "As needed").forEach { freq ->
                                    val isSelected = medFrequency == freq
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                            )
                                            .border(
                                                BorderStroke(
                                                    1.dp,
                                                    if (isSelected) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                                ),
                                                RoundedCornerShape(12.dp)
                                            )
                                            .clickable { viewModel.medFrequencyInput.value = freq }
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = freq,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                if (medName.isNotBlank()) {
                                    viewModel.addMedicineReminder()
                                    Toast.makeText(context, "Medication added successfully", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "Please enter medication name", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("add_medication_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Save Reminder")
                        }
                    }
                }
            }

            // Reminders List Title
            item {
                Text(
                    text = "Scheduled Dose Log",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (reminders.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MedicalServices,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = "No medication schedules set yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                    }
                }
            } else {
                items(reminders, key = { it.id }) { reminder ->
                    MedicineReminderItem(
                        reminder = reminder,
                        onToggleCompleted = { viewModel.toggleReminderCompletion(reminder) },
                        onDeleteClick = { viewModel.deleteReminder(reminder.id) }
                    )
                }
            }
        }
    }
}

@Composable
fun MedicineReminderItem(
    reminder: MedicineReminder,
    onToggleCompleted: () -> Unit,
    onDeleteClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("reminder_item_${reminder.id}"),
        colors = CardDefaults.cardColors(
            containerColor = if (reminder.isCompletedToday) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)
                             else MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            1.dp,
            if (reminder.isCompletedToday) MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Checkbox for completed today
            Checkbox(
                checked = reminder.isCompletedToday,
                onCheckedChange = { onToggleCompleted() },
                modifier = Modifier.testTag("reminder_checkbox_${reminder.id}")
            )

            // Reminder Details
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = reminder.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (reminder.isCompletedToday) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            else MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (reminder.isCompletedToday) androidx.compose.ui.text.style.TextDecoration.LineThrough
                                     else androidx.compose.ui.text.style.TextDecoration.None
                )
                
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${reminder.time} | ${reminder.dosage}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = reminder.frequency,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }

                    if (reminder.isCompletedToday && reminder.lastTakenTimestamp > 0L) {
                        val takenTimeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(reminder.lastTakenTimestamp))
                        Text(
                            text = "Taken today at $takenTimeStr",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Delete button
            IconButton(
                onClick = { onDeleteClick() },
                modifier = Modifier.testTag("delete_reminder_${reminder.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Delete Reminder",
                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
                )
            }
        }
    }
}
