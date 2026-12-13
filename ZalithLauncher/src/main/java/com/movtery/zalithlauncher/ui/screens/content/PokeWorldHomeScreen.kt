/*
 * POKE WORLD Launcher
 * Based on Zalith Launcher 2. Original project copyright belongs to its authors.
 * Licensed under the GNU General Public License v3.0 or later.
 */

package com.movtery.zalithlauncher.ui.screens.content

import android.content.Context
import android.media.MediaPlayer
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    val scope = rememberCoroutineScope()
    val versions by VersionsManager.versions.collectAsStateWithLifecycle()
    val account by AccountsManager.currentAccountFlow.collectAsStateWithLifecycle()
    val preferences = remember(context) {
        context.getSharedPreferences("poke_world_ui", Context.MODE_PRIVATE)
    }
    var musicEnabled by remember { mutableStateOf(preferences.getBoolean("music_enabled", true)) }
    val musicPlayer = remember { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(context) {
        val player = MediaPlayer.create(context, R.raw.pokeworld_theme)
        musicPlayer.value = player
        player?.isLooping = true
        if (musicEnabled) player?.start()
        onDispose {
            runCatching { player?.stop() }
            player?.release()
            musicPlayer.value = null
        }
    }

    LaunchedEffect(musicEnabled) {
        preferences.edit().putBoolean("music_enabled", musicEnabled).apply()
        musicPlayer.value?.setVolume(
            if (musicEnabled) 0.75f else 0f,
            if (musicEnabled) 0.75f else 0f
        )
        if (musicEnabled && musicPlayer.value?.isPlaying == false) {
            musicPlayer.value?.start()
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
            // The supplied Lucario winter artwork now fills the entire landscape screen.
            Image(
                painter = painterResource(R.drawable.pokeworld_winter_background),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0f to Color(0xF2081730),
                                0.23f to Color(0xD9081730),
                                0.48f to Color(0x64101C32),
                                1f to Color(0x20101C32)
                            )
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x25101A2B),
                                Color(0x00101A2B),
                                Color(0x6B08152B)
                            )
                        )
                    )
            )

            val sidebarWidth = (maxWidth * 0.225f).coerceIn(154.dp, 220.dp)
            val compactLayout = maxHeight < 380.dp
            val mainContentTopPadding = maxHeight * (if (compactLayout) 0.12f else 0.19f)
            val mainContentBottomPadding = maxHeight * 0.055f

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = 12.dp,
                        top = if (compactLayout) 8.dp else 12.dp,
                        end = 14.dp,
                        bottom = 10.dp
                    ),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Left rail: brand, account, skin, settings, music and the fixed renderer.
                Column(
                    modifier = Modifier
                        .width(sidebarWidth)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.Start
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 8.dp, top = 2.dp, bottom = 12.dp)
                    ) {
                        Text(
                            text = "POKE WORLD",
                            color = PokeWorldWhite,
                            fontSize = if (compactLayout) 20.sp else 23.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.5.sp,
                            lineHeight = 26.sp,
                            maxLines = 1
                        )
                        Text(
                            text = "J A V A   E D I T I O N",
                            color = Color(0xFFD8E9FC),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "WINTER FESTIVAL",
                            color = PokeWorldIce,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp
                        )
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xD9081A33)
                        ),
                        border = BorderStroke(1.2.dp, Color(0xCC49C9FF))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            PokeWorldSidebarItem(
                                icon = R.drawable.ic_person_outlined,
                                label = account?.username?.takeIf { it.isNotBlank() } ?: "Никнейм",
                                onClick = ::openAccountMenu
                            )
                            PokeWorldSidebarDivider()
                            PokeWorldSidebarItem(
                                icon = R.drawable.ic_styler,
                                label = "Скин",
                                onClick = ::openSkinMenu
                            )
                            PokeWorldSidebarDivider()
                            PokeWorldSidebarItem(
                                icon = R.drawable.ic_settings_filled,
                                label = "Настройки",
                                onClick = ::openSettings
                            )
                            PokeWorldSidebarDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_music_note),
                                    contentDescription = null,
                                    tint = PokeWorldWhite,
                                    modifier = Modifier.size(21.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "Музыка",
                                    color = PokeWorldWhite,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = musicEnabled,
                                    onCheckedChange = { musicEnabled = it },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = PokeWorldGold,
                                        uncheckedThumbColor = Color(0xFFD5E3F2),
                                        uncheckedTrackColor = Color(0xFF42536A)
                                    )
                                )
                            }
                            PokeWorldSidebarDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(42.dp)
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_video_settings),
                                    contentDescription = null,
                                    tint = PokeWorldWhite,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(9.dp))
                                Text(
                                    text = "Рендер",
                                    color = PokeWorldWhite,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "MobileGlues",
                                    color = Color(0xFFEAF8FF),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier
                                        .background(
                                            Color(0xFF12385C),
                                            RoundedCornerShape(50)
                                        )
                                        .padding(horizontal = 7.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "◉",
                        color = Color(0x667DCBFA),
                        fontSize = if (compactLayout) 38.sp else 48.sp,
                        fontWeight = FontWeight.Light,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(bottom = 2.dp)
                    )
                }

                // Main content stays in the lower-left of the open artwork, like the approved mockup.
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(
                            start = 4.dp,
                            top = mainContentTopPadding,
                            bottom = mainContentBottomPadding
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth(0.72f)
                            .widthIn(max = 330.dp)
                    ) {
                        Text(
                            text = "ТВОЙ МИР",
                            color = PokeWorldWhite,
                            fontSize = if (compactLayout) 19.sp else 23.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp,
                            lineHeight = 26.sp
                        )
                        Text(
                            text = "ПОКЕМОНОВ",
                            color = PokeWorldGold,
                            fontSize = if (compactLayout) 19.sp else 23.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp,
                            lineHeight = 27.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = Color(0xB20B1A32)
                            ),
                            border = BorderStroke(1.dp, Color(0x447ACBFA))
                        ) {
                            Column(
                                modifier = Modifier.padding(
                                    horizontal = 14.dp,
                                    vertical = 10.dp
                                )
                            ) {
                                Text(
                                    text = "Minecraft 1.21.1",
                                    color = PokeWorldWhite,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(5.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                    PokeWorldTag("Fabric")
                                    PokeWorldTag("Cobblemon")
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth(0.72f)
                            .widthIn(max = 310.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Button(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (compactLayout) 48.dp else 56.dp)
                                .shadow(
                                    elevation = 12.dp,
                                    shape = RoundedCornerShape(22.dp),
                                    ambientColor = PokeWorldGold.copy(alpha = 0.45f),
                                    spotColor = PokeWorldGold.copy(alpha = 0.45f)
                                ),
                            enabled = !isInstalling,
                            onClick = {
                                if (installedPack != null) {
                                    VersionsManager.saveVersion(installedPack, refresh = false)
                                    onLaunchGame(installedPack)
                                } else {
                                    showInstallConfirmation = true
                                }
                            },
                            shape = RoundedCornerShape(22.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PokeWorldGold,
                                contentColor = PokeWorldNavy,
                                disabledContainerColor = Color(0xFF667185),
                                disabledContentColor = PokeWorldWhite
                            )
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_play_arrow_filled),
                                    contentDescription = null,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "ИГРАТЬ",
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.2.sp
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "◉",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        OutlinedButton(
                            modifier = Modifier
                                .fillMaxWidth(0.78f)
                                .height(if (compactLayout) 40.dp else 44.dp),
                            enabled = !isInstalling && installedPack == null,
                            onClick = { showInstallConfirmation = true },
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.2.dp, Color(0xFFD8F1FF)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = PokeWorldWhite,
                                disabledContentColor = Color(0xFFB9C9D9)
                            )
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_download),
                                contentDescription = null,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = when {
                                    isInstalling -> "УСТАНОВКА…"
                                    installedPack != null -> "СБОРКА УСТАНОВЛЕНА"
                                    else -> "УСТАНОВИТЬ СБОРКУ"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                        }

                        if (isInstalling) {
                            LinearProgressIndicator(
                                progress = { installProgress },
                                modifier = Modifier.fillMaxWidth(),
                                color = PokeWorldGold,
                                trackColor = Color(0xFF42536A)
                            )
                            Text(
                                text = "${installStatus}  ${(installProgress * 100).toInt()}%",
                                color = PokeWorldWhite,
                                style = MaterialTheme.typography.bodySmall
                            )
                        } else if (installStatus.isNotBlank()) {
                            Text(
                                text = installStatus,
                                color = PokeWorldWhite,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        installError?.let { message ->
                            Text(
                                text = message,
                                color = Color(0xFFFFA4A4),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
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
