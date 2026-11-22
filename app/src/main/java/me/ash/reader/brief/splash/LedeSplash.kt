package me.ash.reader.brief.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import me.ash.reader.R

/**
 * Lede: the start-up splash. The Lede mark (the L and its lines) where the system splash left it,
 * which grows a little and fades away to show the app.
 */
@Composable
fun LedeSplash(onFinished: () -> Unit, modifier: Modifier = Modifier) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(durationMillis = 520, delayMillis = 120))
        onFinished()
    }
    Box(
        modifier.fillMaxSize().graphicsLayer { alpha = 1f - progress.value }.background(MaterialTheme.colorScheme.surface),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_launcher_splash_screen),
            contentDescription = null,
            modifier = Modifier.size(216.dp).graphicsLayer {
                val s = 1f + 0.15f * progress.value
                scaleX = s; scaleY = s
            },
        )
    }
}
