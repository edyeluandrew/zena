package com.example.zena.ui.main

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.zena.data.model.ConversationState
import com.example.zena.ui.components.WaveformButton
import com.example.zena.ui.theme.ZenaActionGreen
import com.example.zena.ui.theme.ZenaBackground
import com.example.zena.ui.theme.ZenaDanger
import com.example.zena.ui.theme.ZenaMuted
import com.example.zena.ui.theme.ZenaSurface
import com.example.zena.ui.theme.ZenaText
import com.example.zena.ui.theme.ZenaVoiceBlue

@Composable
fun MainScreen(
    viewModel: MainViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // ── Permission handling ──
    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        hasMicPermission = permissions[Manifest.permission.RECORD_AUDIO] == true
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ZenaBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp)
                .padding(top = 60.dp, bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ── Title ──
            Text(
                text = "ZENA",
                fontSize = 42.sp,
                fontWeight = FontWeight.Black,
                color = ZenaVoiceBlue,
                letterSpacing = 8.sp,
                modifier = Modifier.shadow(
                    elevation = 20.dp,
                    ambientColor = ZenaVoiceBlue.copy(alpha = 0.3f),
                    spotColor = ZenaVoiceBlue.copy(alpha = 0.3f)
                )
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Your phone. Your language.",
                style = MaterialTheme.typography.labelSmall,
                color = ZenaMuted,
                letterSpacing = 2.sp
            )

            Spacer(modifier = Modifier.weight(0.3f))

            // ── Live transcript (shows what Zena hears in real-time) ──
            AnimatedVisibility(
                visible = uiState.partialTranscript.isNotEmpty() &&
                    (uiState.conversationState == ConversationState.LISTENING ||
                     uiState.conversationState == ConversationState.PROCESSING ||
                     uiState.conversationState == ConversationState.AWAITING_INFO),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = ZenaVoiceBlue.copy(alpha = 0.08f)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "\"${uiState.partialTranscript}\"",
                        color = ZenaVoiceBlue,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    )
                }
            }

            // ── Follow-up question (shows above button during AWAITING_INFO) ──
            AnimatedVisibility(
                visible = uiState.followUpQuestion.isNotEmpty() &&
                    (uiState.conversationState == ConversationState.AWAITING_INFO ||
                     uiState.conversationState == ConversationState.SPEAKING),
                enter = fadeIn() + slideInVertically { -it / 2 },
                exit = fadeOut() + slideOutVertically { -it / 2 }
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = ZenaVoiceBlue.copy(alpha = 0.10f)
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = uiState.followUpQuestion,
                        color = ZenaVoiceBlue,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    )
                }
            }

            // ── Confirmation prompt (shows above button when CONFIRMING) ──
            AnimatedVisibility(
                visible = uiState.conversationState == ConversationState.CONFIRMING,
                enter = fadeIn() + slideInVertically { -it / 2 },
                exit = fadeOut() + slideOutVertically { -it / 2 }
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = ZenaActionGreen.copy(alpha = 0.12f)
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = uiState.confirmationPrompt,
                        color = ZenaActionGreen,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    )
                }
            }

            // ── Waveform Button ──
            WaveformButton(
                conversationState = uiState.conversationState,
                onPress = {
                    if (hasMicPermission) {
                        viewModel.onMicPressed()
                    } else {
                        // Request permissions on first tap
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.RECORD_AUDIO,
                                Manifest.permission.CALL_PHONE,
                                Manifest.permission.SEND_SMS,
                                Manifest.permission.READ_CONTACTS
                            )
                        )
                    }
                },
                onRelease = {
                    if (hasMicPermission) {
                        viewModel.onMicReleased()
                    }
                }
            )

            Spacer(modifier = Modifier.height(24.dp))

            // ── Status text ──
            Text(
                text = if (!hasMicPermission) "Tap to grant microphone access"
                       else uiState.statusMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = when {
                    !hasMicPermission -> ZenaVoiceBlue
                    uiState.conversationState == ConversationState.LISTENING -> ZenaVoiceBlue
                    uiState.conversationState == ConversationState.AWAITING_INFO -> ZenaVoiceBlue
                    uiState.conversationState == ConversationState.PROCESSING -> ZenaVoiceBlue.copy(alpha = 0.7f)
                    uiState.conversationState == ConversationState.CONFIRMING -> ZenaActionGreen
                    uiState.conversationState == ConversationState.EXECUTING -> ZenaActionGreen
                    uiState.conversationState == ConversationState.ERROR -> ZenaDanger
                    else -> ZenaMuted
                },
                textAlign = TextAlign.Center
            )

            // ── Confirm / Cancel buttons ──
            AnimatedVisibility(
                visible = uiState.conversationState == ConversationState.CONFIRMING,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 20.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Button(
                        onClick = { viewModel.onConfirm() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ZenaActionGreen
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.width(140.dp)
                    ) {
                        Text(
                            text = "Confirm \u2713",
                            color = ZenaBackground,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    OutlinedButton(
                        onClick = { viewModel.onCancel() },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = ZenaDanger
                        ),
                        modifier = Modifier.width(140.dp)
                    ) {
                        Text(
                            text = "Cancel \u2717",
                            color = ZenaDanger,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(0.5f))

            // ── Last response card ──
            AnimatedVisibility(
                visible = uiState.lastResponse.isNotEmpty(),
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut()
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = ZenaSurface
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = "Zena:",
                            style = MaterialTheme.typography.labelSmall,
                            color = ZenaMuted
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = uiState.lastResponse,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ZenaText
                        )
                    }
                }
            }

            // ── Error display ──
            uiState.error?.let { errorMsg ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = errorMsg,
                    style = MaterialTheme.typography.labelSmall,
                    color = ZenaDanger.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
