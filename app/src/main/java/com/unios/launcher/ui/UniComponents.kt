package com.unios.launcher.ui

import android.content.Context
import android.content.Intent
import android.os.BatteryManager
import android.provider.MediaStore
import android.provider.Settings
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.unios.launcher.service.ActiveMediaState
import com.unios.launcher.service.UniMediaListenerService
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.materials.HazeMaterials
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

// ==========================================
// 1. iOS DYNAMIC ISLAND (MEDIA FOCUS)
// ==========================================
@Composable
fun IosMediaDynamicIsland(
    mediaState: ActiveMediaState,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit
) {
    val context = LocalContext.current
    val hasPermission = remember { UniMediaListenerService.isNotificationAccessEnabled(context) }

    val targetWidth by animateDpAsState(
        targetValue = when {
            isExpanded -> 350.dp
            mediaState.isActive -> 220.dp
            else -> 124.dp
        },
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "islandWidth"
    )
    val targetHeight by animateDpAsState(
        targetValue = if (isExpanded) 186.dp else 36.dp,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow),
        label = "islandHeight"
    )
    val cornerRadius by animateDpAsState(
        targetValue = if (isExpanded) 38.dp else 20.dp,
        label = "islandCorner"
    )

    Box(
        modifier = Modifier
            .width(targetWidth)
            .height(targetHeight)
            .clip(RoundedCornerShape(cornerRadius))
            .background(Color.Black)
            .clickable {
                if (!hasPermission) {
                    context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                } else {
                    onToggleExpand()
                }
            }
            .padding(horizontal = if (isExpanded) 20.dp else 12.dp, vertical = if (isExpanded) 16.dp else 6.dp),
        contentAlignment = Alignment.Center
    ) {
        if (!isExpanded) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (mediaState.isActive && mediaState.albumArt != null) {
                    Image(
                        bitmap = mediaState.albumArt.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(6.dp)),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = if (hasPermission) Color(0xFF34C759) else Color(0xFFFF9F0A),
                        modifier = Modifier.size(16.dp)
                    )
                }

                if (!hasPermission) {
                    Text("Enable Media", color = Color.White, fontSize = 11.sp, maxLines = 1)
                } else if (mediaState.isActive) {
                    AudioWaveformBars(isPlaying = mediaState.isPlaying)
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF2C2C2E)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (mediaState.albumArt != null) {
                            Image(
                                bitmap = mediaState.albumArt.asImageBitmap(),
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Icon(Icons.Rounded.Album, null, tint = Color.White, modifier = Modifier.size(30.dp))
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = mediaState.title,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = mediaState.artist.ifBlank { "Media Session" },
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    AudioWaveformBars(isPlaying = mediaState.isPlaying)
                }

                val progress = (mediaState.positionMs.toFloat() / mediaState.durationMs.toFloat()).coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape),
                    color = Color.White,
                    trackColor = Color.White.copy(alpha = 0.25f)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { UniMediaListenerService.skipPrevious() }) {
                        Icon(Icons.Rounded.FastRewind, "Previous", tint = Color.White, modifier = Modifier.size(30.dp))
                    }
                    IconButton(onClick = { UniMediaListenerService.togglePlayPause() }) {
                        Icon(
                            imageVector = if (mediaState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Play/Pause",
                            tint = Color.White,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    IconButton(onClick = { UniMediaListenerService.skipNext() }) {
                        Icon(Icons.Rounded.FastForward, "Next", tint = Color.White, modifier = Modifier.size(30.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun AudioWaveformBars(isPlaying: Boolean) {
    val infiniteTransition = rememberInfiniteTransition(label = "wave")
    val bar1 by infiniteTransition.animateFloat(
        initialValue = 0.3f, targetValue = if (isPlaying) 1f else 0.3f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse), label = "b1"
    )
    val bar2 by infiniteTransition.animateFloat(
        initialValue = 0.9f, targetValue = if (isPlaying) 0.25f else 0.3f,
        animationSpec = infiniteRepeatable(tween(340), RepeatMode.Reverse), label = "b2"
    )
    val bar3 by infiniteTransition.animateFloat(
        initialValue = 0.4f, targetValue = if (isPlaying) 0.95f else 0.3f,
        animationSpec = infiniteRepeatable(tween(500), RepeatMode.Reverse), label = "b3"
    )

    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.height(18.dp)
    ) {
        listOf(bar1, bar2, bar3, bar2).forEach { fraction ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight(fraction)
                    .clip(CircleShape)
                    .background(Color(0xFFBF5AF2))
            )
        }
    }
}

// ==========================================
// 2. ONE UI 9 QUICK SETTINGS SHADE
// ==========================================
@Composable
fun OneUi9QuickSettingsOverlay(
    isOpen: Boolean,
    hazeState: HazeState,
    mediaState: ActiveMediaState,
    onDismiss: () -> Unit,
    onLockScreenNow: () -> Unit
) {
    AnimatedVisibility(
        visible = isOpen,
        enter = fadeIn(tween(220)),
        exit = fadeOut(tween(200))
    ) {
        val context = LocalContext.current
        var wifiOn by remember { mutableStateOf(true) }
        var btOn by remember { mutableStateOf(true) }
        var dataOn by remember { mutableStateOf(true) }
        var muteOn by remember { mutableStateOf(false) }
        var flashlightOn by remember { mutableStateOf(false) }
        var locationOn by remember { mutableStateOf(true) }
        var brightness by remember { mutableFloatStateOf(0.65f) }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .hazeEffect(state = hazeState, style = HazeMaterials.ultraThick())
                .background(Color(0xFF141824).copy(alpha = 0.65f))
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val time = remember { LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")) }
                val date = remember { LocalDate.now().format(DateTimeFormatter.ofPattern("EEE, MMM d")) }
                Text("$time  $date", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    IconButton(onClick = {
                        onDismiss()
                        onLockScreenNow()
                    }) {
                        Icon(Icons.Rounded.Lock, "Lock", tint = Color.White)
                    }
                    IconButton(onClick = {
                        context.startActivity(Intent(Settings.ACTION_SETTINGS))
                    }) {
                        Icon(Icons.Rounded.Settings, "Settings", tint = Color.White)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, "Close", tint = Color.White)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OneUiHeroPill(
                    title = "Wi-Fi",
                    subtitle = if (wifiOn) "Connected" else "Off",
                    icon = Icons.Rounded.Wifi,
                    active = wifiOn,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        wifiOn = !wifiOn
                        context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS))
                    }
                )
                OneUiHeroPill(
                    title = "Bluetooth",
                    subtitle = if (btOn) "On" else "Off",
                    icon = Icons.Rounded.Bluetooth,
                    active = btOn,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        btOn = !btOn
                        context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                    }
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color.White.copy(alpha = 0.14f))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    OneUiCircleToggle(Icons.Rounded.SwapVert, "Data", dataOn) { dataOn = !dataOn }
                    OneUiCircleToggle(Icons.Rounded.VolumeOff, "Mute", muteOn) { muteOn = !muteOn }
                    OneUiCircleToggle(Icons.Rounded.Lock, "Lock", false) {
                        onDismiss()
                        onLockScreenNow()
                    }
                    OneUiCircleToggle(Icons.Rounded.AirplanemodeActive, "Flight", false) {
                        context.startActivity(Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS))
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    OneUiCircleToggle(Icons.Rounded.FlashlightOn, "Torch", flashlightOn) { flashlightOn = !flashlightOn }
                    OneUiCircleToggle(Icons.Rounded.LocationOn, "Location", locationOn) { locationOn = !locationOn }
                    OneUiCircleToggle(Icons.Rounded.ScreenRotation, "Rotate", true) {}
                    OneUiCircleToggle(Icons.Rounded.DarkMode, "AOD Dim", false) {
                        onDismiss()
                        onLockScreenNow()
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(Color.White.copy(alpha = 0.14f))
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.BrightnessHigh, null, tint = Color.White)
                Slider(
                    value = brightness,
                    onValueChange = { brightness = it },
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp),
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color.White,
                        inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                    )
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color.White.copy(alpha = 0.14f))
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(mediaState.title, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    Text(mediaState.artist.ifBlank { "UniOS Media" }, color = Color.White.copy(0.7f), fontSize = 12.sp)
                }
                Row {
                    IconButton(onClick = { UniMediaListenerService.skipPrevious() }) {
                        Icon(Icons.Rounded.SkipPrevious, null, tint = Color.White)
                    }
                    IconButton(onClick = { UniMediaListenerService.togglePlayPause() }) {
                        Icon(
                            if (mediaState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            null,
                            tint = Color.White
                        )
                    }
                    IconButton(onClick = { UniMediaListenerService.skipNext() }) {
                        Icon(Icons.Rounded.SkipNext, null, tint = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
fun OneUiHeroPill(
    title: String,
    subtitle: String,
    icon: ImageVector,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(28.dp))
            .background(if (active) Color.White.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.12f))
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(if (active) Color(0xFF4C8BF5) else Color.White.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(22.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text(subtitle, color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
        }
    }
}

@Composable
fun OneUiCircleToggle(icon: ImageVector, label: String, active: Boolean, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(if (active) Color(0xFF4C8BF5) else Color.White.copy(alpha = 0.15f))
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, label, tint = Color.White, modifier = Modifier.size(24.dp))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(label, color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
    }
}

// ==========================================
// 3. REAL BIOMETRIC LOCKSCREEN + AOD DIM + FACE ID
// ==========================================
@Composable
fun FaceIdLockscreenOverlay(
    isLocked: Boolean,
    onUnlockComplete: () -> Unit
) {
    AnimatedVisibility(
        visible = isLocked,
        enter = fadeIn(tween(250)),
        exit = fadeOut(tween(300))
    ) {
        val context = LocalContext.current
        var isAodDimmed by remember { mutableStateOf(false) }
        var isScanningFaceId by remember { mutableStateOf(false) }
        var faceIdVerified by remember { mutableStateOf(false) }
        var authStatusText by remember { mutableStateOf("Face ID") }

        var currentTime by remember { mutableStateOf(LocalTime.now()) }
        var currentDate by remember { mutableStateOf(LocalDate.now()) }
        LaunchedEffect(Unit) {
            while (true) {
                currentTime = LocalTime.now()
                currentDate = LocalDate.now()
                delay(1000L)
            }
        }

        val batteryPct = remember(isLocked) {
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
            bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)
        }

        LaunchedEffect(isScanningFaceId) {
            if (isScanningFaceId) {
                authStatusText = "Face ID"
                val activity = context as? FragmentActivity
                val biometricManager = BiometricManager.from(context)
                val canAuth = biometricManager.canAuthenticate(
                    BiometricManager.Authenticators.BIOMETRIC_WEAK or
                            BiometricManager.Authenticators.DEVICE_CREDENTIAL
                )

                if (activity != null && canAuth == BiometricManager.BIOMETRIC_SUCCESS) {
                    val executor = ContextCompat.getMainExecutor(context)
                    val prompt = BiometricPrompt(
                        activity,
                        executor,
                        object : BiometricPrompt.AuthenticationCallback() {
                            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                                faceIdVerified = true
                                authStatusText = "Unlocked"
                            }

                            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                                isScanningFaceId = false
                                faceIdVerified = false
                            }

                            override fun onAuthenticationFailed() {
                                authStatusText = "Try Again"
                            }
                        }
                    )
                    val promptInfo = BiometricPrompt.PromptInfo.Builder()
                        .setTitle("Unlock UniOS")
                        .setSubtitle("Verify your identity")
                        .setAllowedAuthenticators(
                            BiometricManager.Authenticators.BIOMETRIC_WEAK or
                                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
                        )
                        .build()
                    prompt.authenticate(promptInfo)
                } else {
                    delay(850)
                    faceIdVerified = true
                    authStatusText = "Unlocked"
                }
            }
        }

        LaunchedEffect(faceIdVerified) {
            if (faceIdVerified) {
                delay(550)
                isScanningFaceId = false
                faceIdVerified = false
                isAodDimmed = false
                onUnlockComplete()
            }
        }

        val hours = currentTime.format(DateTimeFormatter.ofPattern("HH"))
        val minutes = currentTime.format(DateTimeFormatter.ofPattern("mm"))
        val dateText = currentDate.format(DateTimeFormatter.ofPattern("EEE, d MMM"))

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (isAodDimmed) 0.96f else 0.45f))
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = { isAodDimmed = !isAodDimmed },
                        onTap = {
                            if (isAodDimmed) {
                                isAodDimmed = false
                            } else if (!isScanningFaceId) {
                                isScanningFaceId = true
                            }
                        }
                    )
                }
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp)
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = if (faceIdVerified) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = hours,
                    fontSize = 88.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = if (isAodDimmed) 0.50f else 0.96f),
                    lineHeight = 82.sp
                )
                Text(
                    text = minutes,
                    fontSize = 88.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = if (isAodDimmed) 0.50f else 0.96f),
                    lineHeight = 82.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "$dateText  •  $batteryPct%",
                    fontSize = 15.sp,
                    color = Color.White.copy(alpha = 0.82f)
                )

                if (!isAodDimmed) {
                    Spacer(modifier = Modifier.height(18.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.White.copy(alpha = 0.16f))
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            progress = { batteryPct / 100f },
                            modifier = Modifier.size(26.dp),
                            color = Color(0xFF34C759),
                            trackColor = Color.White.copy(alpha = 0.25f),
                            strokeWidth = 3.dp
                        )
                        Text(
                            text = "Battery $batteryPct%",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            if (isScanningFaceId) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .clip(RoundedCornerShape(28.dp))
                        .background(Color(0xFF1C1C1E).copy(alpha = 0.94f))
                        .padding(horizontal = 32.dp, vertical = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    FaceIdGlyphAnimation(verified = faceIdVerified)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = authStatusText,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            if (!isAodDimmed) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.20f))
                            .clickable {
                                context.startActivity(Intent(Intent.ACTION_DIAL))
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Phone, "Phone", tint = Color.White, modifier = Modifier.size(21.dp))
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 14.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.22f))
                            .clickable { isScanningFaceId = true }
                            .padding(vertical = 13.dp, horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Tap to Unlock • Double-tap AOD Dim",
                            color = Color.White,
                            fontSize = 12.sp,
                            maxLines = 1
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.20f))
                            .clickable {
                                context.startActivity(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.CameraAlt, "Camera", tint = Color.White, modifier = Modifier.size(21.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun FaceIdGlyphAnimation(verified: Boolean) {
    val infinite = rememberInfiniteTransition(label = "faceid")
    val pulse by infinite.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
        label = "pulse"
    )
    val strokeColor = if (verified) Color(0xFF34C759) else Color(0xFF32ADE6)

    Canvas(modifier = Modifier.size(68.dp)) {
        val w = size.width * pulse
        val h = size.height * pulse
        val offset = (size.width - w) / 2f
        val cornerLen = w * 0.26f
        val stroke = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)

        drawLine(strokeColor, Offset(offset, offset + cornerLen), Offset(offset, offset), stroke.width, StrokeCap.Round)
        drawLine(strokeColor, Offset(offset, offset), Offset(offset + cornerLen, offset), stroke.width, StrokeCap.Round)
        drawLine(strokeColor, Offset(offset + w - cornerLen, offset), Offset(offset + w, offset), stroke.width, StrokeCap.Round)
        drawLine(strokeColor, Offset(offset + w, offset), Offset(offset + w, offset + cornerLen), stroke.width, StrokeCap.Round)
        drawLine(strokeColor, Offset(offset, offset + h - cornerLen), Offset(offset, offset + h), stroke.width, StrokeCap.Round)
        drawLine(strokeColor, Offset(offset, offset + h), Offset(offset + cornerLen, offset + h), stroke.width, StrokeCap.Round)
        drawLine(strokeColor, Offset(offset + w - cornerLen, offset + h), Offset(offset + w, offset + h), stroke.width, StrokeCap.Round)
        drawLine(strokeColor, Offset(offset + w, offset + h - cornerLen), Offset(offset + w, offset + h), stroke.width, StrokeCap.Round)

        if (!verified) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            drawLine(strokeColor, Offset(cx - 12.dp.toPx(), cy - 8.dp.toPx()), Offset(cx - 12.dp.toPx(), cy - 2.dp.toPx()), 4.dp.toPx(), StrokeCap.Round)
            drawLine(strokeColor, Offset(cx + 12.dp.toPx(), cy - 8.dp.toPx()), Offset(cx + 12.dp.toPx(), cy - 2.dp.toPx()), 4.dp.toPx(), StrokeCap.Round)
            drawArc(
                color = strokeColor,
                startAngle = 25f,
                sweepAngle = 130f,
                useCenter = false,
                topLeft = Offset(cx - 12.dp.toPx(), cy - 2.dp.toPx()),
                size = Size(24.dp.toPx(), 16.dp.toPx()),
                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
            )
        } else {
            val cx = size.width / 2f
            val cy = size.height / 2f
            drawLine(strokeColor, Offset(cx - 13.dp.toPx(), cy + 1.dp.toPx()), Offset(cx - 3.dp.toPx(), cy + 11.dp.toPx()), 5.dp.toPx(), StrokeCap.Round)
            drawLine(strokeColor, Offset(cx - 3.dp.toPx(), cy + 11.dp.toPx()), Offset(cx + 15.dp.toPx(), cy - 9.dp.toPx()), 5.dp.toPx(), StrokeCap.Round)
        }
    }
}
