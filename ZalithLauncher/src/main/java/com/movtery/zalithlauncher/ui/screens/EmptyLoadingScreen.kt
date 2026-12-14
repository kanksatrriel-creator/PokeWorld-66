package com.movtery.zalithlauncher.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import com.movtery.zalithlauncher.R

@Composable
fun EmptyLoadingScreen(
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxSize()
    ) {
        Image(
            modifier = Modifier.fillMaxSize(),
            painter = painterResource(R.drawable.pokeworld_winter_background),
            contentDescription = null,
            contentScale = ContentScale.Crop
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xB8061421),
                            Color(0x4A061626),
                            Color(0xD9061421)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Image(
                modifier = Modifier
                    .width(72.dp)
                    .height(72.dp),
                painter = painterResource(R.drawable.pokeworld_splash_mark),
                contentDescription = null
            )

            Text(
                text = "POKE WORLD",
                color = Color(0xFFF5FBFF),
                fontSize = 34.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 3.sp
            )

            Text(
                text = "ТРЕНЕРСКАЯ СТАНЦИЯ",
                color = Color(0xFF42D4E1),
                style = MaterialTheme.typography.labelLarge,
                letterSpacing = 2.sp
            )

            Spacer(modifier = Modifier.height(18.dp))

            LinearProgressIndicator(
                modifier = Modifier
                    .width(224.dp)
                    .height(5.dp),
                color = Color(0xFF36D4E2),
                trackColor = Color(0x774D91A8)
            )

            Text(
                text = "Подготавливаем ваше приключение",
                color = Color(0xFFD0E4ED),
                style = MaterialTheme.typography.labelMedium
            )
        }

        Text(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 20.dp),
            text = "ANDROID  •  MINECRAFT 1.21.1",
            color = Color(0xFFA8C3D0),
            style = MaterialTheme.typography.labelSmall,
            letterSpacing = 1.5.sp
        )
    }
}
