package com.unios.launcher

import android.content.Context
import android.content.pm.LauncherApps
import android.os.Bundle
import android.os.UserManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.unios.launcher.model.AppInfo
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            BackHandler(enabled = true) { }
            UniOsHomeScreen()
        }
    }
}

@Composable
fun UniOsHomeScreen() {
    val context = LocalContext.current
    val apps = remember { loadInstalledApps(context) }
    val dockApps = remember(apps) { apps.take(4) }
    val gridApps = remember(apps) { apps.drop(4) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        // 1. One UI Reachability Header (Top ~28% of screen)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.28f),
            contentAlignment = Alignment.BottomStart
        ) {
            Column(modifier = Modifier.padding(bottom = 20.dp, start = 8.dp)) {
                val timeText = remember {
                    LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
                }
                Text(
                    text = timeText,
                    fontSize = 52.sp,
                    fontWeight = FontWeight.Light,
                    color = Color.White
                )
                Text(
                    text = "UniOS • One UI Reach + iOS Glass",
                    fontSize = 14.sp,
                    color = Color.White.copy(alpha = 0.8f)
                )
            }
        }

        // 2. Scrollable App Grid (Middle section)
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.58f),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(gridApps, key = { it.componentName.flattenToString() }) { app ->
                AppIconItem(app = app, showLabel = true) {
                    launchApp(context, app)
                }
            }
        }

        // 3. iOS-Style Floating Frosted Dock (Bottom)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.14f),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(30.dp))
                    .background(Color.White.copy(alpha = 0.22f))
                    .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(30.dp))
                    .padding(vertical = 12.dp, horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                dockApps.forEach { app ->
                    AppIconItem(app = app, showLabel = false) {
                        launchApp(context, app)
                    }
                }
            }
        }
    }
}

@Composable
fun AppIconItem(app: AppInfo, showLabel: Boolean, onClick: () -> Unit) {
    val bitmap = remember(app.componentName) {
        app.icon.toBitmap(width = 144, height = 144).asImageBitmap()
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(4.dp)
    ) {
        Image(
            bitmap = bitmap,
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
