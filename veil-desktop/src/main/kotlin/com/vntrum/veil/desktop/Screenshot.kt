package com.vntrum.veil.desktop

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import com.vntrum.veil.desktop.design.VeilTheme
import com.vntrum.veil.desktop.screens.AppShell
import com.vntrum.veil.desktop.screens.MainScreen
import com.vntrum.veil.desktop.screens.TitleBar
import org.jetbrains.skia.EncodedImageFormat
import java.io.File

/**
 * Renders screens offscreen for visual comparison with docs/mockups.
 * Run: ./gradlew -p ../veil-desktop screenshot
 */
@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    render("main.png", collapsed = false)
    render("main-collapsed.png", collapsed = true)
}

@OptIn(ExperimentalComposeUiApi::class)
private fun render(name: String, collapsed: Boolean) {
    val scene = ImageComposeScene(width = 1440, height = 900, density = Density(1f)) {
        VeilTheme {
            AppShell(
                selectedSection = "Servers",
                onSelectSection = {},
                collapsed = collapsed,
                onToggleCollapsed = {},
                titleBar = { TitleBar({}, {}, {}) },
            ) {
                MainScreen(
                    status = CtlStatus(
                        running = true,
                        uptime = 6_214,
                        config = "demo",
                        tun = true,
                        xray = "26.10.17",
                    ),
                    error = "",
                    onStart = {},
                    onStop = {},
                    onReload = {},
                )
            }
        }
    }
    try {
        val image = scene.render()
        val data = image.encodeToData(EncodedImageFormat.PNG) ?: error("PNG encode failed")
        val out = File("build/screens/$name")
        out.parentFile.mkdirs()
        out.writeBytes(data.bytes)
        println("wrote ${out.absolutePath} (${data.size} bytes)")
    } finally {
        scene.close()
    }
}
