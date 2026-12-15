/*
 * POKE WORLD Launcher
 * Based on Zalith Launcher 2. Original project copyright belongs to its authors.
 * Licensed under the GNU General Public License v3.0 or later.
 */

package com.movtery.zalithlauncher.ui.screens.content

import android.content.Context
import android.media.MediaPlayer
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.account.AccountsManager
import com.movtery.zalithlauncher.game.download.modpack.install.POKE_WORLD_VERSION_NAME
import com.movtery.zalithlauncher.game.download.modpack.install.PokeWorldInstaller
import com.movtery.zalithlauncher.game.renderer.renderers.MobileGluesRenderer
import com.movtery.zalithlauncher.setting.RendererSettings
import com.movtery.zalithlauncher.setting.enums.ResolutionRule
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
import kotlin.math.sin

private val PokeNavy = Color(0xFF071426)
private val PokeNavySoft = Color(0xFF0D2038)
private val PokePanel = Color(0xE817304B)
private val PokePanelLight = Color(0xFF1A3A58)
private val PokeCyan = Color(0xFF69DDF2)
private val PokeGold = Color(0xFFFFD16C)
private val PokeRed = Color(0xFFFF6478)
private val PokeWhite = Color(0xFFF4FAFF)
private val PokeMuted = Color(0xFFABC4D8)

