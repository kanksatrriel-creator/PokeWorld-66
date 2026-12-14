/*
 * Zalith Launcher 2
 * Copyright (C) 2025-2026 MovTery and contributors
 * POKE WORLD loading experience.
 * Licensed under the GNU General Public License v3.0 or later.
 */
package com.movtery.zalithlauncher.ui.screens.splash

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.components.InstallableItem
import com.movtery.zalithlauncher.ui.base.BaseScreen
import com.movtery.zalithlauncher.viewmodel.SplashBackStackViewModel

private val WorldNavy = Color(0xFF071426)
private val WorldPanel = Color(0xE817304B)
private val WorldCyan = Color(0xFF69DDF2)
private val WorldGold = Color(0xFFFFD16C)
private val WorldWhite = Color(0xFFF4FAFF)
private val WorldMuted = Color(0xFFABC4D8)
private val WorldGreen = Color(0xFF71E0A6)
private val WorldRed = Color(0xFFFF6478)

@Composable
fun UnpackScreen(
    items: List<InstallableItem>,
    screenViewModel: SplashBackStackViewModel,
    onAgreeClick: () -> Unit = {}
) {
    BaseScreen(
        screenKey = SplashOperation.Unpacking,
        currentKey = screenViewModel.splashScreen.currentKey
    ) { _ ->
        val states = items.map { item -> item.state.collectAsStateWithLifecycle().value }
        val finishedCount = states.count { it == InstallableItem.State.FINISHED }
        val running = states.any { it == InstallableItem.State.RUNNING }
        val failed = states.any { it == InstallableItem.State.FAILED }
        val pending = states.any {
            it == InstallableItem.State.NOT_STARTED ||
                it == InstallableItem.State.PENDING ||
                it == InstallableItem.State.FAILED
        }
        val progress = if (items.isEmpty()) 1f else finishedCount.toFloat() / items.size.toFloat()

        Row(
            modifier = Modifier.fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF061323), Color(0xFF0A1D34), Color(0xFF102947))
                    )
                )
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(
                modifier = Modifier.weight(0.39f).fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Image(
                        painter = painterResource(R.drawable.pokeworld_winter_background),
                        contentDescription = "POKE WORLD",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(150.dp)
                            .clip(RoundedCornerShape(22.dp))
                    )
                    Text("POKE WORLD", color = WorldWhite, fontSize = 23.sp,
                        fontWeight = FontWeight.Black, letterSpacing = 1.5.sp)
                    Text(
                        if (running) "ГОТОВИМ МИР К ПРИКЛЮЧЕНИЮ" else "ПОДГОТОВКА ПРИЛОЖЕНИЯ",
                        color = WorldCyan, fontSize = 9.sp,
                        fontWeight = FontWeight.Black, letterSpacing = 1.sp
                    )
                    Text(
                        "Распаковываем компоненты лаунчера и игровые зависимости. " +
                            "Не закрывай приложение, пока выполняется подготовка.",
                        color = WorldMuted, fontSize = 11.sp
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                        .background(WorldPanel).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("ГОТОВНОСТЬ", color = WorldMuted, fontSize = 9.sp,
                            fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        Spacer(Modifier.weight(1f))
                        Text("$finishedCount / ${items.size}", color = WorldWhite,
                            fontSize = 14.sp, fontWeight = FontWeight.Black)
                    }
                    LinearProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                        color = WorldCyan,
                        trackColor = Color(0xFF29435E)
                    )
                    Text(
                        when {
                            running -> "Выполняется подготовка файлов…"
                            failed -> "Некоторые компоненты не установились."
                            !pending -> "Все компоненты готовы."
                            else -> "Ожидает запуска подготовки."
                        },
                        color = if (failed) WorldRed else WorldMuted,
                        fontSize = 10.sp
                    )
                    Button(
                        onClick = onAgreeClick,
                        enabled = !running && pending,
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WorldCyan,
                            contentColor = WorldNavy,
                            disabledContainerColor = Color(0xFF29435E),
                            disabledContentColor = WorldMuted
                        )
                    ) {
                        Text(
                            if (failed) "ПОВТОРИТЬ" else if (running) "ВЫПОЛНЯЕТСЯ…" else if (!pending) "ГОТОВО" else "НАЧАТЬ ПОДГОТОВКУ",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.6.sp
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(0.61f).fillMaxHeight()
                    .clip(RoundedCornerShape(22.dp)).background(WorldPanel)
                    .padding(12.dp)
            ) {
                Text("КОМПОНЕНТЫ", color = WorldCyan, fontSize = 10.sp,
                    fontWeight = FontWeight.Black, letterSpacing = 1.2.sp)
                Spacer(Modifier.height(8.dp))
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    items(items) { item -> PokeUnpackTaskItem(item) }
                }
            }
        }
    }
}

@Composable
private fun PokeUnpackTaskItem(item: InstallableItem) {
    val state by item.state.collectAsStateWithLifecycle()
    val message by item.task.taskMessage.collectAsStateWithLifecycle()
    val (label, accent) = when (state) {
        InstallableItem.State.NOT_STARTED -> "ОЖИДАЕТ" to WorldMuted
        InstallableItem.State.PENDING -> "В ОЧЕРЕДИ" to WorldGold
        InstallableItem.State.RUNNING -> "УСТАНОВКА" to WorldCyan
        InstallableItem.State.FINISHED -> "ГОТОВО" to WorldGreen
        InstallableItem.State.FAILED -> "ОШИБКА" to WorldRed
        else -> "ПОДГОТОВКА" to WorldMuted
    }

    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp))
            .background(Color(0xFF102943)).padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(item.name, color = WorldWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            item.summary?.let {
                Text(it, color = WorldMuted, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (state == InstallableItem.State.RUNNING || state == InstallableItem.State.FAILED) {
                message?.let {
                    Text(it, color = accent, fontSize = 9.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        Spacer(Modifier.width(10.dp))
        when (state) {
            InstallableItem.State.RUNNING -> CircularProgressIndicator(
                modifier = Modifier.size(20.dp), color = WorldCyan, strokeWidth = 2.dp
            )
            InstallableItem.State.FINISHED -> Text("✓", color = WorldGreen, fontSize = 18.sp, fontWeight = FontWeight.Black)
            InstallableItem.State.FAILED -> Text("!", color = WorldRed, fontSize = 18.sp, fontWeight = FontWeight.Black)
            else -> Text("•", color = accent, fontSize = 18.sp, fontWeight = FontWeight.Black)
        }
        Spacer(Modifier.width(6.dp))
        Text(label, color = accent, fontSize = 8.sp, fontWeight = FontWeight.Black)
    }
}
