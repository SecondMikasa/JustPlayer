package xyz.mpv.rex.ui.lockedfolder.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import kotlin.math.hypot

/**
 * Interactive 3x3 pattern (diagram) lock canvas.
 * Node indices are 0..8 from top-left to bottom-right.
 */
@Composable
fun PatternLockCanvas(
  onPatternComplete: (List<Int>) -> Unit,
  modifier: Modifier = Modifier,
  isError: Boolean = false,
  enabled: Boolean = true,
) {
  val haptic = LocalHapticFeedback.current
  val selectedNodes = remember { mutableStateListOf<Int>() }
  var currentDragOffset by remember { mutableStateOf<Offset?>(null) }

  val primaryColor = MaterialTheme.colorScheme.primary
  val errorColor = MaterialTheme.colorScheme.error
  val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
  val activeColor = if (isError) errorColor else primaryColor

  Canvas(
    modifier = modifier
      .sizeIn(maxWidth = 300.dp, maxHeight = 300.dp)
      .fillMaxWidth()
      .aspectRatio(1f)
      .pointerInput(enabled) {
        if (!enabled) return@pointerInput
        awaitEachGesture {
          val down = awaitFirstDown(requireUnconsumed = false)
          selectedNodes.clear()
          currentDragOffset = down.position

          val stepX = size.width / 3f
          val stepY = size.height / 3f
          val hitRadius = minOf(stepX, stepY) * 0.34f

          fun nodeCenter(index: Int): Offset {
            val row = index / 3
            val col = index % 3
            return Offset(col * stepX + stepX / 2f, row * stepY + stepY / 2f)
          }

          fun checkHit(pos: Offset) {
            for (i in 0 until 9) {
              if (i in selectedNodes) continue
              val center = nodeCenter(i)
              if (hypot(pos.x - center.x, pos.y - center.y) <= hitRadius) {
                selectedNodes.add(i)
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              }
            }
          }

          checkHit(down.position)

          while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull() ?: break
            if (!change.pressed) {
              change.consume()
              break
            }
            change.consume()
            currentDragOffset = change.position
            checkHit(change.position)
          }

          currentDragOffset = null
          if (selectedNodes.isNotEmpty()) {
            val result = selectedNodes.toList()
            selectedNodes.clear()
            onPatternComplete(result)
          }
        }
      },
  ) {
    val stepX = size.width / 3f
    val stepY = size.height / 3f
    val outerRadius = minOf(stepX, stepY) * 0.22f
    val innerRadius = outerRadius * 0.36f
    val lineStroke = 10f

    fun centerOf(index: Int): Offset {
      val row = index / 3
      val col = index % 3
      return Offset(col * stepX + stepX / 2f, row * stepY + stepY / 2f)
    }

    // Draw connecting lines
    for (i in 0 until selectedNodes.size - 1) {
      drawLine(
        color = activeColor.copy(alpha = 0.75f),
        start = centerOf(selectedNodes[i]),
        end = centerOf(selectedNodes[i + 1]),
        strokeWidth = lineStroke,
        cap = StrokeCap.Round,
      )
    }

    val drag = currentDragOffset
    if (drag != null && selectedNodes.isNotEmpty()) {
      drawLine(
        color = activeColor.copy(alpha = 0.45f),
        start = centerOf(selectedNodes.last()),
        end = drag,
        strokeWidth = lineStroke,
        cap = StrokeCap.Round,
      )
    }

    // Draw 9 nodes
    for (i in 0 until 9) {
      val center = centerOf(i)
      val isSelected = i in selectedNodes
      val nodeColor: Color = if (isSelected) activeColor else inactiveColor

      if (isSelected) {
        drawCircle(
          color = activeColor.copy(alpha = 0.18f),
          radius = outerRadius * 1.25f,
          center = center,
        )
      }

      drawCircle(
        color = nodeColor.copy(alpha = if (isSelected) 0.35f else 0.2f),
        radius = outerRadius,
        center = center,
      )

      drawCircle(
        color = nodeColor,
        radius = if (isSelected) innerRadius * 1.25f else innerRadius,
        center = center,
      )
    }
  }
}