private enum class PokeTab { HOME, DOWNLOADS, NEWS, SETTINGS }

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun PokeWorldHomeScreen(
    backStackViewModel: ScreenBackStackViewModel,
    onLaunchGame: (Version?) -> Unit,
    onOpenLink: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val versions by VersionsManager.versions.collectAsStateWithLifecycle()
    val account by AccountsManager.currentAccountFlow.collectAsStateWithLifecycle()
    val preferences = remember(context) {
        context.getSharedPreferences("poke_world_ui", Context.MODE_PRIVATE)
    }

    var selectedTab by rememberSaveable { mutableStateOf(PokeTab.HOME) }
    var musicEnabled by remember { mutableStateOf(preferences.getBoolean("music_enabled", true)) }
    var animatedEffectsEnabled by remember {
        mutableStateOf(preferences.getBoolean("animated_effects_enabled", false))
    }
    val musicPlayer = remember { mutableStateOf<MediaPlayer?>(null) }
    var showInstallConfirmation by remember { mutableStateOf(false) }
    var isInstalling by remember { mutableStateOf(false) }
    var installProgress by remember { mutableFloatStateOf(0f) }
    var installStatus by remember { mutableStateOf("") }
    var installError by remember { mutableStateOf<String?>(null) }
    var performancePresetApplied by rememberSaveable { mutableStateOf(false) }

    val installedPack = versions.firstOrNull {
        it.getVersionName() == POKE_WORLD_VERSION_NAME && it.isValid()
    }

    LaunchedEffect(Unit) {
        VersionsManager.refresh("POKE WORLD launcher startup", POKE_WORLD_VERSION_NAME)
        VersionsManager.waitForRefresh()
    }

    LaunchedEffect(animatedEffectsEnabled) {
        preferences.edit().putBoolean("animated_effects_enabled", animatedEffectsEnabled).apply()
    }

    fun startInstallation() {
        if (isInstalling || installedPack != null) return
        showInstallConfirmation = false
        selectedTab = PokeTab.DOWNLOADS
        isInstalling = true
        installProgress = 0f
        installStatus = "Подготовка загрузки…"
        installError = null
        scope.launch {
            try {
                PokeWorldInstaller.install(context) { progress, status ->
                    withContext(Dispatchers.Main.immediate) {
                        installProgress = progress.coerceIn(0f, 1f)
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

    fun openSettings(section: NormalNavKey.Settings) {
        backStackViewModel.settingsScreen.clearWith(section)
        backStackViewModel.mainScreen.removeAndNavigateTo(
            removes = backStackViewModel.clearBeforeNavKeys,
            screenKey = backStackViewModel.settingsScreen
        )
    }

    fun openProfile() {
        backStackViewModel.mainScreen.navigateTo(
            screenKey = NormalNavKey.AccountManager()
        )
    }

    BaseScreen(
        screenKey = NormalNavKey.LauncherMain,
        currentKey = backStackViewModel.mainScreen.currentKey
    ) { isVisible ->
        // Play the theme only while the launcher home screen is actually visible.
        // This releases the audio decoder when the user opens settings, downloads, or another screen.
        LaunchedEffect(context, musicEnabled, selectedTab, isVisible) {
            preferences.edit().putBoolean("music_enabled", musicEnabled).apply()
            if (!musicEnabled || selectedTab != PokeTab.HOME || !isVisible) return@LaunchedEffect
            val player = withContext(NonCancellable + Dispatchers.IO) {
                MediaPlayer.create(context, R.raw.pokeworld_theme)
            }
            if (!currentCoroutineContext().isActive) {
                player?.release()
                return@LaunchedEffect
            }
            musicPlayer.value = player
            player?.isLooping = true
            player?.setVolume(0.65f, 0.65f)
            runCatching { player?.start() }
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

        MaterialTheme(
            colorScheme = darkColorScheme(
                primary = PokeCyan,
                onPrimary = PokeNavy,
                secondary = PokeGold,
                onSecondary = PokeNavy,
                tertiary = PokeRed,
                background = PokeNavy,
                surface = PokeNavySoft,
                onSurface = PokeWhite,
                onBackground = PokeWhite,
                surfaceVariant = PokePanelLight,
                onSurfaceVariant = PokeMuted
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF061323), Color(0xFF0A1D34), Color(0xFF102947))
                        )
                    )
            ) {
                PokeTopBar(
                    username = account?.username?.takeIf { it.isNotBlank() } ?: "Тренер",
                    onProfile = ::openProfile
                )
                AnimatedContent(
                    targetState = selectedTab,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    transitionSpec = { fadeIn(tween(190)) togetherWith fadeOut(tween(120)) },
                    label = "PokeWorld page transition"
                ) { tab ->
                    when (tab) {
                        PokeTab.HOME -> PokeHomePage(
                            username = account?.username?.takeIf { it.isNotBlank() } ?: "Тренер",
                            installed = installedPack != null,
                            installing = isInstalling,
                            effectsEnabled = animatedEffectsEnabled,
                            onPlay = {
                                if (installedPack != null) {
                                    VersionsManager.saveVersion(installedPack, refresh = false)
                                    onLaunchGame(installedPack)
                                } else showInstallConfirmation = true
                            },
                            onInstall = { showInstallConfirmation = true },
                            onDownloads = { selectedTab = PokeTab.DOWNLOADS }
                        )
                        PokeTab.DOWNLOADS -> PokeDownloadsPage(
                            installed = installedPack != null,
                            installing = isInstalling,
                            progress = installProgress,
                            status = installStatus,
                            error = installError,
                            onOpenGameFiles = { backStackViewModel.navigateToDownload() },
                            onInstall = { showInstallConfirmation = true },
                            onPlay = {
                                if (installedPack != null) {
                                    VersionsManager.saveVersion(installedPack, refresh = false)
                                    onLaunchGame(installedPack)
                                }
                            },
                            onRetry = { showInstallConfirmation = true }
                        )
                        PokeTab.NEWS -> PokeNewsPage(
                            onOpenProject = { onOpenLink("https://github.com/kanksatrriel-creator/PokeWorld-66") },
                            onOpenReleases = { onOpenLink("https://github.com/kanksatrriel-creator/PokeWorld-66/releases") }
                        )
                        PokeTab.SETTINGS -> PokeSettingsPage(
                            musicEnabled = musicEnabled,
                            onMusicChange = { musicEnabled = it },
                            animatedEffectsEnabled = animatedEffectsEnabled,
                            onAnimatedEffectsChange = { animatedEffectsEnabled = it },
                            performancePresetApplied = performancePresetApplied,
                            onApplyPerformancePreset = {
                                RendererSettings.renderer.save(MobileGluesRenderer.getUniqueIdentifier())
                                RendererSettings.resolutionRule.save(ResolutionRule.PERCENTAGE)
                                RendererSettings.resolutionRatio.save(80)
                                RendererSettings.sustainedPerformance.save(true)
                                performancePresetApplied = true
                            },
                            onProfile = ::openProfile,
                            onGameSettings = { openSettings(NormalNavKey.Settings.Game) },
                            onRendererSettings = { openSettings(NormalNavKey.Settings.Renderer) },
                            onControlSettings = { openSettings(NormalNavKey.Settings.Control) },
                            onGamepadSettings = { openSettings(NormalNavKey.Settings.Gamepad) },
                            onJavaSettings = { openSettings(NormalNavKey.Settings.JavaManager) },
                            onControlManager = { openSettings(NormalNavKey.Settings.ControlManager) },
                            onAboutSettings = { openSettings(NormalNavKey.Settings.AboutInfo) },
                            onLauncherSettings = { openSettings(NormalNavKey.Settings.Launcher) }
                        )
                    }
                }
                PokeBottomNavigation(
                    selected = selectedTab,
                    onSelect = { selectedTab = it }
                )
            }
        }
    }

    if (showInstallConfirmation) {
        MaterialTheme(
            colorScheme = darkColorScheme(
                primary = PokeCyan,
                onPrimary = PokeNavy,
                surface = PokeNavySoft,
                onSurface = PokeWhite
            )
        ) {
            AlertDialog(
                onDismissRequest = { showInstallConfirmation = false },
                containerColor = PokeNavySoft,
                titleContentColor = PokeWhite,
                textContentColor = PokeMuted,
                title = { Text("Установить POKE WORLD?") },
                text = {
                    Text(
                        "Загрузится официальная сборка POKE WORLD для Minecraft 1.21.1. " +
                            "Понадобится дополнительное место для распаковки. Лучше использовать Wi-Fi."
                    )
                },
                confirmButton = {
                    TextButton(onClick = ::startInstallation) {
                        Text("УСТАНОВИТЬ", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showInstallConfirmation = false }) {
                        Text("ПОЗЖЕ")
                    }
                }
            )
        }
    }
}

@Composable
private fun PokeTopBar(username: String, onProfile: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .background(Brush.horizontalGradient(listOf(Color(0xFF071426), Color(0xFF102844))))
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(R.drawable.poke_world_icon),
            contentDescription = "POKE WORLD",
            modifier = Modifier.size(42.dp).clip(RoundedCornerShape(13.dp))
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text("POKE WORLD", color = PokeWhite, fontSize = 17.sp,
                fontWeight = FontWeight.Black, letterSpacing = 1.4.sp)
            Text("ТРЕНЕРСКАЯ СТАНЦИЯ  •  ANDROID", color = PokeCyan,
                fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        }
        Row(
            modifier = Modifier.clip(CircleShape).background(PokePanel)
                .clickable(onClick = onProfile).padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(7.dp).background(Color(0xFF67E6A7), CircleShape))
            Spacer(Modifier.width(7.dp))
            Text(username, color = PokeWhite, fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun PokeHomePage(
    username: String,
    installed: Boolean,
    installing: Boolean,
    onPlay: () -> Unit,
    onInstall: () -> Unit,
    onDownloads: () -> Unit,
    effectsEnabled: Boolean
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val compact = maxWidth < 690.dp
        if (compact) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PokeHeroCard(username, Modifier.fillMaxWidth().heightIn(min = 260.dp, max = 390.dp), true, effectsEnabled)
                PokeGameStatusRow(installed, installing)
                PokeActionButtons(installed, installing, onPlay, onInstall, onDownloads)
            }
        } else {
            Row(
                Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PokeHeroCard(username, Modifier.weight(1.35f).fillMaxHeight(), false, effectsEnabled)
                Column(
                    Modifier.weight(0.9f).fillMaxHeight().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("ТВОЁ ПРИКЛЮЧЕНИЕ\nНАЧИНАЕТСЯ ЗДЕСЬ",
                        color = PokeWhite, fontSize = 23.sp, fontWeight = FontWeight.Black)
                    Spacer(Modifier.height(8.dp))
                    Text("Собирай команду, исследуй мир и отправляйся навстречу новым открытиям.",
                        color = PokeMuted, fontSize = 12.sp)
                    Spacer(Modifier.height(16.dp))
                    PokeGameStatusRow(installed, installing)
                    Spacer(Modifier.height(12.dp))
                    PokeActionButtons(installed, installing, onPlay, onInstall, onDownloads)
                }
            }
        }
    }
}

@Composable
private fun PokeHeroCard(
    username: String,
    modifier: Modifier = Modifier,
    compact: Boolean,
    effectsEnabled: Boolean
) {
    val aura = if (effectsEnabled) {
        val transition = rememberInfiniteTransition(label = "Lucario aura")
        val animatedAura by transition.animateFloat(
            initialValue = 0.25f, targetValue = 0.72f,
            animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing)),
            label = "Aura glow"
        )
        animatedAura
    } else {
        0.35f
    }
    Box(
        modifier.clip(RoundedCornerShape(28.dp))
            .background(PokeNavySoft)
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(Color(0x8879D9F3), Color(0x337CE2F2), Color(0x66FFD16C))
                ),
                RoundedCornerShape(28.dp)
            )
    ) {
        Image(
            painter = painterResource(R.drawable.pokeworld_winter_background),
            contentDescription = "Лукарио в зимнем мире POKE WORLD",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color(0x22101C33),
                    0.52f to Color(0x33101C33),
                    1f to Color(0xF2071728)
                )
            )
        )
        if (effectsEnabled) PokeSnowLayer(Modifier.fillMaxSize(), 0.75f)
        Box(
            Modifier.align(Alignment.TopStart).padding(14.dp)
                .clip(CircleShape).background(Color(0xC9081A30))
                .padding(horizontal = 11.dp, vertical = 7.dp)
        ) {
            Text("✦  МИР ПОКЕМОНОВ", color = PokeGold,
                fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
        }
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                color = PokeCyan.copy(alpha = aura * 0.14f),
                radius = size.minDimension * 0.34f,
                center = Offset(size.width * 0.72f, size.height * 0.53f),
                style = Stroke(width = 18f)
            )
        }
        Column(
            Modifier.align(Alignment.BottomStart).fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xF0081728))))
                .padding(horizontal = 18.dp, vertical = if (compact) 18.dp else 22.dp)
        ) {
            Text("POKE WORLD", color = PokeWhite,
                fontSize = if (compact) 26.sp else 31.sp,
                fontWeight = FontWeight.Black, letterSpacing = 1.6.sp)
            Text(
                "ПРИКЛЮЧЕНИЕ ЖДЁТ, $username",
                color = PokeCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                letterSpacing = 1.1.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            Modifier.align(Alignment.TopEnd).padding(14.dp).size(46.dp)
                .clip(CircleShape).background(Color(0xA60A1C30)),
            contentAlignment = Alignment.Center
        ) {
            Text("✦", color = PokeGold, fontSize = 21.sp)
        }
    }
}

