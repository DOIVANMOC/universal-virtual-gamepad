package com.uvg.gamepad

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uvg.gamepad.bridge.ShizukuBridge
import com.uvg.gamepad.ui.DiagScreen
import com.uvg.gamepad.ui.GuideScreen
import com.uvg.gamepad.ui.HomeScreen
import com.uvg.gamepad.ui.LayoutScreen
import com.uvg.gamepad.ui.NavIcon
import com.uvg.gamepad.ui.ProfilesScreen
import com.uvg.gamepad.ui.Route
import com.uvg.gamepad.ui.SettingsScreen
import com.uvg.gamepad.ui.UvgColors
import com.uvg.gamepad.ui.UvgTheme

class MainActivity : ComponentActivity() {
    private var route by mutableStateOf(Route.HOME)
    private var resumeTick by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        applyRoute(intent)
        setContent {
            UvgTheme {
                val overlayAllowed = remember(resumeTick) { Settings.canDrawOverlays(this@MainActivity) }
                AppRoot(route = route, onRoute = { route = it }, overlayAllowed = overlayAllowed, resumeTick = resumeTick)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        applyRoute(intent)
    }

    override fun onStart() {
        super.onStart()
        ShizukuBridge.acquirePolling()
    }

    override fun onResume() {
        super.onResume()
        resumeTick++
        ShizukuBridge.refresh()
    }

    override fun onStop() {
        ShizukuBridge.releasePolling()
        super.onStop()
    }

    private fun applyRoute(i: Intent?) {
        when (i?.getStringExtra(EXTRA_ROUTE)) {
            "settings" -> route = Route.SETTINGS
            "guide" -> route = Route.GUIDE
            "layout" -> route = Route.LAYOUT
        }
    }

    companion object {
        const val EXTRA_ROUTE = "route"
    }
}

@Composable
private fun AppRoot(route: Route, onRoute: (Route) -> Unit, overlayAllowed: Boolean, resumeTick: Int) {
    BackHandler(enabled = route != Route.HOME) {
        onRoute(if (route == Route.GUIDE || route == Route.DIAG) Route.SETTINGS else Route.HOME)
    }
    Scaffold(
        containerColor = UvgColors.bg,
        bottomBar = { if (route.inBottomBar) BottomBar(route, onRoute) },
    ) { padding ->
        Crossfade(
            targetState = route,
            animationSpec = tween(180),
            label = "screenFade",
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) { currentRoute ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
            ) {
                if (!currentRoute.inBottomBar) {
                    Text(
                        text = "‹  Quay lại",
                        color = UvgColors.accent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clickable { onRoute(Route.SETTINGS) }
                            .padding(bottom = 12.dp),
                    )
                }
                when (currentRoute) {
                    Route.HOME -> HomeScreen(overlayAllowed, onRoute)
                    Route.LAYOUT -> LayoutScreen(overlayAllowed, onRoute)
                    Route.PROFILES -> ProfilesScreen()
                    Route.SETTINGS -> SettingsScreen(onRoute)
                    Route.GUIDE -> GuideScreen(overlayAllowed, resumeTick)
                    Route.DIAG -> DiagScreen()
                }
            }
        }
    }
}

@Composable
private fun BottomBar(current: Route, onRoute: (Route) -> Unit) {
    Column(modifier = Modifier.background(UvgColors.bgSecondary)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.8.dp)
                .background(UvgColors.outline),
        )
        NavigationBar(
            containerColor = UvgColors.bgSecondary,
            contentColor = UvgColors.text,
            windowInsets = WindowInsets.navigationBars,
            tonalElevation = 0.dp,
        ) {
            for (r in Route.values().filter { it.inBottomBar }) {
                val selected = r == current
                NavigationBarItem(
                    selected = selected,
                    onClick = { onRoute(r) },
                    icon = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .width(22.dp)
                                    .height(2.5.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(if (selected) UvgColors.accent else Color.Transparent),
                            )
                            Box(modifier = Modifier.padding(top = 5.dp)) {
                                NavIcon(r, if (selected) UvgColors.accent else UvgColors.textDim)
                            }
                        }
                    },
                    label = {
                        Text(
                            text = r.title,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = UvgColors.accent,
                        selectedTextColor = UvgColors.text,
                        unselectedIconColor = UvgColors.textDim,
                        unselectedTextColor = UvgColors.textDim,
                        indicatorColor = Color.Transparent,
                    ),
                )
            }
        }
    }
}
