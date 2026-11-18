package com.vntrum.veil.desktop

import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.FrameWindowScope
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.vntrum.veil.desktop.design.VeilTheme
import com.vntrum.veil.desktop.screens.AppShell
import com.vntrum.veil.desktop.screens.MainScreen
import com.vntrum.veil.desktop.screens.TitleBar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.awt.Dimension
import java.awt.FileDialog
import java.awt.Frame
import java.nio.file.Path

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "Veil",
        undecorated = true,
        state = rememberWindowState(width = 1440.dp, height = 900.dp),
    ) {
        LaunchedEffect(Unit) {
            window.minimumSize = Dimension(1200, 720)
        }
        VeilTheme {
            AppRoot(onClose = ::exitApplication)
        }
    }
}

@Composable
private fun FrameWindowScope.AppRoot(onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    var socket by remember { mutableStateOf(DaemonClient.defaultSocketPath()) }
    var status by remember { mutableStateOf<CtlStatus?>(null) }
    var error by remember { mutableStateOf("") }
    var collapsed by remember { mutableStateOf(false) }
    var section by remember { mutableStateOf("Servers") }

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
                error = t.message ?: "daemon unavailable"
            }
        }
    }

    fun command(cmd: String, config: String? = null) {
        scope.launch {
            try {
                apply(withContext(Dispatchers.IO) { DaemonClient.request(socket, cmd, config) })
            } catch (t: Throwable) {
                error = t.message ?: "daemon unavailable"
            }
        }
    }

    LaunchedEffect(socket) {
        while (isActive) {
            refresh()
            delay(2_000)
        }
    }

    AppShell(
        selectedSection = section,
        onSelectSection = { section = it },
        collapsed = collapsed,
        onToggleCollapsed = { collapsed = !collapsed },
        titleBar = {
            WindowDraggableArea {
                TitleBar(
                    onMinimize = { window.isMinimized = true },
                    onMaximize = {
                        window.extendedState = if (window.extendedState and Frame.MAXIMIZED_BOTH == Frame.MAXIMIZED_BOTH) {
                            Frame.NORMAL
                        } else {
                            Frame.MAXIMIZED_BOTH
                        }
                    },
                    onClose = onClose,
                )
            }
        },
    ) {
        MainScreen(
            status = status,
            error = error,
            onStart = { chooseJsonFile()?.let { command("start", it) } },
            onStop = { command("stop") },
            onReload = { command("reload") },
        )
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
