package xyz.mpv.rex.ui.lockedfolder

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import kotlinx.serialization.Serializable
import org.koin.compose.koinInject
import xyz.mpv.rex.preferences.LockedFolderPreferences
import xyz.mpv.rex.preferences.UnlockType
import xyz.mpv.rex.presentation.Screen
import xyz.mpv.rex.ui.lockedfolder.components.PasswordInputView
import xyz.mpv.rex.ui.lockedfolder.components.PatternLockCanvas
import xyz.mpv.rex.ui.lockedfolder.components.PinPadView
import xyz.mpv.rex.ui.preferences.LockedFolderPreferencesScreen
import xyz.mpv.rex.ui.utils.LocalBackStack
import xyz.mpv.rex.utils.security.BiometricHelper
import xyz.mpv.rex.utils.security.SecurityUtils

@Serializable
data class LockedFolderAuthScreen(
  val destination: String = "folder",
) : Screen {

  @OptIn(ExperimentalMaterial3Api::class)
  @Composable
  override fun Content() {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val backstack = LocalBackStack.current
    val preferences = koinInject<LockedFolderPreferences>()

    val unlockType = remember { preferences.unlockType.get() }
    val biometricEnabled = remember {
      preferences.biometricEnabled.get() && BiometricHelper.canAuthenticateWithBiometrics(context)
    }

    var pin by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun navigateOnUnlock() {
      backstack.removeLastOrNull()
      if (destination == "settings") {
        backstack.add(LockedFolderPreferencesScreen)
      } else {
        backstack.add(LockedFolderScreen)
      }
    }

    fun triggerBiometricPrompt() {
      if (activity == null) return
      BiometricHelper.showBiometricPrompt(
        activity = activity,
        title = "Unlock Locked Folder",
        subtitle = "Authenticate with your fingerprint or face",
        negativeButtonText = "Use ${
          when (unlockType) {
            UnlockType.PIN -> "PIN"
            UnlockType.PASSWORD -> "Password"
            UnlockType.PATTERN -> "Diagram"
          }
        }",
        onSuccess = { navigateOnUnlock() },
      )
    }

    LaunchedEffect(biometricEnabled) {
      if (biometricEnabled) {
        triggerBiometricPrompt()
      }
    }

    Scaffold(
      topBar = {
        TopAppBar(
          title = {
            Text(
              text = "Locked Folder",
              style = MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.Bold,
            )
          },
          navigationIcon = {
            IconButton(onClick = { backstack.removeLastOrNull() }) {
              Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
            }
          },
        )
      },
    ) { padding ->
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(padding)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        Icon(
          imageVector = Icons.Filled.Lock,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(48.dp),
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
          text = when (unlockType) {
            UnlockType.PIN -> "Enter PIN to Unlock"
            UnlockType.PASSWORD -> "Enter Password to Unlock"
            UnlockType.PATTERN -> "Draw Diagram to Unlock"
          },
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.SemiBold,
          textAlign = TextAlign.Center,
        )

        errorMessage?.let {
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = it,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
          )
        }

        Spacer(modifier = Modifier.height(24.dp))

        when (unlockType) {
          UnlockType.PIN -> {
            PinPadView(
              pin = pin,
              isError = errorMessage != null,
              showBiometricButton = biometricEnabled,
              onBiometricClick = { triggerBiometricPrompt() },
              onPinChange = { newPin ->
                pin = newPin
                errorMessage = null
                if (newPin.length >= 4 && preferences.verifyCredential(newPin)) {
                  navigateOnUnlock()
                }
              },
              onSubmit = {
                if (preferences.verifyCredential(pin)) {
                  navigateOnUnlock()
                } else {
                  errorMessage = "Incorrect PIN. Try again."
                  pin = ""
                }
              },
            )
          }

          UnlockType.PASSWORD -> {
            PasswordInputView(
              password = password,
              isError = errorMessage != null,
              onPasswordChange = {
                password = it
                errorMessage = null
              },
              onSubmit = {
                if (preferences.verifyCredential(password)) {
                  navigateOnUnlock()
                } else {
                  errorMessage = "Incorrect password. Try again."
                }
              },
              label = "Password",
              buttonLabel = "Unlock",
            )
            if (biometricEnabled) {
              Spacer(modifier = Modifier.height(16.dp))
              OutlinedButton(onClick = { triggerBiometricPrompt() }) {
                Icon(Icons.Filled.Fingerprint, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.size(8.dp))
                Text("Use Fingerprint / Face")
              }
            }
          }

          UnlockType.PATTERN -> {
            PatternLockCanvas(
              isError = errorMessage != null,
              onPatternComplete = { nodes ->
                val serialized = SecurityUtils.serializePattern(nodes)
                if (preferences.verifyCredential(serialized)) {
                  navigateOnUnlock()
                } else {
                  errorMessage = "Incorrect diagram. Try again."
                }
              },
            )
            if (biometricEnabled) {
              Spacer(modifier = Modifier.height(16.dp))
              OutlinedButton(onClick = { triggerBiometricPrompt() }) {
                Icon(Icons.Filled.Fingerprint, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.size(8.dp))
                Text("Use Fingerprint / Face")
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(20.dp))

        TextButton(
          onClick = {
            backstack.add(LockedFolderRecoveryScreen(destination = destination))
          },
        ) {
          Text(
            text = when (unlockType) {
              UnlockType.PIN -> "Forgot PIN?"
              UnlockType.PASSWORD -> "Forgot Password?"
              UnlockType.PATTERN -> "Forgot Diagram?"
            },
          )
        }
      }
    }
  }
}
