package com.vntrum.veil.desktop.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.vntrum.veil.desktop.CtlStatus
import com.vntrum.veil.desktop.demo.DemoConnection
import com.vntrum.veil.desktop.demo.DemoRates
import com.vntrum.veil.desktop.demo.DemoServer
import com.vntrum.veil.desktop.demo.demoServers
import com.vntrum.veil.desktop.design.ActionPill
import com.vntrum.veil.desktop.design.CountryBadge
import com.vntrum.veil.desktop.design.FilterPill
import com.vntrum.veil.desktop.design.LatencyPill
import com.vntrum.veil.desktop.design.MetaRow
import com.vntrum.veil.desktop.design.PrimaryPill
import com.vntrum.veil.desktop.design.SecondaryPill
import com.vntrum.veil.desktop.design.VeilCard
import com.vntrum.veil.desktop.design.VeilColors
import com.vntrum.veil.desktop.design.VeilRadius
import com.vntrum.veil.desktop.design.VeilSpacing
import com.vntrum.veil.desktop.design.VeilSwitch
import kotlin.math.sin

@Composable
fun MainScreen(
    status: CtlStatus?,
    error: String,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onReload: () -> Unit,
) {
    val running = status?.running == true
    var selectedFilter by remember { mutableStateOf("vntrum ·~connect") }
    var selectedServer by remember { mutableStateOf(1) }
    var killSwitch by remember { mutableStateOf(true) }

    Column(Modifier.fillMaxSize().padding(VeilSpacing.xl)) {
        Row(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(VeilSpacing.xl),
        ) {
            Column(Modifier.weight(1f).fillMaxHeight()) {
                PageHeader()
                Spacer(Modifier.height(14.dp))
                FilterRow(selectedFilter) { selectedFilter = it }
                Spacer(Modifier.height(12.dp))
                ActionRow()
                Spacer(Modifier.height(12.dp))
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    itemsIndexed(demoServers) { index, server ->
                        ServerRow(server, selected = index == selectedServer) { selectedServer = index }
                    }
                }

                if (error.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(error, style = MaterialTheme.typography.bodySmall, color = VeilColors.OnError)
                }

                Spacer(Modifier.height(VeilSpacing.l))
                ConnectionBar(
                    running = running,
                    server = demoServers[selectedServer.coerceIn(demoServers.indices)],
                    status = status,
                    onStart = onStart,
                    onStop = onStop,
                    onReload = onReload,
                )
            }

            RightPanel(
                server = demoServers[selectedServer.coerceIn(demoServers.indices)],
                connection = DemoConnection(),
                killSwitch = killSwitch,
                onKillSwitch = { killSwitch = it },
            )
        }

    }
}

@Composable
private fun PageHeader() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text("Veil", style = MaterialTheme.typography.displaySmall)
            Text(
                "vntrum ~connect · 7",
                style = MaterialTheme.typography.bodyMedium,
                color = VeilColors.TextMuted,
            )
        }
        SearchField()
        RoundIconButton(Icons.Filled.Add, primary = true)
        Spacer(Modifier.width(2.dp))
        RoundIconButton(Icons.Filled.MoreVert, primary = false)
    }
}

@Composable
private fun SearchField() {
    Surface(color = VeilColors.Surface, shape = RoundedCornerShape(VeilRadius.pill)) {
        Row(
            modifier = Modifier.width(240.dp).height(44.dp).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(16.dp), tint = VeilColors.TextMuted)
            Text("Search", style = MaterialTheme.typography.bodyLarge, color = VeilColors.TextMuted, modifier = Modifier.weight(1f))
            Surface(color = VeilColors.SurfaceHigh, shape = RoundedCornerShape(8.dp)) {
                Text(
                    "Ctrl K",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = VeilColors.TextMuted,
                )
            }
        }
    }
}

