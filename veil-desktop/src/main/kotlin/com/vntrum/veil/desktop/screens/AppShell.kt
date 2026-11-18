package com.vntrum.veil.desktop.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AltRoute
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.vntrum.veil.desktop.design.SectionLabel
import com.vntrum.veil.desktop.design.SidebarItem
import com.vntrum.veil.desktop.design.VeilColors
import com.vntrum.veil.desktop.design.VeilRadius
import com.vntrum.veil.desktop.design.VeilSpacing

private data class NavItem(val id: String, val label: String, val icon: ImageVector)

private val generalItems = listOf(
    NavItem("Servers", "Servers", Icons.Filled.Dns),
    NavItem("Subscriptions", "Subscriptions", Icons.Filled.Layers),
    NavItem("Per-app", "Per-app settings", Icons.Filled.Apps),
    NavItem("Routing", "Routing Settings", Icons.Filled.AltRoute),
    NavItem("Settings", "Settings", Icons.Filled.Settings),
)

private val moreItems = listOf(
    NavItem("Connections", "Connections", Icons.Filled.Timeline),
    NavItem("Logcat", "Logcat", Icons.Filled.Article),
    NavItem("Backup", "Backup & Restore", Icons.Filled.Restore),
    NavItem("About", "About", Icons.Filled.Info),
    NavItem("KillApp", "Kill App", Icons.AutoMirrored.Filled.Logout),
)

@Composable
fun AppShell(
    selectedSection: String,
    onSelectSection: (String) -> Unit,
    collapsed: Boolean,
    onToggleCollapsed: () -> Unit,
    titleBar: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxSize().background(VeilColors.Window)) {
        titleBar()

        Row(Modifier.fillMaxSize()) {
            Sidebar(
                selected = selectedSection,
                onSelect = onSelectSection,
                collapsed = collapsed,
                onToggleCollapsed = onToggleCollapsed,
            )
            Box(Modifier.weight(1f).fillMaxHeight()) {
                content()
            }
        }
    }
}

@Composable
fun TitleBar(onMinimize: () -> Unit, onMaximize: () -> Unit, onClose: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().height(40.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Filled.Public,
            contentDescription = null,
            modifier = Modifier.size(14.dp),
            tint = VeilColors.Primary,
        )
        Spacer(Modifier.width(8.dp))
        Text("Veil", style = MaterialTheme.typography.labelMedium, color = VeilColors.TextMuted)
        Spacer(Modifier.weight(1f))
        WindowControl(Icons.Filled.Remove, "Minimize", onMinimize)
        WindowControl(Icons.Filled.CropSquare, "Maximize", onMaximize)
        WindowControl(Icons.Filled.Close, "Close", onClose)
    }
}

@Composable
private fun WindowControl(icon: ImageVector, description: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(36.dp, 28.dp)
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = description, modifier = Modifier.size(13.dp), tint = VeilColors.TextMuted)
    }
}

@Composable
private fun Sidebar(
    selected: String,
    onSelect: (String) -> Unit,
    collapsed: Boolean,
    onToggleCollapsed: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(if (collapsed) 80.dp else 272.dp)
            .fillMaxHeight()
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        SidebarHeader(collapsed, onToggleCollapsed)
        Spacer(Modifier.height(12.dp))
        ModeCard(collapsed)
        Spacer(Modifier.height(12.dp))

        if (!collapsed) {
            SectionLabel("General")
        }
        generalItems.forEach { item ->
            SidebarItem(
                icon = item.icon,
                label = item.label,
                active = selected == item.id,
                collapsed = collapsed,
                onClick = { onSelect(item.id) },
            )
            Spacer(Modifier.height(4.dp))
        }

        Spacer(Modifier.height(12.dp))
        if (!collapsed) {
            SectionLabel("More")
        }
        moreItems.forEach { item ->
            SidebarItem(
                icon = item.icon,
                label = item.label,
                active = selected == item.id,
                collapsed = collapsed,
                onClick = { onSelect(item.id) },
            )
            Spacer(Modifier.height(4.dp))
        }

        Spacer(Modifier.weight(1f))
        SidebarFooter(collapsed)
    }
}

@Composable
private fun SidebarHeader(collapsed: Boolean, onToggleCollapsed: () -> Unit) {
    if (collapsed) {
        Box(
            modifier = Modifier.fillMaxWidth().height(48.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(VeilColors.Surface)
                    .clickable(onClick = onToggleCollapsed),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.KeyboardArrowRight, contentDescription = "Expand", tint = VeilColors.Primary)
            }
        }
        return
    }

    Row(
        modifier = Modifier.fillMaxWidth().height(64.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BrandMark(48.dp)
        Spacer(Modifier.width(12.dp))
        Text("Veil", style = MaterialTheme.typography.displaySmall)
        Spacer(Modifier.weight(1f))
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(VeilColors.Surface)
                .clickable(onClick = onToggleCollapsed),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "Collapse", tint = VeilColors.TextMuted)
        }
    }
}

@Composable
private fun BrandMark(size: androidx.compose.ui.unit.Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(size / 3))
            .background(VeilColors.Primary),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Filled.Public,
            contentDescription = null,
            modifier = Modifier.size(size / 2),
            tint = VeilColors.OnPrimary,
        )
    }
}

@Composable
private fun ModeCard(collapsed: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (collapsed) 56.dp else 68.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(VeilColors.Surface)
            .padding(horizontal = if (collapsed) 0.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (collapsed) Arrangement.Center else Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier.size(40.dp).clip(CircleShape).background(VeilColors.Secondary),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.Public, contentDescription = null, modifier = Modifier.size(20.dp), tint = VeilColors.OnSecondary)
        }
        if (!collapsed) {
            Column(Modifier.weight(1f)) {
                Text("Mode", style = MaterialTheme.typography.bodySmall, color = VeilColors.TextMuted)
                Text("Hybrid Mode", style = MaterialTheme.typography.titleMedium)
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = VeilColors.TextMuted)
        }
    }
}

@Composable
private fun SidebarFooter(collapsed: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = if (collapsed) 0.dp else 4.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (collapsed) Arrangement.Center else Arrangement.spacedBy(10.dp),
    ) {
        Icon(Icons.Filled.Computer, contentDescription = null, modifier = Modifier.size(18.dp), tint = VeilColors.TextMuted)
        if (!collapsed) {
            Column {
                Text("Veil Desktop 0.1.0", style = MaterialTheme.typography.bodySmall)
                Text("com.vntrum.veil", style = MaterialTheme.typography.bodySmall, color = VeilColors.TextMuted)
            }
        }
    }
}
