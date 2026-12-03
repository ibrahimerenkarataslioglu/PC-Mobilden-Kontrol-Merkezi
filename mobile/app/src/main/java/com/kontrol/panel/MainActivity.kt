package com.kontrol.panel

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Power
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.kontrol.panel.core.Connection
import com.kontrol.panel.core.Prefs
import com.kontrol.panel.core.WorkspaceRepo
import com.kontrol.panel.ui.CameraScreen
import com.kontrol.panel.ui.ControlsScreen
import com.kontrol.panel.ui.DashboardScreen
import com.kontrol.panel.ui.SettingsScreen
import com.kontrol.panel.ui.WorkspaceScreen
import com.kontrol.panel.ui.theme.Accent
import com.kontrol.panel.ui.theme.Bg
import com.kontrol.panel.ui.theme.KontrolTheme
import com.kontrol.panel.ui.theme.Surface1
import com.kontrol.panel.ui.theme.TextSecondary
import com.kontrol.panel.ui.theme.isDarkTheme

private data class Tab(val label: String, val icon: ImageVector)

private val TABS = listOf(
    Tab("Panel", Icons.Rounded.Dashboard),
    Tab("Kamera", Icons.Rounded.Videocam),
    Tab("Kontrol", Icons.Rounded.Power),
    Tab("Çalışma", Icons.Rounded.GridView),
    Tab("Ayarlar", Icons.Rounded.Tune),
)

class MainActivity : ComponentActivity() {

    private lateinit var repo: WorkspaceRepo

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(window, false)

        Prefs.init(applicationContext)
        Connection.start(applicationContext)
        repo = WorkspaceRepo(applicationContext)

        setContent {
            KontrolTheme {
                var tab by remember { mutableStateOf(0) }
                val haptics by Prefs.haptics.collectAsState()
                val awake by Prefs.awake.collectAsState()
                val view = LocalView.current
                val dark = isDarkTheme()

                // Tema değişince sistem çubuğu ikonlarını tersle
                // (açık temada koyu ikon, koyu temada açık ikon)
                LaunchedEffect(dark) {
                    val controller = WindowCompat.getInsetsController(window, view)
                    controller.isAppearanceLightStatusBars = !dark
                    controller.isAppearanceLightNavigationBars = !dark
                }

                // Tercih: ekranı açık tut
                LaunchedEffect(awake) {
                    if (awake) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }

                Scaffold(
                    containerColor = Bg,
                    bottomBar = {
                        NavigationBar(containerColor = Surface1) {
                            TABS.forEachIndexed { i, t ->
                                NavigationBarItem(
                                    selected = tab == i,
                                    onClick = {
                                        if (haptics) {
                                            view.performHapticFeedback(
                                                android.view.HapticFeedbackConstants.VIRTUAL_KEY
                                            )
                                        }
                                        tab = i
                                    },
                                    icon = { Icon(t.icon, t.label) },
                                    label = { Text(t.label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Accent,
                                        selectedTextColor = Accent,
                                        unselectedIconColor = TextSecondary,
                                        unselectedTextColor = TextSecondary,
                                        indicatorColor = Accent.copy(alpha = 0.14f)
                                    )
                                )
                            }
                        }
                    }
                ) { pad ->
                    Box(Modifier.fillMaxSize().padding(pad)) {
                        when (tab) {
                            0 -> DashboardScreen()
                            1 -> CameraScreen()
                            2 -> ControlsScreen()
                            3 -> WorkspaceScreen(repo)
                            else -> SettingsScreen()
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }
}
