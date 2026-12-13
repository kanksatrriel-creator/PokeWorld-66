/*
 * POKE WORLD Launcher
 * Based on Zalith Launcher 2. Original project copyright belongs to its authors.
 * Licensed under the GNU General Public License v3.0 or later.
 */

package com.movtery.zalithlauncher.ui.screens.content

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import android.content.Context
import android.media.MediaPlayer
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.blur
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

private val PokeWorldNavy = Color(0xFF101A2B)
private val PokeWorldBlue = Color(0xFF1E3553)
private val PokeWorldGold = Color(0xFFFFC94F)
private val PokeWorldWhite = Color(0xFFF7F8FC)

@Composable
fun PokeWorldHomeScreen(
    backStackViewModel: ScreenBackStackViewModel,
    onLaunchGame: (Version?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val versions by VersionsManager.versions.collectAsStateWithLifecycle()
    val account by AccountsManager.currentAccountFlow.collectAsStateWithLifecycle()
    val preferences = remember(context) { context.getSharedPreferences("poke_world_ui", Context.MODE_PRIVATE) }
    var musicEnabled by remember { mutableStateOf(preferences.getBoolean("music_enabled", true)) }
    val musicPlayer = remember { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(context) {
        val player = MediaPlayer.create(context, R.raw.pokeworld_theme)
        musicPlayer.value = player
        player?.isLooping = true
        if (musicEnabled) player?.start()
        onDispose {
            player?.stop()
            player?.release()
            musicPlayer.value = null
        }
    }

    LaunchedEffect(musicEnabled) {
        preferences.edit().putBoolean("music_enabled", musicEnabled).apply()
        musicPlayer.value?.setVolume(if (musicEnabled) 0.75f else 0f, if (musicEnabled) 0.75f else 0f)
        if (musicEnabled && musicPlayer.value?.isPlaying == false) musicPlayer.value?.start()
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
                // The installer registers files on disk. Refresh the observed Zalith
                // version list before enabling the Launch button.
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

    BaseScreen(
        screenKey = NormalNavKey.LauncherMain,
        currentKey = backStackViewModel.mainScreen.currentKey
    ) { _ ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(PokeWorldNavy)
        ) {
            // A soft, enlarged copy fills the landscape side areas without cropping Lucario.
            Image(
                painter = painterResource(R.drawable.pokeworld_winter_background),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(22.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x990B1423))
            )
            // Keep the supplied square artwork intact and fully visible in the foreground.
            Image(
                painter = painterResource(R.drawable.pokeworld_winter_background),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x660B1423),
                                Color(0x22101A2B),
                                Color(0x88101A2B)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                     .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        modifier = Modifier.weight(1f).height(44.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp),
                        onClick = {
                            backStackViewModel.mainScreen.navigateTo(
                                screenKey = NormalNavKey.AccountManager(FirstLoginMenu.NORMAL)
                            )
                        }
                    ) {
                        Text(
                            text = account?.username?.let { "ИГРОК: $it" } ?: "НИК",
                            color = PokeWorldWhite,
                            fontSize = 11.sp,
                            maxLines = 1
                        )
                    }
                    OutlinedButton(
                        modifier = Modifier.weight(0.8f).height(44.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp),
                        onClick = {
                            backStackViewModel.mainScreen.navigateTo(
                                screenKey = NormalNavKey.AccountManager()
                            )
                        }
                    ) {
                        Text("СКИН", color = PokeWorldWhite, fontSize = 11.sp)
                    }
                    OutlinedButton(
                        modifier = Modifier.weight(1f).height(44.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp),
                        onClick = {
                            backStackViewModel.mainScreen.removeAndNavigateTo(
                                removes = backStackViewModel.clearBeforeNavKeys,
                                screenKey = backStackViewModel.settingsScreen
                            )
                        }
                    ) {
                        Text("НАСТРОЙКИ", color = PokeWorldWhite, fontSize = 11.sp)
                    }
                    TextButton(
                        onClick = { musicEnabled = !musicEnabled },
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp)
                    ) {
                        Text(if (musicEnabled) "♫ ВКЛ" else "♫ ВЫКЛ", color = PokeWorldGold, fontSize = 11.sp)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(0.72f),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0x99101A2B)),
                    border = BorderStroke(1.5.dp, Color(0xBBFFC94F))
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "✦  POKE WORLD  ✦",
                            color = PokeWorldGold,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 2.sp,
                            lineHeight = 42.sp
                        )
                        Text(
                            text = "JAVA EDITION  •  COBBLEMON",
                            color = PokeWorldWhite,
                            style = MaterialTheme.typography.labelLarge,
                            letterSpacing = 1.5.sp
                        )
                        Text(
                            text = "WINTER FESTIVAL",
                            color = Color(0xFFB7DDF5),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 3.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(0.76f),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0x9917263B)
                    ),
                    border = BorderStroke(1.dp, Color(0x557A9BC5))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "ТВОЙ МИР ПОКЕМОНОВ",
                            color = PokeWorldWhite,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Minecraft 1.21.1  •  Fabric  •  Cobblemon",
                            color = Color(0xFFB7C7DE),
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    modifier = Modifier
                        .fillMaxWidth(0.76f)
                        .height(54.dp),
                    enabled = !isInstalling && installedPack == null,
                    onClick = { showInstallConfirmation = true },
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PokeWorldGold,
                        contentColor = PokeWorldNavy,
                        disabledContainerColor = Color(0xFF536176),
                        disabledContentColor = PokeWorldWhite
                    )
                ) {
                    Text(
                        text = when {
                            isInstalling -> "УСТАНОВКА…"
                            installedPack != null -> "СБОРКА УСТАНОВЛЕНА"
                            else -> "УСТАНОВИТЬ"
                        },
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.5.sp
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    modifier = Modifier
                        .fillMaxWidth(0.76f)
                        .height(54.dp),
                    enabled = installedPack != null && !isInstalling,
                    onClick = {
                        installedPack?.let { version ->
                            VersionsManager.saveVersion(version, refresh = false)
                            onLaunchGame(version)
                        }
                    },
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, Color(0xFF9AB2D2)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = PokeWorldWhite,
                        disabledContentColor = Color(0xFF8290A4)
                    )
                ) {
                    Text(
                        text = "ЗАПУСТИТЬ",
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    )
                }

                if (isInstalling) {
                    Spacer(modifier = Modifier.height(18.dp))
                    LinearProgressIndicator(
                        progress = { installProgress },
                        modifier = Modifier.fillMaxWidth(),
                        color = PokeWorldGold,
                        trackColor = Color(0xFF42536A)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = installStatus,
                        color = PokeWorldWhite,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "${(installProgress * 100).toInt()}%",
                        color = PokeWorldGold,
                        style = MaterialTheme.typography.labelMedium
                    )
                } else if (installStatus.isNotBlank()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = installStatus,
                        color = PokeWorldWhite,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center
                    )
                }

                installError?.let { message ->
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = message,
                        color = Color(0xFFFF9A9A),
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))
                Text(
                    text = when {
                        installedPack != null -> "POKE WORLD ГОТОВА К ЗАПУСКУ"
                        isInstalling -> "НЕ ЗАКРЫВАЙ ЛАУНЧЕР ВО ВРЕМЯ УСТАНОВКИ"
                        else -> "СНАЧАЛА УСТАНОВИ СБОРКУ"
                    },
                    color = Color(0xFFB7C7DE),
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 1.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "POKE WORLD LAUNCHER",
                    color = Color(0xFF7F91AA),
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 2.sp
                )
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
