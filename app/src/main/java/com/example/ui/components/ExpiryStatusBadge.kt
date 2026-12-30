package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ExpiryBucket
import com.example.ui.theme.LocalStatusColors
import com.example.util.ExpiryStatusInfo
import kotlin.math.abs

/**
 * Displays non-overlapping expiry buckets using colour, icon, and text together —
 * never relying on colour alone.
 */
@Composable
fun ExpiryStatusBadge(
    info: ExpiryStatusInfo?,
    modifier: Modifier = Modifier,
    showRelativeDays: Boolean = true,
) {
    val statusColors = LocalStatusColors.current

    val (bgColor, fgColor, icon, label, detail) = when (info?.bucket) {
        ExpiryBucket.EXPIRED -> StatusVisual(
            bg = statusColors.expiredBg,
            fg = statusColors.expiredFg,
            icon = Icons.Rounded.Error,
            label = stringResource(R.string.status_expired),
            detail = if (showRelativeDays) {
                stringResource(R.string.status_days_ago_format, abs(info.daysDiff).coerceAtLeast(1))
            } else null,
        )

        ExpiryBucket.EXPIRING_7_DAYS -> StatusVisual(
            bg = statusColors.soonBg,
            fg = statusColors.soonFg,
            icon = Icons.Rounded.Schedule,
            label = stringResource(R.string.status_expiring_soon),
            detail = if (showRelativeDays) {
                when (info.daysDiff) {
                    0 -> stringResource(R.string.status_today)
                    1 -> stringResource(R.string.status_tomorrow)
                    else -> stringResource(R.string.status_in_days_format, info.daysDiff)
                }
            } else null,
        )

        ExpiryBucket.EXPIRING_30_DAYS -> StatusVisual(
            bg = statusColors.infoBg,
            fg = statusColors.infoFg,
            icon = Icons.Rounded.CalendarMonth,
            label = stringResource(R.string.status_within_30_days),
            detail = if (showRelativeDays) {
                stringResource(R.string.status_in_days_format, info.daysDiff)
            } else null,
        )

        ExpiryBucket.HEALTHY -> StatusVisual(
            bg = statusColors.safeBg,
            fg = statusColors.safeFg,
            icon = Icons.Rounded.CheckCircle,
            label = stringResource(R.string.status_safe),
            detail = if (showRelativeDays) {
                stringResource(R.string.status_in_days_format, info.daysDiff)
            } else null,
        )

        null -> StatusVisual(
            bg = MaterialTheme.colorScheme.surfaceVariant,
            fg = MaterialTheme.colorScheme.onSurfaceVariant,
            icon = Icons.Rounded.Schedule,
            label = stringResource(R.string.status_no_batches),
            detail = null,
        )
    }

    val fullText = if (detail != null) "$label · $detail" else label

    Row(
        modifier = modifier
            .background(color = bgColor, shape = RoundedCornerShape(999.dp))
            .border(
                width = 1.dp,
                color = fgColor.copy(alpha = 0.25f),
                shape = RoundedCornerShape(999.dp),
            )
            .padding(horizontal = 10.dp, vertical = 5.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = fullText
            },
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = fgColor,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = fullText,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = fgColor,
        )
    }
}

private data class StatusVisual(
    val bg: Color,
    val fg: Color,
    val icon: ImageVector,
    val label: String,
    val detail: String?,
)
