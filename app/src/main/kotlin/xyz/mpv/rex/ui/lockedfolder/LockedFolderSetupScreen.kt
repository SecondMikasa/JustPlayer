package xyz.mpv.rex.ui.lockedfolder

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import org.koin.compose.koinInject
import xyz.mpv.rex.database.repository.LockedFolderRepository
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
data class LockedFolderSetupScreen(
  val destination: String = "folder",
  val isResetMode: Boolean = false,
) : Screen {

  @OptIn(ExperimentalMaterial3Api::class)
  @Composable
  override fun Content() {
    val context = LocalContext.current
    val backstack = LocalBackStack.current
    val preferences = koinInject<LockedFolderPreferences>()
    val repository = koinInject<LockedFolderRepository>()
    val scope = rememberCoroutineScope()

    val canUseBiometrics = remember { BiometricHelper.canAuthenticateWithBiometrics(context) }
    val presetQuestions = remember {
      listOf(
        "What was the name of your first pet?",
        "What city were you born in?",
        "What is your favorite movie?",
        "What was your childhood nickname?",
        "Custom question...",
      )
    }

    var step by remember { mutableIntStateOf(1) } // 1: Enter, 2: Confirm, 3: Security Q, 4: Biometrics
    var selectedType by remember { mutableStateOf(preferences.unlockType.get()) }
    var firstCredential by remember { mutableStateOf("") }
    var confirmCredential by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var selectedPresetQuestion by remember { mutableStateOf(presetQuestions.first()) }
    var customQuestion by remember { mutableStateOf("") }
    var securityAnswer by remember { mutableStateOf("") }
    var questionDropdownExpanded by remember { mutableStateOf(false) }

    var enableBiometrics by remember { mutableStateOf(canUseBiometrics) }

    fun finishSetup() {
      preferences.saveCredential(selectedType, firstCredential)
      val finalQuestion = if (selectedPresetQuestion == "Custom question...") {
        customQuestion.trim()
      } else {
        selectedPresetQuestion
      }
      if (!isResetMode || !preferences.hasSecurityQuestion || securityAnswer.isNotBlank()) {
        if (finalQuestion.isNotBlank() && securityAnswer.isNotBlank()) {
          preferences.saveSecurityQuestion(finalQuestion, securityAnswer)
        }
      }
      preferences.biometricEnabled.set(canUseBiometrics && enableBiometrics)

      scope.launch {
        // Reconcile any preserved media files on disk (e.g. after app reinstall)
        repository.reconcileVault()
      }

      backstack.removeLastOrNull()
      if (destination == "settings") {
        backstack.add(LockedFolderPreferencesScreen)
      } else {
        backstack.add(LockedFolderScreen)
      }
    }

    Scaffold(
      topBar = {
        TopAppBar(
          title = {
            Text(
              text = if (isResetMode) "Reset Passcode" else "Setup Locked Folder",
              style = MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.Bold,
            )
          },
          navigationIcon = {
            IconButton(
              onClick = {
                if (step > 1) {
                  step--
                  errorMessage = null
                  confirmCredential = ""
                } else {
                  backstack.removeLastOrNull()
                }
              },
            ) {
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
      ) {
        Icon(
          imageVector = Icons.Filled.Lock,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(48.dp),
        )
        Spacer(modifier = Modifier.height(12.dp))

        when (step) {
          1 -> {
            Text(
              text = "Choose Unlock Method",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              FilterChip(
                selected = selectedType == UnlockType.PIN,
                onClick = {
                  selectedType = UnlockType.PIN
                  firstCredential = ""
                  errorMessage = null
                },
                label = { Text("PIN") },
                leadingIcon = { Icon(Icons.Filled.Pin, null, Modifier.size(18.dp)) },
                modifier = Modifier.weight(1f),
              )
              FilterChip(
                selected = selectedType == UnlockType.PASSWORD,
                onClick = {
                  selectedType = UnlockType.PASSWORD
                  firstCredential = ""
                  errorMessage = null
                },
                label = { Text("Password") },
                leadingIcon = { Icon(Icons.Filled.Password, null, Modifier.size(18.dp)) },
                modifier = Modifier.weight(1f),
              )
              FilterChip(
                selected = selectedType == UnlockType.PATTERN,
                onClick = {
                  selectedType = UnlockType.PATTERN
                  firstCredential = ""
                  errorMessage = null
                },
                label = { Text("Diagram") },
                leadingIcon = { Icon(Icons.Filled.GridOn, null, Modifier.size(18.dp)) },
                modifier = Modifier.weight(1f),
              )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
              text = when (selectedType) {
                UnlockType.PIN -> "Enter a 4–8 digit PIN"
                UnlockType.PASSWORD -> "Enter a password (min 4 characters)"
                UnlockType.PATTERN -> "Draw a diagram pattern (connect at least 4 dots)"
              },
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )

            errorMessage?.let {
              Spacer(modifier = Modifier.height(8.dp))
              Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(modifier = Modifier.height(20.dp))

            when (selectedType) {
              UnlockType.PIN -> {
                PinPadView(
                  pin = firstCredential,
                  onPinChange = {
                    firstCredential = it
                    errorMessage = null
                  },
                  onSubmit = {
                    if (firstCredential.length >= 4) {
                      step = 2
                      confirmCredential = ""
                    } else {
                      errorMessage = "PIN must be at least 4 digits"
                    }
                  },
                )
              }
              UnlockType.PASSWORD -> {
                PasswordInputView(
                  password = firstCredential,
                  onPasswordChange = {
                    firstCredential = it
                    errorMessage = null
                  },
                  onSubmit = {
                    if (firstCredential.length >= 4) {
                      step = 2
                      confirmCredential = ""
                    } else {
                      errorMessage = "Password must be at least 4 characters"
                    }
                  },
                  label = "Password",
                  buttonLabel = "Continue",
                )
              }
              UnlockType.PATTERN -> {
                PatternLockCanvas(
                  isError = errorMessage != null,
                  onPatternComplete = { nodes ->
                    if (nodes.size >= 4) {
                      firstCredential = SecurityUtils.serializePattern(nodes)
                      errorMessage = null
                      step = 2
                      confirmCredential = ""
                    } else {
                      errorMessage = "Connect at least 4 dots"
                    }
                  },
                )
              }
            }
          }

          2 -> {
            Text(
              text = when (selectedType) {
                UnlockType.PIN -> "Confirm your PIN"
                UnlockType.PASSWORD -> "Confirm your Password"
                UnlockType.PATTERN -> "Draw your Diagram again to confirm"
              },
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.SemiBold,
              textAlign = TextAlign.Center,
            )

            errorMessage?.let {
              Spacer(modifier = Modifier.height(8.dp))
              Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(modifier = Modifier.height(24.dp))

            fun validateConfirm(input: String) {
              if (input == firstCredential) {
                errorMessage = null
                if (isResetMode && preferences.hasSecurityQuestion) {
                  if (canUseBiometrics) {
                    step = 4
                  } else {
                    finishSetup()
                  }
                } else {
                  step = 3
                }
              } else {
                errorMessage = "Does not match. Please try again."
                confirmCredential = ""
              }
            }

            when (selectedType) {
              UnlockType.PIN -> {
                PinPadView(
                  pin = confirmCredential,
                  isError = errorMessage != null,
                  onPinChange = {
                    confirmCredential = it
                    errorMessage = null
                  },
                  onSubmit = { validateConfirm(confirmCredential) },
                )
              }
              UnlockType.PASSWORD -> {
                PasswordInputView(
                  password = confirmCredential,
                  isError = errorMessage != null,
                  onPasswordChange = {
                    confirmCredential = it
                    errorMessage = null
                  },
                  onSubmit = { validateConfirm(confirmCredential) },
                  label = "Confirm Password",
                  buttonLabel = "Continue",
                )
              }
              UnlockType.PATTERN -> {
                PatternLockCanvas(
                  isError = errorMessage != null,
                  onPatternComplete = { nodes ->
                    validateConfirm(SecurityUtils.serializePattern(nodes))
                  },
                )
              }
            }
          }

          3 -> {
            Text(
              text = "Set Recovery Question",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = "If you ever forget your PIN, password, or diagram, this question lets you recover access without losing any files.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(20.dp))

            ExposedDropdownMenuBox(
              expanded = questionDropdownExpanded,
              onExpandedChange = { questionDropdownExpanded = !questionDropdownExpanded },
            ) {
              OutlinedTextField(
                value = selectedPresetQuestion,
                onValueChange = {},
                readOnly = true,
                label = { Text("Security Question") },
                trailingIcon = {
                  ExposedDropdownMenuDefaults.TrailingIcon(expanded = questionDropdownExpanded)
                },
                modifier = Modifier
                  .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                  .fillMaxWidth(),
              )
              ExposedDropdownMenu(
                expanded = questionDropdownExpanded,
                onDismissRequest = { questionDropdownExpanded = false },
              ) {
                presetQuestions.forEach { q ->
                  DropdownMenuItem(
                    text = { Text(q) },
                    onClick = {
                      selectedPresetQuestion = q
                      questionDropdownExpanded = false
                    },
                  )
                }
              }
            }

            if (selectedPresetQuestion == "Custom question...") {
              Spacer(modifier = Modifier.height(12.dp))
              OutlinedTextField(
                value = customQuestion,
                onValueChange = { customQuestion = it },
                label = { Text("Your Custom Question") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
              )
            }

            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
              value = securityAnswer,
              onValueChange = {
                securityAnswer = it
                errorMessage = null
              },
              label = { Text("Your Answer") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )

            errorMessage?.let {
              Spacer(modifier = Modifier.height(8.dp))
              Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(modifier = Modifier.height(24.dp))
            val isQuestionValid = selectedPresetQuestion != "Custom question..." || customQuestion.isNotBlank()
            Button(
              onClick = {
                if (!isQuestionValid || securityAnswer.isBlank()) {
                  errorMessage = "Please enter a security question and answer."
                } else {
                  errorMessage = null
                  if (canUseBiometrics) {
                    step = 4
                  } else {
                    finishSetup()
                  }
                }
              },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(if (canUseBiometrics) "Continue" else "Complete Setup")
            }
          }

          4 -> {
            Icon(
              imageVector = Icons.Filled.Fingerprint,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(64.dp),
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
              text = "Biometric Unlock",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = "Use your fingerprint or face recognition to unlock the Locked Folder quickly.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(24.dp))

            Card(
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = "Enable Fingerprint / Face",
                  style = MaterialTheme.typography.titleMedium,
                )
                Switch(
                  checked = enableBiometrics,
                  onCheckedChange = { enableBiometrics = it },
                )
              }
            }

            Spacer(modifier = Modifier.height(24.dp))
            Button(
              onClick = { finishSetup() },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text("Open Locked Folder")
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
              onClick = {
                enableBiometrics = false
                finishSetup()
              },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text("Skip for Now")
            }
          }
        }
      }
    }
  }
}