@Composable
private fun RoundIconButton(icon: ImageVector, primary: Boolean) {
    Box(
        modifier = Modifier
            .size(if (primary) 48.dp else 40.dp)
            .clip(CircleShape)
            .background(if (primary) VeilColors.Primary else VeilColors.SurfaceHigh)
            .clickable { },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = null,
            modifier = Modifier.size(if (primary) 22.dp else 18.dp),
            tint = if (primary) VeilColors.OnPrimary else VeilColors.TextMuted,
        )
    }
}

@Composable
private fun FilterRow(selected: String, onSelect: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterPill("All", 46, selected == "All") { onSelect("All") }
        FilterPill("local", 9, selected == "local") { onSelect("local") }
        FilterPill("vntrum ·~connect", 7, selected == "vntrum ·~connect") { onSelect("vntrum ·~connect") }
        FilterPill("Akonit VPN", 12, selected == "Akonit VPN") { onSelect("Akonit VPN") }
    }
}

@Composable
private fun ActionRow() {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        ActionPill("Test all", Icons.Filled.Bolt, {}, Modifier.weight(1f))
        ActionPill("Sort", Icons.Filled.Sort, {}, Modifier.weight(1f))
        ActionPill("Update", Icons.Filled.Refresh, {}, Modifier.weight(1f))
    }
}

@Composable
private fun ServerRow(server: DemoServer, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .clip(RoundedCornerShape(VeilRadius.card))
            .background(if (selected) VeilColors.SurfaceHigh else VeilColors.Surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CountryBadge(server.code)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(server.name, style = MaterialTheme.typography.titleMedium)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (server.live) {
                    Box(Modifier.size(4.dp).background(VeilColors.Success, CircleShape))
                }
                Text(server.protocol, style = MaterialTheme.typography.bodyMedium, color = VeilColors.TextMuted)
            }
        }
        LatencyPill(server.latencyMs)
        Spacer(Modifier.width(10.dp))
        Icon(
            Icons.Filled.DragIndicator,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = VeilColors.TextMuted,
        )
    }
}

@Composable
private fun RightPanel(
    server: DemoServer,
    connection: DemoConnection,
    killSwitch: Boolean,
    onKillSwitch: (Boolean) -> Unit,
) {
    Column(
        modifier = Modifier.width(390.dp).fillMaxHeight(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SelectedServerCard(server)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Edit", "Test", "Share QR").forEach { label ->
                SecondaryPill(label, {}, Modifier.weight(1f).height(40.dp))
            }
        }

        ConnectionCard(connection)
        SpeedCard()
        KillSwitchCard(killSwitch, onKillSwitch)
    }
}

@Composable
private fun SelectedServerCard(server: DemoServer) {
    VeilCard(color = VeilColors.SurfaceHigh) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CountryBadge(server.code, 48.dp)
            Column(Modifier.weight(1f)) {
                Text(server.name, style = MaterialTheme.typography.headlineSmall)
                Text(server.protocol, style = MaterialTheme.typography.bodyMedium, color = VeilColors.TextMuted)
            }
            LatencyPill(server.latencyMs)
        }
    }
}

@Composable
private fun ConnectionCard(connection: DemoConnection) {
    VeilCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Connection", style = MaterialTheme.typography.titleLarge)
            Surface(color = VeilColors.Secondary, shape = RoundedCornerShape(VeilRadius.pill)) {
                Text(
                    "Protected",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = VeilColors.OnSecondary,
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        MetaRow("IP", connection.ip)
        Spacer(Modifier.height(10.dp))
        MetaRow("City", connection.city)
        Spacer(Modifier.height(10.dp))
        MetaRow("Provider · ASN", connection.provider)
        Spacer(Modifier.height(10.dp))
        MetaRow("Mode", connection.mode)
        Spacer(Modifier.height(10.dp))
        MetaRow("DNS", connection.dns)
    }
}

@Composable
private fun SpeedCard() {
    VeilCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Speed · 5 min", style = MaterialTheme.typography.titleLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Legend("down", VeilColors.Primary)
                Legend("up", VeilColors.Secondary)
            }
        }
        Spacer(Modifier.height(12.dp))
        SpeedChart(Modifier.fillMaxWidth().height(92.dp))
    }
}