@Composable
private fun PokeGameStatusRow(installed: Boolean, installing: Boolean) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PokeStatusPill(Modifier.weight(1f), "MINECRAFT", "1.21.1", PokeCyan)
        PokeStatusPill(Modifier.weight(1f), "MOD LOADER", "FABRIC", PokeGold)
        PokeStatusPill(
            Modifier.weight(1f), "СБОРКА",
            when { installing -> "УСТАНОВКА"; installed -> "ГОТОВА"; else -> "НЕ УСТАНОВЛЕНА" },
            if (installed) Color(0xFF71E0A6) else PokeRed
        )
    }
}

@Composable
private fun PokeStatusPill(modifier: Modifier, top: String, bottom: String, accent: Color) {
    Column(
        modifier.clip(RoundedCornerShape(15.dp)).background(PokePanel)
            .border(1.dp, accent.copy(alpha = 0.26f), RoundedCornerShape(15.dp))
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(top, color = PokeMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
        Text(bottom, color = accent, fontSize = 10.sp,
            fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun PokeActionButtons(
    installed: Boolean,
    installing: Boolean,
    onPlay: () -> Unit,
    onInstall: () -> Unit,
    onDownloads: () -> Unit
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Button(
            onClick = if (installed) onPlay else onInstall,
            enabled = !installing,
            modifier = Modifier.fillMaxWidth().height(54.dp)
                .shadow(12.dp, RoundedCornerShape(18.dp), ambientColor = PokeCyan.copy(alpha = 0.2f)),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PokeCyan, contentColor = PokeNavy,
                disabledContainerColor = PokePanelLight, disabledContentColor = PokeMuted
            )
        ) {
            Text(
                if (installing) "УСТАНОВКА…" else if (installed) "▶  ИГРАТЬ" else "↓  УСТАНОВИТЬ СБОРКУ",
                fontSize = 14.sp, fontWeight = FontWeight.Black, letterSpacing = 1.1.sp
            )
        }
        Button(
            onClick = onDownloads,
            modifier = Modifier.fillMaxWidth().height(46.dp),
            shape = RoundedCornerShape(15.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PokePanelLight,
                contentColor = PokeWhite
            )
        ) {
            Text("ФАЙЛЫ И ЗАГРУЗКИ", fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun PokeDownloadsPage(
    installed: Boolean,
    installing: Boolean,
    progress: Float,
    status: String,
    error: String?,
    onOpenGameFiles: () -> Unit,
    onInstall: () -> Unit,
    onPlay: () -> Unit,
    onRetry: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        PokePageHeading("ЦЕНТР УПРАВЛЕНИЯ", "Загрузки и установка",
            "Все этапы подготовки POKE WORLD в одном месте.")
        PokeInfoCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(R.drawable.pokeworld_winter_background),
                    contentDescription = null, contentScale = ContentScale.Crop,
                    modifier = Modifier.size(90.dp).clip(RoundedCornerShape(18.dp))
                )
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("POKE WORLD", color = PokeWhite, fontSize = 17.sp, fontWeight = FontWeight.Black)
                    Text("Minecraft 1.21.1 • Fabric • Cobblemon", color = PokeMuted, fontSize = 10.sp)
                    Spacer(Modifier.height(7.dp))
                    PokeMiniBadge(
                        when { installing -> "В ПРОЦЕССЕ"; installed -> "УСТАНОВЛЕНА"; else -> "ГОТОВА К УСТАНОВКЕ" },
                        if (installed) Color(0xFF71E0A6) else PokeGold
                    )
                }
            }
        }
        PokeInfoCard {
            Text("СОСТОЯНИЕ СБОРКИ", color = PokeCyan, fontSize = 10.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.height(10.dp))
            when {
                installing -> {
                    val progressLabel = (progress * 100f).toInt().toString() + "%"
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(progressLabel, color = PokeWhite, fontSize = 29.sp, fontWeight = FontWeight.Black)
                        Spacer(Modifier.weight(1f))
                        Text("ВЫПОЛНЯЕТСЯ", color = PokeGold, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(9.dp))
                    LinearProgressIndicator(
                        progress = { progress }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                        color = PokeCyan, trackColor = Color(0xFF28425E)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(status.ifBlank { "Подготавливаем файлы…" }, color = PokeMuted, fontSize = 11.sp)
                }
                error != null -> {
                    Text("Не удалось завершить установку", color = PokeRed, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(5.dp))
                    Text(error, color = PokeMuted, fontSize = 11.sp)
                    Spacer(Modifier.height(12.dp))
                    PokePrimaryAction("ПОВТОРИТЬ УСТАНОВКУ", onRetry)
                }
                installed -> {
                    Text("Сборка готова к запуску", color = Color(0xFF71E0A6), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(5.dp))
                    Text("Файлы POKE WORLD обнаружены. Можно переходить в игру.", color = PokeMuted, fontSize = 11.sp)
                    Spacer(Modifier.height(12.dp))
                    PokePrimaryAction("ЗАПУСТИТЬ ИГРУ", onPlay)
                }
                else -> {
                    Text("Сборка ещё не установлена", color = PokeWhite, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(5.dp))
                    Text(
                        "Установщик загрузит архив, проверит контрольную сумму и распакует файлы в папку игры.",
                        color = PokeMuted, fontSize = 11.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    PokePrimaryAction("СКАЧАТЬ И УСТАНОВИТЬ", onInstall)
                }
            }
        }
        PokeInfoCard {
            Text("ДРУГИЕ ИГРОВЫЕ ФАЙЛЫ", color = PokeCyan, fontSize = 10.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.height(6.dp))
            Text(
                "Нужна отдельная версия Minecraft, Java или дополнительные игровые компоненты? Открой встроенный менеджер загрузок.",
                color = PokeMuted,
                fontSize = 11.sp
            )
            Spacer(Modifier.height(10.dp))
            PokeSecondaryAction("ОТКРЫТЬ МЕНЕДЖЕР ИГРОВЫХ ФАЙЛОВ", onOpenGameFiles)
        }

        PokeInfoCard {
            Text("КАК ПРОХОДИТ УСТАНОВКА", color = PokeCyan, fontSize = 10.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.height(9.dp))
            PokeStepRow("01", "Загрузка", "Получение архива сборки")
            PokeStepRow("02", "Проверка", "Контрольная сумма SHA-256")
            PokeStepRow("03", "Распаковка", "Размещение игровых файлов")
            PokeStepRow("04", "Подготовка", "Обновление списка версий")
        }
    }
}

@Composable
private fun PokeNewsPage(onOpenProject: () -> Unit, onOpenReleases: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        PokePageHeading("ДОРОЖНЫЙ ЖУРНАЛ", "Новости POKE WORLD",
            "Следи за развитием проекта и выходом обновлений.")
        PokeInfoCard {
            PokeMiniBadge("ПРОЕКТ В РАЗРАБОТКЕ", PokeGold)
            Spacer(Modifier.height(10.dp))
            Text("Мы создаём мобильный мир покемонов", color = PokeWhite,
                fontSize = 18.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.height(7.dp))
            Text(
                "POKE WORLD объединяет Minecraft, Cobblemon и отдельный Android-лаунчер. " +
                    "Здесь будут появляться новости о новых функциях, тестировании и обновлениях.",
                color = PokeMuted, fontSize = 12.sp
            )
            Spacer(Modifier.height(14.dp))
            PokeSecondaryAction("ОТКРЫТЬ ПРОЕКТ НА GITHUB", onOpenProject)
        }
        PokeInfoCard {
            Text("ОБНОВЛЕНИЯ", color = PokeCyan, fontSize = 10.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.height(8.dp))
            Text("История релизов", color = PokeWhite, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text("Проверяй опубликованные версии сборки и изменения.", color = PokeMuted, fontSize = 11.sp)
            Spacer(Modifier.height(12.dp))
            PokeSecondaryAction("ПОСМОТРЕТЬ РЕЛИЗЫ", onOpenReleases)
        }
    }
}

@Composable
private fun PokeSettingsPage(
    musicEnabled: Boolean,
    onMusicChange: (Boolean) -> Unit,
    animatedEffectsEnabled: Boolean,
    onAnimatedEffectsChange: (Boolean) -> Unit,
    performancePresetApplied: Boolean,
    onApplyPerformancePreset: () -> Unit,
    onProfile: () -> Unit,
    onGameSettings: () -> Unit,
    onRendererSettings: () -> Unit,
    onControlSettings: () -> Unit,
    onGamepadSettings: () -> Unit,
    onJavaSettings: () -> Unit,
    onControlManager: () -> Unit,
    onAboutSettings: () -> Unit,
    onLauncherSettings: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        PokePageHeading("ЦЕНТР ТРЕНЕРА", "Настройки",
            "Управляй профилем, игрой и самим лаунчером.")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PokeSettingTile(Modifier.weight(1f), "◉", "Профиль", "Никнейм и скин", onProfile)
            PokeSettingTile(Modifier.weight(1f), "⚙", "Игра", "Память и запуск", onGameSettings)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PokeSettingTile(Modifier.weight(1f), "✧", "Графика", "MobileGlues", onRendererSettings)
            PokeSettingTile(Modifier.weight(1f), "⌖", "Управление", "Кнопки и тач", onControlSettings)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PokeSettingTile(Modifier.weight(1f), "⌁", "Геймпад", "Подключённые контроллеры", onGamepadSettings)
            PokeSettingTile(Modifier.weight(1f), "J", "Java", "Среда выполнения", onJavaSettings)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PokeSettingTile(Modifier.weight(1f), "▤", "Управление", "Профили кнопок", onControlManager)
            PokeSettingTile(Modifier.weight(1f), "ⓘ", "О проекте", "Версия и лицензии", onAboutSettings)
        }
        PokeInfoCard {
            Text("ЛАУНЧЕР", color = PokeCyan, fontSize = 10.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.height(8.dp))
            PokeSettingRow("Звук главного экрана", "Музыка POKE WORLD", musicEnabled, onMusicChange)
            PokeSettingRow(
                "Анимированный фон",
                "Снег и свечение на главном экране",
                animatedEffectsEnabled,
                onAnimatedEffectsChange
            )
            PokeSecondaryAction("ОТКРЫТЬ НАСТРОЙКИ ЛАУНЧЕРА", onLauncherSettings)
        }
        PokeInfoCard {
            PokeMiniBadge("MALI-G925 • BALANCED", PokeCyan)
            Spacer(Modifier.height(8.dp))
            Text(
                "Профиль производительности",
                color = PokeWhite,
                fontSize = 16.sp,
                fontWeight = FontWeight.Black
            )
            Text(
                "MobileGlues • OpenGL 4.0 • 80% разрешения • устойчивый режим",
                color = PokeMuted,
                fontSize = 10.sp
            )
            Spacer(Modifier.height(10.dp))
            PokePrimaryAction(
                if (performancePresetApplied) "ПРОФИЛЬ ПРИМЕНЁН" else "ПРИМЕНИТЬ СБАЛАНСИРОВАННЫЙ ПРОФИЛЬ",
                onApplyPerformancePreset
            )
            Spacer(Modifier.height(5.dp))
            Text(
                "Профиль меняет глобальные параметры рендерера для игр в лаунчере. FSR и экспериментальные расширения не включаются автоматически.",
                color = PokeMuted,
                fontSize = 10.sp
            )
        }
        PokeInfoCard {
            Text("ГРАФИЧЕСКИЙ ДВИЖОК", color = PokeCyan, fontSize = 10.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.height(5.dp))
            Text("MobileGlues", color = PokeWhite, fontSize = 17.sp, fontWeight = FontWeight.Black)
            Text(
                "Переход открывает штатные параметры рендерера. Лаунчер не меняет драйвер и не сбрасывает графические настройки автоматически.",
                color = PokeMuted, fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun PokeBottomNavigation(selected: PokeTab, onSelect: (PokeTab) -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0D2943), Color(0xFF071426))
                )
            )
            .border(
                1.dp,
                Brush.horizontalGradient(
                    listOf(Color.Transparent, Color(0x555DCBEA), Color.Transparent)
                ),
                RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
            )
            .padding(horizontal = 9.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        PokeNavItem("Главная", "⌂", selected == PokeTab.HOME, Modifier.weight(1f)) { onSelect(PokeTab.HOME) }
        PokeNavItem("Загрузки", "↓", selected == PokeTab.DOWNLOADS, Modifier.weight(1f)) { onSelect(PokeTab.DOWNLOADS) }
        PokeNavItem("Новости", "✦", selected == PokeTab.NEWS, Modifier.weight(1f)) { onSelect(PokeTab.NEWS) }
        PokeNavItem("Настройки", "⚙", selected == PokeTab.SETTINGS, Modifier.weight(1f)) { onSelect(PokeTab.SETTINGS) }
    }
}

@Composable
private fun PokeNavItem(
    title: String,
    glyph: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier.clip(RoundedCornerShape(15.dp))
            .background(if (selected) Color(0xFF173B59) else Color.Transparent)
            .clickable(onClick = onClick).padding(vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(glyph, color = if (selected) PokeCyan else PokeMuted,
            fontSize = 19.sp, fontWeight = FontWeight.Black)
        Text(title, color = if (selected) PokeWhite else PokeMuted,
            fontSize = 9.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
        Box(
            Modifier.padding(top = 2.dp).width(18.dp).height(2.dp)
                .clip(CircleShape)
                .background(if (selected) PokeCyan else Color.Transparent)
        )
    }
}

@Composable
private fun PokePageHeading(eyebrow: String, title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(eyebrow, color = PokeGold, fontSize = 9.sp,
            fontWeight = FontWeight.Black, letterSpacing = 1.4.sp)
        Text(title, color = PokeWhite, fontSize = 24.sp, fontWeight = FontWeight.Black)
        Text(subtitle, color = PokeMuted, fontSize = 11.sp)
    }
}

@Composable
private fun PokeInfoCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(21.dp))
            .background(Brush.linearGradient(listOf(Color(0xE91A3A59), Color(0xE9102944))))
            .border(1.dp, Color(0x3348BDE0), RoundedCornerShape(21.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        content = content
    )
}

