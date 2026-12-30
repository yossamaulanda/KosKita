package com.koskita.app.ui.screens.auth

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.koskita.app.ui.components.LogoMark
import com.koskita.app.ui.theme.KosGreen
import com.koskita.app.ui.theme.KosGreenDark
import com.koskita.app.ui.theme.KosGreenLight
import com.koskita.app.ui.theme.KosWhite
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first

@Composable
fun SplashScreen(
    isReady: StateFlow<Boolean>,
    onFinished: () -> Unit
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(700))
        delay(600)
        isReady.first { it }
        onFinished()
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(KosGreen, KosGreenDark))),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .alpha(progress.value)
                .scale(0.85f + 0.15f * progress.value)
        ) {
            Box(
                modifier = Modifier
                    .background(KosWhite.copy(alpha = 0.12f), MaterialTheme.shapes.extraLarge)
                    .padding(16.dp)
            ) { LogoMark(size = 88.dp) }
            Spacer(Modifier.height(24.dp))
            Text("KosKita", style = MaterialTheme.typography.displaySmall, color = KosWhite, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text("Cari kos tanpa takut tertipu.", style = MaterialTheme.typography.bodyLarge, color = KosGreenLight)
        }
    }
}
