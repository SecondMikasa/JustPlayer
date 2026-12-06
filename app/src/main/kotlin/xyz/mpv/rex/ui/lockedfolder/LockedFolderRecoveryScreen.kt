package xyz.mpv.rex.ui.lockedfolder

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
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
import xyz.mpv.rex.presentation.Screen
import xyz.mpv.rex.ui.utils.LocalBackStack
import xyz.mpv.rex.utils.security.BiometricHelper

@Serializable
data class LockedFolderRecoveryScreen(
  val destination: String = "folder",
) : Screen {

  @OptIn(ExperimentalMaterial3Api::class)
  @Composable
  override fun Content() {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val backstack = LocalBackStack.current
    val preferences = koinInject<LockedFolderPreferences>()

    val hasSecurityQuestion = remember { preferences.hasSecurityQuestion }
    val securityQuestion = remember { preferences.securityQuestion.get() }
    val canUseDeviceCredential = remember { BiometricHelper.canAuthenticateWithDeviceCredential(context) }

    var answer by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun proceedToReset() {
      // Remove RecoveryScreen and underlying AuthScreen, then launch Setup in reset mode
      backstack.removeLastOrNull()
      if (backstack.lastOrNull() is LockedFolderAuthScreen) {
        backstack.removeLastOrNull()
      }
      backstack.add(LockedFolderSetupScreen(destination = destination, isResetMode = true))
    }

    Scaffold(
      topBar = {
        TopAppBar(
          title = {
            Text(
              text = "Recover Locked Folder",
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
          .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Icon(
          imageVector = Icons.Filled.Key,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(48.dp),
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
          text = "Verify Your Identity",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.SemiBold,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = "Verify your identity to reset your PIN, password, or diagram. Your locked media files will remain completely safe.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(24.dp))

        if (hasSecurityQuestion) {
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              Text(
                text = "Security Question",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = securityQuestion,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
              )
              Spacer(modifier = Modifier.height(12.dp))
              OutlinedTextField(
                value = answer,
                onValueChange = {
                  answer = it
                  errorMessage = null
                },
                label = { Text("Your Answer") },
                singleLine = true,
                isError = errorMessage != null,
                modifier = Modifier.fillMaxWidth(),
              )
              errorMessage?.let {
                Spacer(modifier = Modifier.height(6.dp))
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
              }
              Spacer(modifier = Modifier.height(14.dp))
              Button(
                onClick = {
                  if (preferences.verifySecurityAnswer(answer)) {
                    proceedToReset()
                  } else {
                    errorMessage = "Incorrect answer. Please try again."
                  }
                },
                enabled = answer.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text("Verify & Reset Passcode")
              }
            }
          }
        }

        if (canUseDeviceCredential && activity != null) {
          if (hasSecurityQuestion) {
            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(20.dp))
          }

          OutlinedButton(
            onClick = {
              BiometricHelper.showDeviceCredentialPrompt(
                activity = activity,
                title = "Verify Device Identity",
                subtitle = "Use your phone's screen lock, fingerprint, or face to reset Locked Folder passcode",
                onSuccess = { proceedToReset() },
                onError = { msg -> errorMessage = msg },
              )
            },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Icon(Icons.Filled.Security, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.size(8.dp))
            Text("Verify with Device Screen Lock")
          }
        }
      }
    }
  }
}
