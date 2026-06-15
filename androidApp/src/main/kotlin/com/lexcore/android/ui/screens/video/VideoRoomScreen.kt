package com.lexcore.android.ui.screens.video

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lexcore.android.ui.theme.LexCoreColors

@Composable
fun VideoRoomScreen(roomId: String, onLeave: () -> Unit) {
    var isMuted     by remember { mutableStateOf(false) }
    var isVideoOff  by remember { mutableStateOf(false) }
    var isSpeaker   by remember { mutableStateOf(true) }
    var isRecording by remember { mutableStateOf(false) }
    var showControls by remember { mutableStateOf(true) }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0A0A))
    ) {
        // Video grid placeholder (LiveKit RoomComposable goes here)
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Filled.VideoCall, null, Modifier.size(80.dp), tint = Color.White.copy(0.2f))
                Spacer(Modifier.height(12.dp))
                Text("Connecting to room…", color = Color.White.copy(0.5f),
                    style = MaterialTheme.typography.bodyMedium)
                Text(roomId, color = Color.White.copy(0.3f),
                    style = MaterialTheme.typography.labelSmall)
            }
        }

        // Recording indicator
        AnimatedVisibility(
            visible = isRecording,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 48.dp)
        ) {
            Surface(
                color = LexCoreColors.Error.copy(0.9f),
                shape = RoundedCornerShape(20.dp)
            ) {
                Row(
                    Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(8.dp).background(Color.White, CircleShape))
                    Spacer(Modifier.width(8.dp))
                    Text("Recording", color = Color.White,
                        style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Participant count (top left)
        Surface(
            color = Color.Black.copy(0.6f),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.align(Alignment.TopStart).padding(16.dp)
        ) {
            Row(
                Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.People, null, Modifier.size(14.dp), tint = Color.White)
                Spacer(Modifier.width(4.dp))
                Text("1", color = Color.White, style = MaterialTheme.typography.labelMedium)
            }
        }

        // Control bar
        AnimatedVisibility(
            visible = showControls,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically { it },
            exit  = slideOutVertically { it }
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(0.8f)))
                    )
                    .padding(horizontal = 24.dp, vertical = 32.dp)
                    .navigationBarsPadding()
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Mute
                        VideoControlButton(
                            icon     = if (isMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                            label    = if (isMuted) "Unmute" else "Mute",
                            onClick  = { isMuted = !isMuted },
                            isActive = !isMuted,
                            color    = if (isMuted) LexCoreColors.Error else Color.White
                        )
                        // Video toggle
                        VideoControlButton(
                            icon    = if (isVideoOff) Icons.Filled.VideocamOff else Icons.Filled.Videocam,
                            label   = if (isVideoOff) "Start Video" else "Stop Video",
                            onClick = { isVideoOff = !isVideoOff },
                            isActive = !isVideoOff,
                            color   = if (isVideoOff) LexCoreColors.Error else Color.White
                        )
                        // End call
                        FilledIconButton(
                            onClick = onLeave,
                            modifier = Modifier.size(64.dp),
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = LexCoreColors.Error
                            )
                        ) {
                            Icon(Icons.Filled.CallEnd, "Leave", Modifier.size(28.dp), tint = Color.White)
                        }
                        // Speaker
                        VideoControlButton(
                            icon    = if (isSpeaker) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                            label   = "Speaker",
                            onClick = { isSpeaker = !isSpeaker },
                            isActive = isSpeaker,
                            color   = Color.White
                        )
                        // Record
                        VideoControlButton(
                            icon    = if (isRecording) Icons.Filled.StopCircle else Icons.Filled.FiberManualRecord,
                            label   = if (isRecording) "Stop Rec" else "Record",
                            onClick = { isRecording = !isRecording },
                            isActive = isRecording,
                            color   = if (isRecording) LexCoreColors.Error else Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    isActive: Boolean,
    color: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            color  = if (isActive) Color.White.copy(0.15f) else Color.White.copy(0.08f),
            shape  = CircleShape,
            modifier = Modifier.size(52.dp)
        ) {
            IconButton(onClick = onClick) {
                Icon(icon, label, Modifier.size(24.dp), tint = color)
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(label, color = Color.White.copy(0.7f), style = MaterialTheme.typography.labelSmall)
    }
}