@Composable
private fun PokeMiniBadge(label: String, accent: Color) {
    Box(Modifier.clip(CircleShape).background(accent.copy(alpha = 0.13f))
        .padding(horizontal = 10.dp, vertical = 5.dp)) {
        Text(label, color = accent, fontSize = 8.sp,
            fontWeight = FontWeight.Black, letterSpacing = 0.7.sp)
    }
}

@Composable
private fun PokePrimaryAction(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick, modifier = Modifier.fillMaxWidth().height(48.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = PokeCyan, contentColor = PokeNavy)
    ) {
        Text(label, fontWeight = FontWeight.Black, fontSize = 11.sp, letterSpacing = 0.7.sp)
    }
}

@Composable
private fun PokeSecondaryAction(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick, modifier = Modifier.fillMaxWidth().height(44.dp),
        shape = RoundedCornerShape(13.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF294766), contentColor = PokeWhite)
    ) {
        Text(label, fontWeight = FontWeight.Bold, fontSize = 10.sp)
    }
}

@Composable
private fun PokeStepRow(number: String, title: String, description: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(30.dp).clip(CircleShape).background(Color(0xFF244966)),
            contentAlignment = Alignment.Center
        ) {
            Text(number, color = PokeCyan, fontSize = 9.sp, fontWeight = FontWeight.Black)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = PokeWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(description, color = PokeMuted, fontSize = 9.sp)
        }
        Text("›", color = PokeGold, fontSize = 22.sp)
    }
}

