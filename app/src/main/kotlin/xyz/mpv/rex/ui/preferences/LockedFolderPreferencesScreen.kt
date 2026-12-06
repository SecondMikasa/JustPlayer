package xyz.mpv.rex.ui.preferences

import android.widget.Toast
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockReset
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.serialization.Serializable
import me.zhanghai.compose.preference.Preference
import me.zhanghai.compose.preference.ProvidePreferenceLocals
import me.zhanghai.compose.preference.SwitchPreference
import org.koin.compose.koinInject
import xyz.mpv.rex.database.repository.LockedFolderRepository
import xyz.mpv.rex.preferences.LockedFolderPreferences
import xyz.mpv.rex.preferences.UnlockType
import xyz.mpv.rex.preferences.preference.collectAsState
import xyz.mpv.rex.presentation.Screen
import xyz.mpv.rex.ui.lockedfolder.LockedFolderScreen
import xyz.mpv.rex.ui.lockedfolder.LockedFolderSetupScreen
import xyz.mpv.rex.ui.utils.LocalBackStack
import xyz.mpv.rex.utils.security.BiometricHelper

@Serializable
object LockedFolderPreferencesScreen : Screen {

  @OptIn(ExperimentalMaterial3Api::class)
  @Composable
  override fun Content() {
    val context = LocalContext.current
    val backstack = LocalBackStack.current
    val preferences = koinInject<LockedFolderPreferences>()
    val repository = koinInject<LockedFolderRepository>()

    val unlockType by preferences.unlockType.collectAsState()
    val biometricEnabled by preferences.biometricEnabled.collectAsState()
    val autoLockOnExit by preferences.autoLockOnExit.collectAsState()
    val videoCount by repository.observeVideoCount().collectAsState(initial = 0)
    val audioCount by repository.observeAudioCount().collectAsState(initial = 0)

    val canUseBiometrics = remember { BiometricHelper.canAuthenticateWithBiometrics(context) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val unlockTypeLabel = when (unlockType) {
      UnlockType.PIN -> "PIN"
      UnlockType.PASSWORD -> "Password"
      UnlockType.PATTERN -> "Diagram (Pattern)"
    }

    Scaffold(
      topBar = {
        TopAppBar(
          title = {
            Text(
              text = "Locked Folder Settings",
              style = MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.ExtraBold,
              color = MaterialTheme.colorScheme.primary,
            )
          },
          navigationIcon = {
            IconButton(onClick = backstack::removeLastOrNull) {
              Icon(
                Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = "Back",
                tint = MaterialTheme.colorScheme.secondary,
              )
            }
          },
        )
      },
    ) { padding ->
      val navBarHeight = xyz.mpv.rex.ui.browser.LocalNavigationBarHeight.current
      ProvidePreferenceLocals {
        LazyColumn(
          modifier = Modifier
            .fillMaxSize()
            .padding(padding),
          contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = navBarHeight + 16.dp),
        ) {
          item {
            PreferenceSectionHeader(title = "Unlock & Security")
          }

          item {
            PreferenceCard {
              Preference(
                title = { Text("Unlock Method & Passcode") },
                summary = {
                  Text(
                    text = "Currently using $unlockTypeLabel. Tap to change between PIN, Password, or Diagram.",
                    color = MaterialTheme.colorScheme.outline,
                  )
                },
                icon = {
                  Icon(Icons.Outlined.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                },
                onClick = {
                  backstack.add(LockedFolderSetupScreen(destination = "settings", isResetMode = false))
                },
              )

              PreferenceDivider()

              SwitchPreference(
                value = biometricEnabled && canUseBiometrics,
                onValueChange = { enabled ->
                  if (canUseBiometrics) {
                    preferences.biometricEnabled.set(enabled)
                  } else {
                    Toast.makeText(
                      context,
                      "No fingerprint or face biometrics enrolled on this device",
                      Toast.LENGTH_SHORT,
                    ).show()
                  }
                },
                title = { Text("Fingerprint / Face Unlock") },
                summary = {
                  Text(
                    text = if (canUseBiometrics) {
                      "Allow unlocking with fingerprint or face recognition"
                    } else {
                      "Not available — enroll biometrics in device settings first"
                    },
                    color = MaterialTheme.colorScheme.outline,
                  )
                },
                icon = {
                  Icon(Icons.Outlined.Fingerprint, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                },
                enabled = canUseBiometrics,
              )

              PreferenceDivider()

              SwitchPreference(
                value = autoLockOnExit,
                onValueChange = { preferences.autoLockOnExit.set(it) },
                title = { Text("Auto-Lock on Exit") },
                summary = {
                  Text(
                    text = "Require authentication again whenever you leave the Locked Folder",
                    color = MaterialTheme.colorScheme.outline,
                  )
                },
                icon = {
                  Icon(Icons.Outlined.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                },
              )
            }
          }

          item {
            PreferenceSectionHeader(title = "Vault")
          }

          item {
            PreferenceCard {
              Preference(
                title = { Text("Open Locked Folder") },
                summary = {
                  Text(
                    text = "$videoCount video(s), $audioCount audio file(s) • Stored in .justplayer_vault",
                    color = MaterialTheme.colorScheme.outline,
                  )
                },
                icon = {
                  Icon(Icons.Outlined.FolderOpen, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                },
                onClick = { backstack.add(LockedFolderScreen) },
              )

              PreferenceDivider()

              Preference(
                title = { Text("Recovery Security Question") },
                summary = {
                  val q = preferences.securityQuestion.get()
                  Text(
                    text = if (q.isNotBlank()) q else "Not configured",
                    color = MaterialTheme.colorScheme.outline,
                  )
                },
                icon = {
                  Icon(Icons.Outlined.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                },
                onClick = {
                  backstack.add(LockedFolderSetupScreen(destination = "settings", isResetMode = false))
                },
              )

              PreferenceDivider()

              Preference(
                title = {
                  Text(
                    text = "Reset Passcode & Settings",
                    color = MaterialTheme.colorScheme.error,
                  )
                },
                summary = {
                  Text(
                    text = "Clears your PIN/password/diagram and security question. Your hidden files are kept safe.",
                    color = MaterialTheme.colorScheme.outline,
                  )
                },
                icon = {
                  Icon(Icons.Outlined.LockReset, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                },
                onClick = { showResetConfirm = true },
              )
            }
          }
        }
      }

      if (showResetConfirm) {
        AlertDialog(
          onDismissRequest = { showResetConfirm = false },
          title = { Text("Reset Locked Folder Settings?") },
          text = {
            Text(
              "This will clear your passcode, biometric setting, and recovery question. Your hidden videos and audio files in .justplayer_vault will NOT be deleted — you will be asked to set a new passcode next time you open the Locked Folder.",
            )
          },
          confirmButton = {
            Button(
              colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
              onClick = {
                preferences.clearLockSettings()
                showResetConfirm = false
                Toast.makeText(context, "Locked Folder settings reset", Toast.LENGTH_SHORT).show()
                backstack.removeLastOrNull()
              },
            ) {
              Text("Reset")
            }
          },
          dismissButton = {
            TextButton(onClick = { showResetConfirm = false }) {
              Text("Cancel")
            }
          },
        )
      }
    }
  }
}
