package com.vntrum.veil.desktop.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.TooltipArea
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun VeilCard(
    modifier: Modifier = Modifier,
    color: Color = VeilColors.Surface,
    radius: Dp = VeilRadius.card,
    padding: Dp = VeilSpacing.l,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(radius))
            .background(color)
            .padding(padding),
        content = content,
    )
}

@Composable
fun PrimaryPill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    Surface(
        modifier = modifier,
        color = if (enabled) VeilColors.Primary else VeilColors.SurfaceActive,
        shape = RoundedCornerShape(VeilRadius.pill),
        onClick = onClick,
        enabled = enabled,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = VeilColors.OnPrimary)
            }
            Text(
                text,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) VeilColors.OnPrimary else VeilColors.TextMuted,
            )
        }
    }
}

@Composable
fun SecondaryPill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Surface(
        modifier = modifier,
        color = VeilColors.SurfaceHigh,
        shape = RoundedCornerShape(VeilRadius.pill),
        onClick = onClick,
        enabled = enabled,
    ) {
        Box(Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
            Text(
                text,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) VeilColors.Text else VeilColors.TextMuted,
            )
        }
    }
}

@Composable
fun ActionPill(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(40.dp),
        shape = RoundedCornerShape(VeilRadius.pill),
        border = BorderStroke(1.dp, VeilColors.Outline),
        colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
            contentColor = VeilColors.Text,
            containerColor = Color.Transparent,
        ),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun FilterPill(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        color = if (selected) VeilColors.Primary else VeilColors.Surface,
        shape = RoundedCornerShape(VeilRadius.pill),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) VeilColors.OnPrimary else VeilColors.Text,
            )
            Text(
                count.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) VeilColors.OnPrimary.copy(alpha = 0.7f) else VeilColors.TextMuted,
            )
        }
    }
}

/** Latency pill: fast is lilac, slow is red, unknown is neutral. */
@Composable
fun LatencyPill(latencyMs: Int?) {
    val background: Color
    val foreground: Color
    val text: String
    when {
        latencyMs == null -> {
            background = VeilColors.SurfaceHigh
            foreground = VeilColors.TextMuted
            text = "N/A"
        }
        latencyMs <= 400 -> {
            background = VeilColors.Secondary
            foreground = VeilColors.OnSecondary
            text = "${latencyMs}ms"
        }
        else -> {
            background = VeilColors.Error
            foreground = VeilColors.OnError
            text = "${latencyMs}ms"
        }
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(VeilRadius.pill))
            .background(background)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(4.dp).background(foreground, CircleShape))
        Text(text, style = MaterialTheme.typography.labelMedium, color = foreground)
    }
}

@Composable
fun CountryBadge(code: String, size: Dp = 44.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(VeilColors.SurfaceHigh),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            code,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = if (size < 24.dp) 9.sp else 14.sp),
            fontWeight = FontWeight.SemiBold,
            color = VeilColors.Text,
        )
    }
}

@Composable
fun VeilSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = VeilColors.OnPrimary,
            checkedTrackColor = VeilColors.Primary,
            checkedBorderColor = VeilColors.Primary,
            uncheckedThumbColor = VeilColors.TextMuted,
            uncheckedTrackColor = VeilColors.SurfaceActive,
            uncheckedBorderColor = VeilColors.Outline,
        ),
    )
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        style = MaterialTheme.typography.labelLarge,
        color = VeilColors.TextMuted,
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SidebarItem(
    icon: ImageVector,
    label: String,
    active: Boolean,
    collapsed: Boolean,
    onClick: () -> Unit,
) {
    val item = @Composable {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(VeilRadius.item))
                .background(if (active) VeilColors.SurfaceActive else Color.Transparent)
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (collapsed) Arrangement.Center else Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                icon,
                contentDescription = label,
                modifier = Modifier.size(20.dp),
                tint = if (active) VeilColors.Text else VeilColors.Text.copy(alpha = 0.85f),
            )
            if (!collapsed) {
                Text(label, style = MaterialTheme.typography.titleMedium)
            }
        }
    }

    if (collapsed) {
        TooltipArea(
            tooltip = {
                Surface(
                    color = VeilColors.SurfaceHigh,
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(
                        label,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            },
            delayMillis = 400,
        ) {
            item()
        }
    } else {
        item()
    }
}

@Composable
fun MetaRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = VeilColors.TextMuted)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = VeilColors.Text)
    }
}
