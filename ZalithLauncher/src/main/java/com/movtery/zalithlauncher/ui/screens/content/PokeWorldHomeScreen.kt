/*
 * POKE WORLD Launcher
 * Based on Zalith Launcher 2. Original project copyright belongs to its authors.
 * Licensed under the GNU General Public License v3.0 or later.
 */

package com.movtery.zalithlauncher.ui.screens.content

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.account.AccountsManager
import com.movtery.zalithlauncher.game.download.modpack.install.POKE_WORLD_VERSION_NAME
import com.movtery.zalithlauncher.game.download.modpack.install.PokeWorldInstaller
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.game.version.installed.VersionsManager
import com.movtery.zalithlauncher.ui.base.BaseScreen
import com.movtery.zalithlauncher.ui.screens.NormalNavKey
import com.movtery.zalithlauncher.viewmodel.ScreenBackStackViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.sin

private val PokeWorldNavy = Color(0xFF08152B)
private val PokeWorldGold = Color(0xFFFFC94F)
private val PokeWorldWhite = Color(0xFFF7F8FC)
private val PokeWorldIce = Color(0xFF72D8FF)

@Composable
fun PokeWorldHomeScreen(
    backStackViewModel: ScreenBackStackViewModel,
    onLaunchGame: (Version?) -> Unit
) {
    val context = LocalContext.current
    // Decode the large home-screen artwork off the UI thread and downsample it
    // to the current display size. The launcher can render its controls immediately
    // instead of blocking the first frame while the WebP is decoded.
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val targetWidthPx = remember(configuration.screenWidthDp, density.density) {
        (configuration.screenWidthDp * density.density).toInt().coerceAtLeast(1)
    }
    val targetHeightPx = remember(configuration.screenHeightDp, density.density) {
        (configuration.screenHeightDp * density.density).toInt().coerceAtLeast(1)
    }
    val referenceArtwork by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = context,
        key2 = targetWidthPx,
        key3 = targetHeightPx
    ) {
        value = withContext(Dispatchers.IO) {
            val resourceId = R.raw.pokeworld_reference_screen
            val bounds = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
                inScaled = false
            }
            BitmapFactory.decodeResource(context.resources, resourceId, bounds)

            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                null
            } else {
                var sampleSize = 1
                while (
                    bounds.outWidth / (sampleSize * 2) >= targetWidthPx &&
                    bounds.outHeight / (sampleSize * 2) >= targetHeightPx
                ) {
                    sampleSize *= 2
                }

                val options = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                    inScaled = false
                }
                BitmapFactory.decodeResource(context.resources, resourceId, options)
                    ?.asImageBitmap()
            }
        }
    }
    val scope = rememberCoroutineScope()
    val versions by VersionsManager.versions.collectAsStateWithLifecycle()
    val account by AccountsManager.currentAccountFlow.collectAsStateWithLifecycle()
    val preferences = remember(context) {
        context.getSharedPreferences("poke_world_ui", Context.MODE_PRIVATE)
    }
    var musicEnabled by remember { mutableStateOf(preferences.getBoolean("music_enabled", true)) }
    val musicPlayer = remember { mutableStateOf<MediaPlayer?>(null) }

    // Prepare the music off the main thread: MediaPlayer.create() can synchronously
    // decode the audio resource and otherwise delay the first interactive frame.
    LaunchedEffect(context, musicEnabled) {
        if (!musicEnabled) return@LaunchedEffect
        val player = withContext(NonCancellable + Dispatchers.IO) {
            MediaPlayer.create(context, R.raw.pokeworld_theme)
        }
        if (!currentCoroutineContext().isActive) {
            player?.release()
            return@LaunchedEffect
        }
        musicPlayer.value = player
        player?.isLooping = true

        try {
            awaitCancellation()
        } finally {
            withContext(NonCancellable + Dispatchers.Main.immediate) {
                runCatching { player?.stop() }
                player?.release()
                if (musicPlayer.value === player) musicPlayer.value = null
            }
        }
    }

    LaunchedEffect(musicEnabled, musicPlayer.value) {
        preferences.edit().putBoolean("music_enabled", musicEnabled).apply()
        val player = musicPlayer.value ?: return@LaunchedEffect
        if (musicEnabled) {
            player.setVolume(0.75f, 0.75f)
            if (!player.isPlaying) player.start()
        } else if (player.isPlaying) {
            player.pause()
        }
    }

    var showInstallConfirmation by remember { mutableStateOf(false) }
    var isInstalling by remember { mutableStateOf(false) }
    var installProgress by remember { mutableFloatStateOf(0f) }
    var installStatus by remember { mutableStateOf("") }
    var installError by remember { mutableStateOf<String?>(null) }

    val installedPack = versions.firstOrNull {
        it.getVersionName() == POKE_WORLD_VERSION_NAME && it.isValid()
    }

    LaunchedEffect(Unit) {
        VersionsManager.refresh("POKE WORLD launcher startup", POKE_WORLD_VERSION_NAME)
        VersionsManager.waitForRefresh()
    }

    fun startInstallation() {
        if (isInstalling || installedPack != null) return
        showInstallConfirmation = false
        isInstalling = true
        installProgress = 0f
        installStatus = "Подготовка загрузки…"
        installError = null

        scope.launch {
            try {
                PokeWorldInstaller.install(context) { progress, status ->
                    withContext(Dispatchers.Main.immediate) {
                        installProgress = progress
                        installStatus = status
                    }
                }
                VersionsManager.refresh("POKE WORLD installed", POKE_WORLD_VERSION_NAME)
                VersionsManager.waitForRefresh()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                installError = error.message ?: "Не удалось установить POKE WORLD."
                installStatus = "Установка не завершена."
            } finally {
                isInstalling = false
            }
        }
    }

    fun openSettings() {
        backStackViewModel.mainScreen.removeAndNavigateTo(
            removes = backStackViewModel.clearBeforeNavKeys,
            screenKey = backStackViewModel.settingsScreen
        )
    }

    fun openAccountMenu() {
        backStackViewModel.mainScreen.navigateTo(
            screenKey = NormalNavKey.AccountManager(FirstLoginMenu.NORMAL)
        )
    }

    fun openSkinMenu() {
        backStackViewModel.mainScreen.navigateTo(
            screenKey = NormalNavKey.AccountManager()
        )
    }

    BaseScreen(
        screenKey = NormalNavKey.LauncherMain,
        currentKey = backStackViewModel.mainScreen.currentKey
    ) { _ ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(PokeWorldNavy)
        ) {
            referenceArtwork?.let { artwork ->
                Image(
                    bitmap = artwork,
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // A restrained 24 fps snow-and-twinkle layer adds life without
            // changing the approved artwork, layout, hit areas, or game renderer.
            PokeWorldSnowfall()

            // Dynamic username covers the placeholder baked into the approved mockup.
            Box(
                modifier = Modifier
                    .offset(x = maxWidth * 0.069f, y = maxHeight * 0.319f)
                    .size(width = maxWidth * 0.112f, height = maxHeight * 0.045f)
                    .background(Color(0xE9081B38), RoundedCornerShape(4.dp)),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = account?.username?.takeIf { it.isNotBlank() } ?: "Никнейм",
                    color = PokeWorldWhite,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 3.dp)
                )
            }

            // The reference artwork shows the music switch in its enabled state.
            if (!musicEnabled) {
                Box(
                    modifier = Modifier
                        .offset(x = maxWidth * 0.158f, y = maxHeight * 0.602f)
                        .size(width = maxWidth * 0.044f, height = maxHeight * 0.039f)
                        .background(Color(0xFF17314D), CircleShape)
                        .padding(3.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .background(Color.White, CircleShape)
                    )
                }
            }

            // Transparent hit areas preserve real navigation and launcher actions.
            PokeWorldHotspot(maxWidth, maxHeight, 0.018f, 0.287f, 0.185f, 0.090f,
                onClick = ::openAccountMenu)
            PokeWorldHotspot(maxWidth, maxHeight, 0.018f, 0.382f, 0.185f, 0.087f,
                onClick = ::openSkinMenu)
            PokeWorldHotspot(maxWidth, maxHeight, 0.018f, 0.475f, 0.185f, 0.087f,
                onClick = ::openSettings)
            PokeWorldHotspot(maxWidth, maxHeight, 0.018f, 0.575f, 0.185f, 0.073f,
                onClick = { musicEnabled = !musicEnabled })

            PokeWorldHotspot(
                maxWidth, maxHeight, 0.215f, 0.742f, 0.275f, 0.110f,
                enabled = !isInstalling,
                onClick = {
                    if (installedPack != null) {
                        VersionsManager.saveVersion(installedPack, refresh = false)
                        onLaunchGame(installedPack)
                    } else {
                        showInstallConfirmation = true
                    }
                }
            )
            PokeWorldHotspot(
                maxWidth, maxHeight, 0.218f, 0.866f, 0.213f, 0.100f,
                enabled = !isInstalling && installedPack == null,
                onClick = { showInstallConfirmation = true }
            )

            if (isInstalling) {
                Column(
                    modifier = Modifier
                        .offset(x = maxWidth * 0.215f, y = maxHeight * 0.858f)
                        .size(width = maxWidth * 0.225f, height = maxHeight * 0.105f)
                        .background(Color(0xF20A1A35), RoundedCornerShape(14.dp))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "УСТАНОВКА… ${(installProgress * 100).toInt()}%",
                        color = PokeWorldWhite,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(5.dp))
                    LinearProgressIndicator(
                        progress = { installProgress },
                        modifier = Modifier.fillMaxWidth(),
                        color = PokeWorldGold,
                        trackColor = Color(0xFF40536D)
                    )
                }
            } else if (installedPack != null) {
                Box(
                    modifier = Modifier
                        .offset(x = maxWidth * 0.222f, y = maxHeight * 0.893f)
                        .size(width = maxWidth * 0.195f, height = maxHeight * 0.045f)
                        .background(Color(0xE9081B38), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "СБОРКА УСТАНОВЛЕНА",
                        color = PokeWorldWhite,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            installError?.let { message ->
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(0.5f)
                        .background(Color(0xF21E1020), RoundedCornerShape(10.dp))
                        .padding(8.dp)
                ) {
                    Text(
                        text = message,
                        color = Color(0xFFFFB6B6),
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }

    if (showInstallConfirmation) {
        AlertDialog(
            onDismissRequest = { showInstallConfirmation = false },
            title = { Text("Установить POKE WORLD?") },
            text = {
                Text(
                    "Будет загружен архив размером около 810 МиБ. Понадобится дополнительное место для распаковки. Рекомендуется подключиться к Wi-Fi."
                )
            },
            confirmButton = {
                TextButton(onClick = { startInstallation() }) {
                    Text("УСТАНОВИТЬ")
                }
            },
            dismissButton = {
                TextButton(onClick = { showInstallConfirmation = false }) {
                    Text("ОТМЕНА")
                }
            }
        )
    }
}

@Composable
private fun PokeWorldSnowfall() {
    // Animate only this Canvas at 24 fps. Snapshot reads in the draw phase
    // invalidate this small layer, not the entire launcher screen.
    val phase = remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var lastFrameNanos = 0L
        while (isActive) {
            withFrameNanos { frameNanos ->
                if (frameNanos - lastFrameNanos >= 41_666_667L) {
                    lastFrameNanos = frameNanos
                    phase.floatValue =
                        (frameNanos % 120_000_000_000L).toFloat() / 1_000_000_000f
                }
            }
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val time = phase.floatValue
        val unit = density

        // Two clearly visible snow layers: larger flakes in front, smaller
        // glowing particles farther away. Their positions wrap smoothly.
        repeat(30) { index ->
            val baseX = ((index * 47 + 11) % 103) / 103f
            val baseY = ((index * 67 + 7) % 107) / 107f
            val drift = sin(time * (0.42f + (index % 4) * 0.08f) + index * 1.31f) * 0.022f
            val x = ((baseX + drift + 1f) % 1f) * size.width
            val speed = 0.032f + (index % 5) * 0.008f
            val y = ((baseY + time * speed) % 1f) * size.height
            val radius = (1.7f + (index % 4) * 0.85f) * unit
            val shimmer = (sin(time * 1.4f + index * 2.0f) + 1f) * 0.5f
            val alpha = 0.42f + shimmer * 0.26f

            drawCircle(
                color = Color(0xFFBDEBFF).copy(alpha = 0.13f + shimmer * 0.10f),
                radius = radius * 3.0f,
                center = Offset(x, y)
            )
            drawCircle(
                color = Color.White.copy(alpha = alpha),
                radius = radius,
                center = Offset(x, y)
            )

            // Every third particle is a real six-armed snow crystal.
            if (index % 3 == 0) {
                val armLength = radius * 2.5f
                for (armIndex in 0 until 3) {
                    val angle = armIndex * 1.0471976f
                    val dx = cos(angle) * armLength
                    val dy = sin(angle) * armLength
                    drawLine(
                        color = Color.White.copy(alpha = 0.48f + shimmer * 0.28f),
                        start = Offset(x - dx, y - dy),
                        end = Offset(x + dx, y + dy),
                        strokeWidth = (0.75f + unit * 0.3f)
                    )
                }
            }
        }

        // Brighter warm sparkles echo the Christmas lights in the artwork.
        repeat(7) { index ->
            val center = when (index) {
                0 -> Offset(size.width * 0.24f, size.height * 0.18f)
                1 -> Offset(size.width * 0.78f, size.height * 0.23f)
                2 -> Offset(size.width * 0.91f, size.height * 0.72f)
                3 -> Offset(size.width * 0.57f, size.height * 0.13f)
                4 -> Offset(size.width * 0.11f, size.height * 0.68f)
                5 -> Offset(size.width * 0.69f, size.height * 0.53f)
                else -> Offset(size.width * 0.40f, size.height * 0.91f)
            }
            val pulse = (sin(time * 1.35f + index * 1.7f) + 1f) * 0.5f
            val glow = Color(0xFFFFE6A8).copy(alpha = 0.18f + pulse * 0.26f)
            val arm = (3.5f + pulse * 4.0f) * unit

            drawCircle(
                color = glow.copy(alpha = glow.alpha * 0.38f),
                radius = arm * 2.8f,
                center = center
            )
            drawLine(
                color = glow,
                start = Offset(center.x - arm, center.y),
                end = Offset(center.x + arm, center.y),
                strokeWidth = 1.3f * unit
            )
            drawLine(
                color = glow,
                start = Offset(center.x, center.y - arm),
                end = Offset(center.x, center.y + arm),
                strokeWidth = 1.3f * unit
            )
            drawCircle(color = Color.White.copy(alpha = 0.55f + pulse * 0.35f),
                radius = 1.4f * unit, center = center)
        }

        // Slow breathing outlines make the existing Play / Install controls
        // feel active without moving, resizing, or intercepting their hit areas.
        val buttonPulse = (sin(time * 1.1f) + 1f) * 0.5f
        drawRoundRect(
            color = Color(0xFFFFD36B).copy(alpha = 0.34f + buttonPulse * 0.30f),
            topLeft = Offset(size.width * 0.215f, size.height * 0.742f),
            size = androidx.compose.ui.geometry.Size(size.width * 0.275f, size.height * 0.110f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(14f * unit),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.6f * unit)
        )
        drawRoundRect(
            color = Color(0xFF9ADFFF).copy(alpha = 0.20f + buttonPulse * 0.24f),
            topLeft = Offset(size.width * 0.218f, size.height * 0.866f),
            size = androidx.compose.ui.geometry.Size(size.width * 0.213f, size.height * 0.100f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(12f * unit),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.3f * unit)
        )
    }
}
@Composable
private fun PokeWorldSidebarItem(
    icon: Int,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = PokeWorldWhite,
            modifier = Modifier.size(21.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = label,
            color = PokeWorldWhite,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            modifier = Modifier.weight(1f)
        )
        Icon(
            painter = painterResource(R.drawable.ic_arrow_right_rounded),
            contentDescription = null,
            tint = Color(0xFFB8D5ED),
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun PokeWorldSidebarDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .height(1.dp)
            .background(Color(0x335FA8D8))
    )
}

@Composable
private fun PokeWorldTag(label: String) {
    Text(
        text = label,
        color = Color(0xFFEAF5FF),
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .background(Color(0xFF1B3B60), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    )
}


@Composable
private fun PokeWorldHotspot(
    maxWidth: Dp,
    maxHeight: Dp,
    x: Float,
    y: Float,
    width: Float,
    height: Float,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .offset(x = maxWidth * x, y = maxHeight * y)
            .size(width = maxWidth * width, height = maxHeight * height)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
    )
}
