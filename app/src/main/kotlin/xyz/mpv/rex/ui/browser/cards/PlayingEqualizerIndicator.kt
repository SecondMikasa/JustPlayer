package xyz.mpv.rex.ui.browser.cards

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Animated equalizer indicator displayed on playing tracks and videos.
 * When [isPaused] is true, bars settle at a static baseline.
 */
@Composable
fun PlayingEqualizerIndicator(
  isPaused: Boolean,
  modifier: Modifier = Modifier,
  color: Color = MaterialTheme.colorScheme.primary,
  height: Dp = 22.dp,
  barWidth: Dp = 3.5.dp,
  barSpacing: Dp = 2.5.dp,
) {
  val infiniteTransition = rememberInfiniteTransition(label = "PlayingEqualizer")

  val bar1 by infiniteTransition.animateFloat(
    initialValue = 0.25f,
    targetValue = 0.95f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 420, easing = LinearEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "EqBar1",
  )

  val bar2 by infiniteTransition.animateFloat(
    initialValue = 0.85f,
    targetValue = 0.20f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 320, easing = LinearEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "EqBar2",
  )

  val bar3 by infiniteTransition.animateFloat(
    initialValue = 0.35f,
    targetValue = 1.0f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 500, easing = LinearEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "EqBar3",
  )

  val bar4 by infiniteTransition.animateFloat(
    initialValue = 0.90f,
    targetValue = 0.30f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 360, easing = LinearEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "EqBar4",
  )

  Row(
    modifier = modifier.height(height),
    horizontalArrangement = Arrangement.spacedBy(barSpacing),
    verticalAlignment = Alignment.Bottom,
  ) {
    val h1 = if (isPaused) 0.3f else bar1
    val h2 = if (isPaused) 0.6f else bar2
    val h3 = if (isPaused) 0.8f else bar3
    val h4 = if (isPaused) 0.4f else bar4

    listOf(h1, h2, h3, h4).forEach { heightFraction ->
      Box(
        modifier = Modifier
          .width(barWidth)
          .fillMaxHeight(heightFraction)
          .clip(RoundedCornerShape(barWidth / 2))
          .background(color),
      )
    }
  }
}
