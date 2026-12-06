package xyz.mpv.rex.ui.lockedfolder.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Numeric PIN pad with dot indicators, backspace, submit, and optional biometric trigger.
 */
@Composable
fun PinPadView(
  pin: String,
  onPinChange: (String) -> Unit,
  onSubmit: () -> Unit,
  modifier: Modifier = Modifier,
  maxLength: Int = 8,
  minLength: Int = 4,
  isError: Boolean = false,
  showBiometricButton: Boolean = false,
  onBiometricClick: (() -> Unit)? = null,
) {
  val haptic = LocalHapticFeedback.current

  Column(
    modifier = modifier.fillMaxWidth(),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    // Dot indicators
    Row(
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.height(32.dp),
    ) {
      val displayCount = maxOf(minLength, pin.length)
      for (i in 0 until displayCount) {
        val filled = i < pin.length
        val dotColor = when {
          isError -> MaterialTheme.colorScheme.error
          filled -> MaterialTheme.colorScheme.primary
          else -> MaterialTheme.colorScheme.outlineVariant
        }
        Box(
          modifier = Modifier
            .size(if (filled) 14.dp else 12.dp)
            .clip(CircleShape)
            .background(dotColor),
        )
      }
    }

    Spacer(modifier = Modifier.height(28.dp))

    val rows = listOf(
      listOf("1", "2", "3"),
      listOf("4", "5", "6"),
      listOf("7", "8", "9"),
    )

    Column(
      verticalArrangement = Arrangement.spacedBy(14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      for (row in rows) {
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
          for (digit in row) {
            PinKeyButton(
              label = digit,
              onClick = {
                if (pin.length < maxLength) {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onPinChange(pin + digit)
                }
              },
            )
          }
        }
      }

      // Bottom row: [Biometric / Backspace], [0], [Submit / Backspace]
      Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        if (showBiometricButton && onBiometricClick != null && pin.isEmpty()) {
          PinActionButton(
            onClick = onBiometricClick,
          ) {
            Icon(
              imageVector = Icons.Filled.Fingerprint,
              contentDescription = "Biometric unlock",
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(28.dp),
            )
          }
        } else {
          PinActionButton(
            enabled = pin.isNotEmpty(),
            onClick = {
              if (pin.isNotEmpty()) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onPinChange(pin.dropLast(1))
              }
            },
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Backspace,
              contentDescription = "Backspace",
              tint = if (pin.isNotEmpty()) {
                MaterialTheme.colorScheme.onSurface
              } else {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
              },
              modifier = Modifier.size(24.dp),
            )
          }
        }

        PinKeyButton(
          label = "0",
          onClick = {
            if (pin.length < maxLength) {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onPinChange(pin + "0")
            }
          },
        )

        PinActionButton(
          enabled = pin.length >= minLength,
          containerColor = if (pin.length >= minLength) {
            MaterialTheme.colorScheme.primaryContainer
          } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
          },
          onClick = {
            if (pin.length >= minLength) {
              onSubmit()
            }
          },
        ) {
          Icon(
            imageVector = Icons.Filled.Check,
            contentDescription = "Confirm PIN",
            tint = if (pin.length >= minLength) {
              MaterialTheme.colorScheme.onPrimaryContainer
            } else {
              MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
            },
            modifier = Modifier.size(26.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun PinKeyButton(
  label: String,
  onClick: () -> Unit,
) {
  Surface(
    shape = CircleShape,
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    modifier = Modifier
      .size(72.dp)
      .clip(CircleShape)
      .clickable(onClick = onClick),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Text(
        text = label,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

@Composable
private fun PinActionButton(
  onClick: () -> Unit,
  enabled: Boolean = true,
  containerColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.surfaceContainer,
  content: @Composable () -> Unit,
) {
  Surface(
    shape = CircleShape,
    color = containerColor,
    modifier = Modifier
      .size(72.dp)
      .clip(CircleShape)
      .clickable(enabled = enabled, onClick = onClick),
  ) {
    Box(contentAlignment = Alignment.Center) {
      content()
    }
  }
}