@Composable
private fun PokeSettingTile(
    modifier: Modifier = Modifier,
    symbol: String,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Column(
        modifier.clip(RoundedCornerShape(18.dp))
            .background(Brush.linearGradient(listOf(Color(0xE91A3B5A), Color(0xE90E263E))))
            .border(1.dp, Color(0x2E69DDF2), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick).padding(13.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(symbol, color = PokeCyan, fontSize = 22.sp, fontWeight = FontWeight.Black)
        Text(title, color = PokeWhite, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Text(subtitle, color = PokeMuted, fontSize = 9.sp)
    }
}

@Composable
private fun PokeSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .clickable { onCheckedChange(!checked) }.padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = PokeWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = PokeMuted, fontSize = 10.sp)
        }
        Box(
            Modifier.size(width = 42.dp, height = 24.dp).clip(CircleShape)
                .background(if (checked) PokeCyan else Color(0xFF344C64)).padding(3.dp),
            contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
        ) {
            Box(Modifier.size(18.dp).background(if (checked) PokeNavy else PokeMuted, CircleShape))
        }
    }
}

private data class PokeSnowflake(
    val x: Float,
    val y: Float,
    val speed: Float,
    val phase: Float,
    val radius: Float,
    val alpha: Float
)

private data class PokeSnowSpark(
    val x: Float,
    val y: Float,
    val phase: Float
)

