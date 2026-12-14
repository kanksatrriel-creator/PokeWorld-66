/*
 * Zalith Launcher 2
 * Copyright (C) 2025-2026 MovTery <movtery228@qq.com> and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/gpl-3.0.txt>.
 */

package com.movtery.zalithlauncher.ui.screens.content

import androidx.compose.runtime.Composable
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.ui.guide.GuideKeys
import com.movtery.zalithlauncher.viewmodel.ScreenBackStackViewModel

/**
 * POKE WORLD branded launcher home.
 *
 * The launch callback is kept unchanged so the original Zalith account checks,
 * launch flow and renderer selection remain the single game-launch path.
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun LauncherScreen(
    backStackViewModel: ScreenBackStackViewModel,
    navigateToVersions: (Version) -> Unit,
    onLaunchGame: (Version?) -> Unit,
    onQuickPlayServer: (Version?, String) -> Unit,
    onOpenLink: (String) -> Unit,
    startGuideOnce: (GuideKeys.Keys) -> Unit,
) {
    PokeWorldHomeScreen(
        backStackViewModel = backStackViewModel,
        onLaunchGame = onLaunchGame,
        onOpenLink = onOpenLink
    )
}