@Composable
private fun Legend(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(Modifier.size(6.dp).background(color, CircleShape))
        Text(label, style = MaterialTheme.typography.bodySmall, color = VeilColors.TextMuted)
    }
}

@Composable
private fun SpeedChart(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val stroke = 2.dp.toPx()
        fun line(points: List<Float>, color: Color) {
            if (points.size < 2) return
            val path = Path()
            points.forEachIndexed { index, value ->
                val x = size.width * index / (points.size - 1)
                val y = size.height * (1f - value)
                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, color, style = Stroke(width = stroke, cap = StrokeCap.Round))
        }
        drawLine(
            VeilColors.Outline.copy(alpha = 0.35f),
            Offset(0f, size.height * 0.5f),
            Offset(size.width, size.height * 0.5f),
            strokeWidth = 1f,
        )
        val samples = 64
        val down = (0..samples).map { i ->
            val x = i.toFloat() / samples
            0.52f + 0.20f * sin(x * 9.4f) + 0.10f * sin(x * 21.7f) + 0.05f * sin(x * 3.1f)
        }
        val up = (0..samples).map { i ->
            val x = i.toFloat() / samples
            0.22f + 0.035f * sin(x * 7.3f) + 0.02f * sin(x * 17.0f)
        }
        line(down, VeilColors.Primary)
        line(up, VeilColors.Secondary)
    }
}

@Composable
private fun KillSwitchCard(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    VeilCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text("Kill switch", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Block traffic if the tunnel drops",
                    style = MaterialTheme.typography.bodySmall,
                    color = VeilColors.TextMuted,
                )
            }
            VeilSwitch(checked, onCheckedChange)
        }
    }
}

@Composable
private fun ConnectionBar(
    running: Boolean,
    server: DemoServer,
    status: CtlStatus?,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onReload: () -> Unit,
) {
    val rates = DemoRates()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(88.dp)
            .clip(RoundedCornerShape(VeilRadius.bar))
            .background(VeilColors.SurfaceHigh)
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                if (running) "Connected, tap to check" else "Disconnected",
                style = MaterialTheme.typography.titleLarge,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CountryBadge(server.code, 18.dp)
                Text(server.name, style = MaterialTheme.typography.bodyMedium, color = VeilColors.TextMuted)
            }
            Spacer(Modifier.height(2.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("↓ ${rates.down}", style = MaterialTheme.typography.bodyMedium, color = VeilColors.TextMuted)
                Text("↑ ${rates.up}", style = MaterialTheme.typography.bodyMedium, color = VeilColors.TextMuted)
            }
        }

        if (running) {
            Text(
                formatUptime(status?.uptime ?: 0),
                style = MaterialTheme.typography.bodySmall,
                color = VeilColors.TextMuted,
            )
            Spacer(Modifier.width(16.dp))
            CircleAction(Icons.Filled.PowerSettingsNew, VeilColors.Secondary, VeilColors.OnSecondary, onReload)
            Spacer(Modifier.width(8.dp))
            CircleAction(Icons.Filled.Stop, VeilColors.Primary, VeilColors.OnPrimary, onStop)
        } else {
            PrimaryPill("Start", onStart, icon = Icons.Filled.PlayArrow)
        }
    }
}

@Composable
private fun CircleAction(
    icon: ImageVector,
    background: Color,
    foreground: Color,
    onClick: () -> Unit,
    size: Dp = 64.dp,
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(background)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(26.dp), tint = foreground)
    }
}

private fun formatUptime(seconds: Long): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return "%d:%02d:%02d".format(h, m, s)
}
