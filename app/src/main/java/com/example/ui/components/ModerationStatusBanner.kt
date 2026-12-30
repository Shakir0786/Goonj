package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.firebase.ModerationVerdict
import com.example.ui.theme.GoonjTheme

sealed interface ModerationUiState {
    data object Idle : ModerationUiState
    data object Scanning : ModerationUiState
    data class Blocked(val verdict: ModerationVerdict, val audioDeleted: Boolean) : ModerationUiState
    data class Error(val message: String) : ModerationUiState
}

@Composable
fun ModerationStatusBanner(
    state: ModerationUiState,
    modifier: Modifier = Modifier,
) {
    val c = GoonjTheme.colors
    when (state) {
        ModerationUiState.Idle -> Unit
        ModerationUiState.Scanning -> {
            Row(
                modifier = modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(c.teal.copy(alpha = 0.14f))
                    .border(1.dp, c.teal.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(
                    color = c.teal,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = stringResource(R.string.moderation_scanning_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = c.teal,
                    )
                    Text(
                        text = stringResource(R.string.moderation_scanning_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary,
                    )
                }
            }
        }
        is ModerationUiState.Blocked -> {
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(c.rose.copy(alpha = 0.15f))
                    .border(1.dp, c.rose.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                    .padding(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Block, null, tint = c.rose, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.moderation_blocked_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = c.rose,
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = state.verdict.reasonHi,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textPrimary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = buildString {
                        append("Category: ${state.verdict.category} · Severity: ${state.verdict.severity}")
                        if (state.audioDeleted) append(" · रिकॉर्ड की गई ऑडियो फ़ाइल हटा दी गई")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = c.rose,
                )
            }
        }
        is ModerationUiState.Error -> {
            Row(
                modifier = modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(c.gold.copy(alpha = 0.15f))
                    .border(1.dp, c.gold.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.ErrorOutline, null, tint = c.gold, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "मॉडरेशन जांच पूरी नहीं हो सकी",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = c.gold,
                    )
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textPrimary,
                    )
                }
            }
        }
    }
}
