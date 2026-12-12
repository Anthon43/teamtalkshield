package com.anthony.teamtalkshield.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.anthony.teamtalkshield.data.EventEntity
import com.anthony.teamtalkshield.model.LinkState
import com.anthony.teamtalkshield.ui.theme.ShieldOrange
import com.anthony.teamtalkshield.ui.theme.statusColor
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun StatusDot(status: LinkState, size: Int = 12) {
    // Decorative only: the status text next to the dot is spoken instead.
    Box(
        modifier = Modifier
            .clearAndSetSemantics {}
            .size(size.dp)
            .clip(CircleShape)
            .background(statusColor(status))
    )
}

@Composable
fun StatusRow(status: LinkState, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StatusDot(status)
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = statusColor(status)
        )
    }
}

@Composable
fun FlagChip(label: String, color: Color = ShieldOrange) {
    Surface(
        color = color.copy(alpha = 0.18f),
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

private val timeFormat: DateTimeFormatter =
    DateTimeFormatter.ofPattern("HH:mm:ss", Locale.getDefault())

private val dateTimeFormat: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd MMM HH:mm", Locale.getDefault())

fun formatTime(timestamp: Long, withDate: Boolean = false): String {
    val instant = Instant.ofEpochMilli(timestamp)
    val formatter = if (withDate) dateTimeFormat else timeFormat
    return formatter.format(instant.atZone(ZoneId.systemDefault()))
}

@Composable
fun EventRow(event: EventEntity) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp, horizontal = 4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = formatTime(event.timestamp, withDate = true),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.size(8.dp))
            Text(
                text = event.eventType.filterLabel.uppercase(Locale.getDefault()),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (event.isWarning) ShieldOrange else MaterialTheme.colorScheme.primary
            )
            if (event.channelName.isNotEmpty() && event.channelId != 0) {
                Spacer(Modifier.size(8.dp))
                Text(
                    text = event.channelName,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Text(
            text = event.text.ifEmpty { event.eventType.label },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
