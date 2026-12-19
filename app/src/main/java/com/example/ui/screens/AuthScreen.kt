package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.firebase.attemptAutoSignIn
import com.example.firebase.onGoogleSignInClicked
import com.example.ui.components.NeonCard
import com.example.ui.components.XecutionMark
import com.example.ui.components.XecutionTagline
import com.example.ui.theme.ExecutionBlue
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceBorder
import com.example.ui.theme.SurfaceLayer1
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Wait until after the first frame commits so WindowManager's SurfaceSyncGroup
    // completes cleanly before Credential Manager IPC runs.
    LaunchedEffect(Unit) {
        withFrameNanos { }
        delay(350L)
        if (FirebaseApp.getApps(context).isNotEmpty()) {
            val credentialManager = CredentialManager.create(context)
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = onAuthSuccess,
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        // Signature XECUTION.ORG diagonal Execution Blue geometric backdrop (0ms vector draw)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            val topLeftSlash = Path().apply {
                moveTo(0f, 0f)
                lineTo(w * 0.42f, 0f)
                lineTo(0f, h * 0.16f)
                close()
            }
            drawPath(topLeftSlash, color = ExecutionBlue.copy(alpha = 0.14f))

            val topLeftAccent = Path().apply {
                moveTo(w * 0.46f, 0f)
                lineTo(w * 0.51f, 0f)
                lineTo(0f, h * 0.195f)
                lineTo(0f, h * 0.175f)
                close()
            }
            drawPath(topLeftAccent, color = ExecutionBlue.copy(alpha = 0.45f))

            val bottomRightSlash = Path().apply {
                moveTo(w, h)
                lineTo(w * 0.52f, h)
                lineTo(w, h * 0.80f)
                close()
            }
            drawPath(bottomRightSlash, color = ExecutionBlue.copy(alpha = 0.12f))
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 500.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Iconic Mediakit X Mark container
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = ObsidianBg,
                    border = BorderStroke(1.2.dp, SurfaceBorder),
                    modifier = Modifier.size(92.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        XecutionMark(
                            modifier = Modifier.size(width = 62.dp, height = 54.dp),
                            slashColor = ExecutionBlue,
                            wingColor = PureWhite
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))

                // Official XECUTION.ORG Wordmark
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = PureWhite, fontWeight = FontWeight.Bold)) {
                            append("XECUTION")
                        }
                        withStyle(SpanStyle(color = ExecutionBlue, fontWeight = FontWeight.Bold)) {
                            append(".ORG")
                        }
                    },
                    style = MaterialTheme.typography.displaySmall.copy(
                        letterSpacing = 3.2.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(10.dp))

                // Official Mediakit Tagline: DREAM • PLAN • BUILD • EXECUTE
                XecutionTagline(
                    stages = listOf("DREAM", "PLAN", "BUILD", "EXECUTE"),
                    accentColor = ExecutionBlue
                )

                Spacer(Modifier.height(16.dp))
                HorizontalDivider(
                    modifier = Modifier.fillMaxWidth(0.75f),
                    color = SurfaceBorder
                )
                Spacer(Modifier.height(14.dp))

                Text(
                    text = "From Vision to Reality. Orchestrate Gemini AI agents, review plans, approve sensitive scopes, and monitor execution in real time.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(18.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CapabilityChip(Icons.Rounded.AutoAwesome, "Gemini Planner", ExecutionBlue)
                    CapabilityChip(Icons.Rounded.Shield, "Approval Gates", NeonEmerald)
                    CapabilityChip(Icons.Rounded.Bolt, "Live Execution", ExecutionBlue)
                    CapabilityChip(Icons.Rounded.CloudDone, "Cloud Sync", PureWhite)
                }

                Spacer(Modifier.height(22.dp))
                NeonCard(
                    borderColor = ExecutionBlue.copy(alpha = 0.35f),
                    backgroundColor = SurfaceLayer1,
                    contentPadding = PaddingValues(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Operator Sign-In",
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Authenticate with Google to sync your agents, pre-flight plans, workflows, and zero-trust audit logs.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    if (errorMessage != null) {
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            color = NeonCrimson.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, NeonCrimson.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = NeonCrimson,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            errorMessage = null
                            isLoading = true
                            val credentialManager = CredentialManager.create(context)
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    errorMessage = msg
                                },
                                scope = scope,
                                onAuthCancelled = {
                                    isLoading = false
                                }
                            )
                        },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ExecutionBlue,
                            contentColor = PureWhite
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("google_sign_in_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = PureWhite,
                                strokeWidth = 2.5.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("Authenticating...", style = MaterialTheme.typography.labelLarge)
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Login,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("Sign in with Google", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text(
                    text = "INNOVATE. EXECUTE. GROW. · XECUTION.ORG",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
                    color = TextMuted,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun CapabilityChip(icon: ImageVector, label: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = SurfaceLayer1,
        border = BorderStroke(1.dp, color.copy(alpha = 0.32f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = PureWhite)
        }
    }
}
