package com.unios.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.LauncherApps
import android.os.Bundle
import android.os.UserManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import coil.compose.AsyncImage
import com.unios.launcher.model.AppInfo
import com.unios.launcher.service.UniMediaListenerService
import com.unios.launcher.ui.FaceIdLockscreenOverlay
import com.unios.launcher.ui.IosMediaDynamicIsland
import com.unios.launcher.ui.OneUi9QuickSettingsOverlay
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.materials.HazeMaterials
import kotlinx.coroutines.delay
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val installedApps = loadInstalledApps(this)

        setContent {
            UniOsRoot(apps = installedApps)
        }
    }
}

@Composable
fun UniOsRoot(apps: List<AppInfo>) {
    val context = LocalContext.current
    val hazeState = remember { HazeState() }
    val mediaState by UniMediaListenerService.mediaState.collectAsState()

    var isIslandExpanded by remember { mutableStateOf(false) }
    var isQuickSettingsOpen by remember { mutableStateOf(false) }
    var isLockscreenActive by remember { mutableStateOf(false) }

    // Automatically arm lockscreen when physical power button turns screen off
    DisposableEffect(Unit) {
        val screenOffReceiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent?.action == Intent.ACTION_SCREEN_OFF) {
                    isLockscreenActive = true
                    isQuickSettingsOpen = false
                    isIslandExpanded = false
                }
            }
        }
        val filter = IntentFilter(Intent.ACTION_SCREEN_OFF)
        context.registerReceiver(screenOffReceiver, filter)
        onDispose {
            context.unregisterReceiver(screenOffReceiver)
        }
    }

    BackHandler(enabled = true) {
        when {
            isIslandExpanded -> isIslandExpanded = false
            isQuickSettingsOpen -> isQuickSettingsOpen = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectVerticalDragGestures { _, dragAmount ->
                    if (dragAmount > 28f && !isLockscreenActive) {
                        isQuickSettingsOpen = true
                    } else if (dragAmount < -28f && isQuickSettingsOpen) {
                        isQuickSettingsOpen = false
                    }
                }
            }
    ) {
        // HOME SCREEN LAYER (hazeSource enables heavy blur on dock & QS)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = hazeState)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            // 1. One UI Reachability Header with live ticking clock
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.25f)
                    .clickable { isLockscreenActive = true },
                contentAlignment = Alignment.BottomStart
            ) {
                var currentTime by remember { mutableStateOf(LocalTime.now()) }
                LaunchedEffect(Unit) {
                    while (true) {
                        currentTime = LocalTime.now()
                        delay(1000L)
                    }
                }

                Column(modifier = Modifier.padding(bottom = 16.dp, start = 8.dp)) {
                    Text(
                        text = currentTime.format(DateTimeFormatter.ofPattern("HH:mm")),
                        fontSize = 54.sp,
                        fontWeight = FontWeight.Light,
                        color = Color.White
                    )
                    Text(
                        text = "Swipe down for Quick Settings • Tap clock to Lock",
                        fontSize = 13.sp,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                }
            }

            // 2. Smooth Async App Grid
            val dockApps = remember(apps) { apps.take(4) }
            val gridApps = remember(apps) { apps.drop(4) }

            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.61f),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(gridApps, key = { it.componentName.flattenToString() }) { app ->
                    AppIconItem(app = app, showLabel = true)
                }
            }

            // 3. Heavy Frosted Blur iOS Dock
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.14f),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(32.dp))
                        .hazeEffect(state = hazeState, style = HazeMaterials.ultraThick())
                        .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(32.dp))
                        .padding(vertical = 12.dp, horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    dockApps.forEach { app ->
                        AppIconItem(app = app, showLabel = false)
                    }
                }
            }
        }

        // LAYER 2: iOS DYNAMIC ISLAND (MEDIA)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 8.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            IosMediaDynamicIsland(
                mediaState = mediaState,
                isExpanded = isIslandExpanded,
                onToggleExpand = { isIslandExpanded = !isIslandExpanded }
            )
        }

        // LAYER 3: ONE UI 9 QUICK SETTINGS SHADE
        OneUi9QuickSettingsOverlay(
            isOpen = isQuickSettingsOpen,
            hazeState = hazeState,
            mediaState = mediaState,
            onDismiss = { isQuickSettingsOpen = false },
            onLockScreenNow = { isLockscreenActive = true }
        )

        // LAYER 4: REAL BIOMETRIC LOCKSCREEN + AOD DIM + FACE ID
        FaceIdLockscreenOverlay(
            isLocked = isLockscreenActive,
            onUnlockComplete = { isLockscreenActive = false }
        )
    }
}

@Composable
fun AppIconItem(app: AppInfo, showLabel: Boolean) {
    val context = LocalContext.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { launchApp(context, app) }
            .padding(4.dp)
    ) {
        AsyncImage(
            model = app.icon,
            contentDescription = app.label,
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(18.dp))
        )
        if (showLabel) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = app.label,
                color = Color.White,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

fun loadInstalledApps(context: Context): List<AppInfo> {
    val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
    val userManager = context.getSystemService(Context.USER_SERVICE) as UserManager
    val currentPkg = context.packageName

    return userManager.userProfiles.flatMap { profile ->
        launcherApps.getActivityList(null, profile).mapNotNull { info ->
            if (info.applicationInfo.packageName == currentPkg) return@mapNotNull null
            AppInfo(
                label = info.label.toString(),
                packageName = info.applicationInfo.packageName,
                componentName = info.componentName,
                user = profile,
                icon = info.getBadgedIcon(0)
            )
        }
    }.sortedBy { it.label.lowercase() }
}

fun launchApp(context: Context, app: AppInfo) {
    val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
    launcherApps.startMainActivity(app.componentName, app.user, null, null)
}
