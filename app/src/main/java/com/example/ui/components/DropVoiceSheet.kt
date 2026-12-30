package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.audio.RecordingState
import com.example.data.ExpiryOption
import com.example.data.PinCategory
import com.example.map.GeoUtils
import com.example.ui.theme.GoonjTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DropVoiceSheet(
    recordingState: RecordingState,
    moderationState: ModerationUiState,
    neighborhood: String,
    onStartRecord: (useSynthFallback: Boolean) -> Unit,
    onStopRecord: () -> Unit,
    onDropHere: (
        title: String,
        category: PinCategory,
        expiry: ExpiryOption,
        friendPin: String?,
        couponCode: String?,
        couponDescription: String?,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = GoonjTheme.colors
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(PinCategory.STORY) }
    var expiry by remember { mutableStateOf(ExpiryOption.HOURS_24) }
    var lockForFriend by remember { mutableStateOf(false) }
    var friendPin by remember { mutableStateOf("") }
    var couponCode by remember { mutableStateOf("GOONJ15") }
    var couponDesc by remember { mutableStateOf("15% Off Next Order") }
    var micDeniedNotice by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micDeniedNotice = false
            onStartRecord(false)
        } else {
            micDeniedNotice = true
            onStartRecord(true)
        }
    }

    fun triggerRecordToggle() {
        if (recordingState.isRecording) {
            onStopRecord()
        } else {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO,
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                micDeniedNotice = false
                onStartRecord(false)
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    val hasRecorded = !recordingState.isRecording && recordingState.elapsedSec > 0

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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(
                text = stringResource(R.string.drop_sheet_title),
                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 22.sp),
                color = c.textPrimary,
            )
            Text(
                text = "Locked to your spot in $neighborhood · 20m unlock radius",
                style = MaterialTheme.typography.bodyMedium,
                color = c.textSecondary,
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Recorder Deck
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(c.surfaceElevated)
                    .border(
                        width = 1.dp,
                        color = if (recordingState.isRecording) c.rose.copy(alpha = 0.7f) else c.borderSubtle,
                        shape = RoundedCornerShape(20.dp),
                    )
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "${GeoUtils.formatDuration(recordingState.elapsedSec)} / ${GeoUtils.formatDuration(recordingState.maxSec)}",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = MaterialTheme.typography.labelMedium.fontFamily,
                        letterSpacing = 1.sp,
                    ),
                    color = if (recordingState.isRecording) c.rose else c.teal,
                )

                Spacer(modifier = Modifier.height(10.dp))

                WaveformView(
                    amplitudes = recordingState.liveAmplitudes.ifEmpty { List(24) { 0.16f } },
                    progress = if (recordingState.isRecording || hasRecorded) 1f else 0f,
                    height = 42.dp,
                    startColor = if (recordingState.isRecording) c.rose else c.orange,
                    endColor = c.teal,
                )

                Spacer(modifier = Modifier.height(14.dp))

                Box(
                    modifier = Modifier
                        .size(66.dp)
                        .clip(CircleShape)
                        .background(
                            if (recordingState.isRecording) {
                                Brush.linearGradient(listOf(c.rose, c.orange))
                            } else {
                                Brush.linearGradient(listOf(c.orange, c.teal))
                            }
                        )
                        .testTag("record_voice_button")
                        .clickable { triggerRecordToggle() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (recordingState.isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = stringResource(R.string.cd_record_voice),
                        tint = c.onAccent,
                        modifier = Modifier.size(30.dp),
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = when {
                        recordingState.isRecording -> "Recording live... tap stop when done"
                        hasRecorded -> "Captured ${recordingState.elapsedSec}s! Tap mic to re-record."
                        else -> "Tap mic to record up to 30 seconds"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.textSecondary,
                )

                if (micDeniedNotice || recordingState.errorMessage != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = recordingState.errorMessage ?: "Mic denied — recording with Studio Synth Mode",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.gold,
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 48) title = it },
                label = { Text("Title", color = c.textSecondary) },
                placeholder = { Text("e.g., Sunset acoustic jam here", color = c.textMuted) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = c.teal,
                    unfocusedBorderColor = c.borderStrong,
                    focusedTextColor = c.textPrimary,
                    unfocusedTextColor = c.textPrimary,
                    cursorColor = c.teal,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("drop_title_input"),
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text("Category", style = MaterialTheme.typography.labelLarge, color = c.textSecondary)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PinCategory.entries.forEach { cat ->
                    val selected = cat == category
                    val catColor = cat.themeColor(c)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) catColor.copy(alpha = 0.18f) else c.surfaceElevated)
                            .border(
                                1.dp,
                                if (selected) catColor else c.borderSubtle,
                                RoundedCornerShape(50),
                            )
                            .clickable { category = cat }
                            .padding(horizontal = 14.dp, vertical = 9.dp)
                            .testTag("drop_category_${cat.name.lowercase()}"),
                    ) {
                        Text(
                            text = cat.displayName,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) catColor else c.textSecondary,
                        )
                    }
                }
            }

            if (category == PinCategory.HIDDEN_OFFER) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = couponCode,
                        onValueChange = { if (it.length <= 12) couponCode = it.uppercase() },
                        label = { Text("Coupon Code", color = c.gold) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = c.gold,
                            unfocusedBorderColor = c.borderStrong,
                            focusedTextColor = c.textPrimary,
                            unfocusedTextColor = c.textPrimary,
                        ),
                        modifier = Modifier.weight(0.45f),
                    )
                    OutlinedTextField(
                        value = couponDesc,
                        onValueChange = { if (it.length <= 36) couponDesc = it },
                        label = { Text("Offer Perk", color = c.gold) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = c.gold,
                            unfocusedBorderColor = c.borderStrong,
                            focusedTextColor = c.textPrimary,
                            unfocusedTextColor = c.textPrimary,
                        ),
                        modifier = Modifier.weight(0.55f),
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text("Expires In", style = MaterialTheme.typography.labelLarge, color = c.textSecondary)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ExpiryOption.entries.forEach { opt ->
                    val selected = opt == expiry
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) c.teal.copy(alpha = 0.16f) else c.surfaceElevated)
                            .border(1.dp, if (selected) c.teal else c.borderSubtle, RoundedCornerShape(12.dp))
                            .clickable { expiry = opt }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = opt.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (selected) c.teal else c.textSecondary,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(c.surfaceElevated)
                    .border(1.dp, c.borderSubtle, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.Lock, null, tint = c.cyan, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("Lock for Specific Friend", style = MaterialTheme.typography.titleSmall, color = c.textPrimary)
                        Text("Require a secret 4-digit PIN to listen", style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                    }
                }
                Switch(
                    checked = lockForFriend,
                    onCheckedChange = { lockForFriend = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = c.onAccent,
                        checkedTrackColor = c.cyan,
                    ),
                )
            }

            if (lockForFriend) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = friendPin,
                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) friendPin = it },
                    label = { Text("Secret 4-digit PIN", color = c.cyan) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = c.cyan,
                        unfocusedBorderColor = c.borderStrong,
                        focusedTextColor = c.textPrimary,
                        unfocusedTextColor = c.textPrimary,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            ModerationStatusBanner(state = moderationState)

            Spacer(modifier = Modifier.height(14.dp))

            val isScanning = moderationState is ModerationUiState.Scanning
            val pinValid = !lockForFriend || friendPin.length == 4
            Button(
                onClick = {
                    if (recordingState.isRecording) onStopRecord()
                    onDropHere(
                        title,
                        category,
                        expiry,
                        if (lockForFriend) friendPin else null,
                        if (category == PinCategory.HIDDEN_OFFER) couponCode else null,
                        if (category == PinCategory.HIDDEN_OFFER) couponDesc else null,
                    )
                },
                enabled = pinValid && !recordingState.isRecording && !isScanning,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("drop_here_submit_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = c.teal,
                    contentColor = c.onAccent,
                    disabledContainerColor = c.surfaceElevated,
                    disabledContentColor = c.textMuted,
                ),
            ) {
                Text(
                    text = when {
                        isScanning -> "स्कैन हो रहा है..."
                        hasRecorded -> "Drop Here (${recordingState.elapsedSec}s)"
                        else -> "Drop Here"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}
