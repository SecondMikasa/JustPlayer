package xyz.mpv.rex.preferences

import xyz.mpv.rex.preferences.preference.PreferenceStore
import xyz.mpv.rex.preferences.preference.getEnum
import xyz.mpv.rex.utils.security.SecurityUtils

/**
 * Unlock methods supported by the Locked (Hidden) Folder.
 */
enum class UnlockType {
  PIN,
  PASSWORD,
  PATTERN,
}

/**
 * Preferences for the Locked (Hidden) Folder feature.
 */
class LockedFolderPreferences(
  preferenceStore: PreferenceStore,
) {
  val isEnabled = preferenceStore.getBoolean("locked_folder_enabled", false)
  val unlockType = preferenceStore.getEnum("locked_folder_unlock_type", UnlockType.PIN)
  val credentialHash = preferenceStore.getString("locked_folder_credential_hash", "")
  val credentialSalt = preferenceStore.getString("locked_folder_credential_salt", "")

  val securityQuestion = preferenceStore.getString("locked_folder_security_question", "")
  val securityAnswerHash = preferenceStore.getString("locked_folder_security_answer_hash", "")
  val securityAnswerSalt = preferenceStore.getString("locked_folder_security_answer_salt", "")

  val biometricEnabled = preferenceStore.getBoolean("locked_folder_biometric_enabled", false)
  val autoLockOnExit = preferenceStore.getBoolean("locked_folder_auto_lock_on_exit", true)

  /**
   * True when the user has configured an unlock credential for the Locked Folder.
   */
  val isSetup: Boolean
    get() = isEnabled.get() && credentialHash.get().isNotBlank() && credentialSalt.get().isNotBlank()

  /**
   * True when a recovery security question & answer have been configured.
   */
  val hasSecurityQuestion: Boolean
    get() =
      securityQuestion.get().isNotBlank() &&
        securityAnswerHash.get().isNotBlank() &&
        securityAnswerSalt.get().isNotBlank()

  /**
   * Saves a new unlock type and credential (hashed with a fresh random salt).
   */
  fun saveCredential(type: UnlockType, rawCredential: String) {
    val salt = SecurityUtils.generateSalt()
    val hash = SecurityUtils.hashCredential(rawCredential, salt)
    unlockType.set(type)
    credentialSalt.set(salt)
    credentialHash.set(hash)
    isEnabled.set(true)
  }

  /**
   * Verifies [rawCredential] against the stored hash & salt.
   */
  fun verifyCredential(rawCredential: String): Boolean =
    SecurityUtils.verifyCredential(rawCredential, credentialHash.get(), credentialSalt.get())

  /**
   * Saves a recovery security question and its normalized salted hash.
   */
  fun saveSecurityQuestion(question: String, rawAnswer: String) {
    val salt = SecurityUtils.generateSalt()
    val hash = SecurityUtils.hashSecurityAnswer(rawAnswer, salt)
    securityQuestion.set(question.trim())
    securityAnswerSalt.set(salt)
    securityAnswerHash.set(hash)
  }

  /**
   * Verifies [rawAnswer] against the stored recovery answer hash & salt.
   */
  fun verifySecurityAnswer(rawAnswer: String): Boolean =
    SecurityUtils.verifySecurityAnswer(rawAnswer, securityAnswerHash.get(), securityAnswerSalt.get())

  /**
   * Clears all Locked Folder credential & security preferences (used on vault reset).
   * Note: Physical media files in the vault are only deleted if explicitly requested.
   */
  fun clearLockSettings() {
    isEnabled.set(false)
    credentialHash.set("")
    credentialSalt.set("")
    securityQuestion.set("")
    securityAnswerHash.set("")
    securityAnswerSalt.set("")
    biometricEnabled.set(false)
  }
}