@Composable
private fun PokeSnowLayer(modifier: Modifier = Modifier, intensity: Float = 1f) {
    val flakes = remember(intensity) {
        List(14) { index ->
            PokeSnowflake(
                x = ((index * 43 + 17) % 101) / 101f,
                y = ((index * 67 + 13) % 97) / 97f,
                speed = 0.32f + (index % 4) * 0.08f,
                phase = index * 1.3f,
                radius = (1.2f + (index % 4) * 0.65f) * intensity,
                alpha = (0.20f + (index % 4) * 0.07f) * intensity
            )
        }
    }
    val sparks = remember(intensity) {
        List(3) { index ->
            PokeSnowSpark(
                x = 0.16f + index * 0.17f,
                y = 0.18f + ((index * 23) % 67) / 100f,
                phase = index * 2f
            )
        }
    }
    val transition = rememberInfiniteTransition(label = "PokeWorld snow")
    val phase by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(18000, easing = LinearEasing)),
        label = "Snow phase"
    )
    Canvas(modifier) {
        flakes.forEach { flake ->
            val sway = sin((phase * 6.28318f) + flake.phase) * 0.018f
            val x = ((flake.x + sway + 1f) % 1f) * size.width
            val y = ((flake.y + phase * flake.speed) % 1f) * size.height
            drawCircle(
                Color.White.copy(alpha = flake.alpha),
                flake.radius,
                Offset(x, y)
            )
        }
        sparks.forEach { spark ->
            val x = size.width * spark.x
            val y = size.height * spark.y
            val pulse = (sin(phase * 6.28318f + spark.phase) + 1f) * 0.5f
            val glow = Color(0xFFFFE6A4).copy(alpha = 0.13f + pulse * 0.25f)
            val length = (3f + pulse * 4f) * intensity
            drawLine(glow, Offset(x - length, y), Offset(x + length, y), strokeWidth = 1.2f)
            drawLine(glow, Offset(x, y - length), Offset(x, y + length), strokeWidth = 1.2f)
            drawCircle(glow, 1.5f, Offset(x, y))
        }
    }
}
