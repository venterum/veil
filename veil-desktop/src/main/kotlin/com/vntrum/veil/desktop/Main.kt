package com.vntrum.veil.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.awt.FileDialog
import java.awt.Frame
import java.nio.file.Path

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "Veil",
        state = rememberWindowState(width = 760.dp, height = 520.dp),
    ) {
        MaterialTheme {
            App()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App() {
    val scope = rememberCoroutineScope()
    var socket by remember { mutableStateOf(DaemonClient.defaultSocketPath()) }
    var configPath by remember { mutableStateOf("") }
    var status by remember { mutableStateOf<CtlStatus?>(null) }
    var error by remember { mutableStateOf("") }

    fun apply(response: CtlResponse) {
        if (response.ok) {
            status = response.status
            error = ""
        } else {
            error = response.error
        }
    }

    fun refresh() {
        scope.launch {
            try {
                apply(withContext(Dispatchers.IO) { DaemonClient.request(socket, "status") })
            } catch (t: Throwable) {
                status = null
                error = t.message ?: t.javaClass.simpleName
            }
        }
    }

    fun run(cmd: String, config: String? = null) {
        scope.launch {
            try {
                apply(withContext(Dispatchers.IO) { DaemonClient.request(socket, cmd, config) })
            } catch (t: Throwable) {
                error = t.message ?: t.javaClass.simpleName
            }
        }
    }

    LaunchedEffect(socket) {
        while (isActive) {
            refresh()
            delay(2_000)
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("Veil") }) }) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(24.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            StatusCard(status)

            OutlinedTextField(
                value = socket,
                onValueChange = { socket = it },
                label = { Text("Daemon socket") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = configPath,
                    onValueChange = { configPath = it },
                    label = { Text("Config JSON") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedButton(onClick = { chooseJsonFile()?.let { configPath = it } }) {
                    Text("Browse…")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { run("start", configPath) },
                    enabled = configPath.isNotBlank() && status?.running != true,
                ) {
                    Text("Start")
                }
                OutlinedButton(onClick = { run("stop") }, enabled = status?.running == true) {
                    Text("Stop")
                }
                TextButton(onClick = { run("reload") }, enabled = status?.running == true) {
                    Text("Reload")
                }
                TextButton(onClick = { refresh() }) {
                    Text("Refresh")
                }
            }

            if (error.isNotBlank()) {
                Text(error, color = MaterialTheme.colorScheme.error)
            }

            Spacer(Modifier.weight(1f))
            Text(
                "Config: export the full config from the Veil Android app.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StatusCard(status: CtlStatus?) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val dot = if (status?.running == true) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outline
                }
                Box(Modifier.size(10.dp).background(dot, CircleShape))
                Text(
                    text = if (status?.running == true) "Running" else "Stopped",
                    style = MaterialTheme.typography.titleMedium,
                )
                status?.let {
                    Text(it.xray, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            if (status != null && status.running) {
                Text("uptime ${status.uptime}s")
                Text(status.config, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (status.tun) {
                    Text("TUN", color = MaterialTheme.colorScheme.primary)
                }
            } else if (status == null) {
                Text("connecting…", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun chooseJsonFile(): String? {
    val dialog = FileDialog(null as Frame?, "Choose config JSON", FileDialog.LOAD)
    dialog.setFilenameFilter { _, name -> name.endsWith(".json") }
    dialog.isVisible = true
    val directory = dialog.directory ?: return null
    val file = dialog.file ?: return null
    return Path.of(directory, file).toString()
}
