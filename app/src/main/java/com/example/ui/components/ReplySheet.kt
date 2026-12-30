package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.audio.RecordingState
import com.example.data.VoicePinUiModel
import com.example.map.GeoUtils
import com.example.ui.theme.GoonjTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReplySheet(
    targetPin: VoicePinUiModel,
    recordingState: RecordingState,
    moderationState: ModerationUiState,
    onStartRecord: (useSynthFallback: Boolean) -> Unit,
    onStopRecord: () -> Unit,
    onSubmitReply: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = GoonjTheme.colors
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var noteSummary by remember { mutableStateOf("") }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        onStartRecord(!granted)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = c.surface,
        contentColor = c.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "Reply to Voice Chain",
                style = MaterialTheme.typography.titleLarge,
                color = c.textPrimary,
                modifier = Modifier.align(Alignment.Start),
            )
            Text(
                text = "${targetPin.entity.title} · max 15 seconds",
                style = MaterialTheme.typography.bodyMedium,
                color = c.textSecondary,
                modifier = Modifier.align(Alignment.Start),
            )

            Spacer(modifier = Modifier.height(16.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(c.surfaceElevated)
                    .border(1.dp, c.borderSubtle, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "${GeoUtils.formatDuration(recordingState.elapsedSec)} / 0:15",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (recordingState.isRecording) c.rose else c.teal,
                )
                Spacer(modifier = Modifier.height(10.dp))
                WaveformView(
                    amplitudes = recordingState.liveAmplitudes.ifEmpty { List(18) { 0.16f } },
                    progress = 1f,
                    height = 36.dp,
                    startColor = if (recordingState.isRecording) c.rose else c.orange,
                    endColor = c.teal,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(
                            if (recordingState.isRecording) {
                                Brush.linearGradient(listOf(c.rose, c.orange))
                            } else {
                                Brush.linearGradient(listOf(c.orange, c.teal))
                            }
                        )
                        .testTag("reply_record_button")
                        .clickable {
                            if (recordingState.isRecording) {
                                onStopRecord()
                            } else {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO,
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) onStartRecord(false)
                                else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (recordingState.isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = "Record voice reply",
                        tint = c.onAccent,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = noteSummary,
                onValueChange = { if (it.length <= 90) noteSummary = it },
                label = { Text("Short caption (optional)", color = c.textSecondary) },
                placeholder = { Text("What did you notice at this spot?", color = c.textMuted) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = c.teal,
                    unfocusedBorderColor = c.borderStrong,
                    focusedTextColor = c.textPrimary,
                    unfocusedTextColor = c.textPrimary,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(12.dp))

            ModerationStatusBanner(state = moderationState)

            Spacer(modifier = Modifier.height(14.dp))

            val isScanning = moderationState is ModerationUiState.Scanning
            Button(
                onClick = { onSubmitReply(noteSummary) },
                enabled = !recordingState.isRecording && !isScanning,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("submit_reply_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = c.orange,
                    contentColor = c.onAccent,
                    disabledContainerColor = c.surfaceElevated,
                    disabledContentColor = c.textMuted,
                ),
            ) {
                Text(
                    text = if (isScanning) "स्कैन हो रहा है..." else "Post Reply to Chain",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}
