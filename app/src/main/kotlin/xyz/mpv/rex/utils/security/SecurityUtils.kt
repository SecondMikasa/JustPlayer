package xyz.mpv.rex.utils.security

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

/**
 * Cryptographic utilities for hashing and verifying Locked Folder credentials
 * (PIN, Password, Pattern Diagram) and recovery security answers.
 */
object SecurityUtils {
  private const val SALT_BYTES = 16
  private const val HASH_ALGORITHM = "SHA-256"

  /**
   * Generates a random cryptographic salt encoded as Base64.
   */
  fun generateSalt(): String {
    val bytes = ByteArray(SALT_BYTES)
    SecureRandom().nextBytes(bytes)
    return Base64.getEncoder().encodeToString(bytes)
  }

  /**
   * Hashes [input] with the given Base64-encoded [salt] using SHA-256.
   */
  fun hashCredential(input: String, salt: String): String {
    val digest = MessageDigest.getInstance(HASH_ALGORITHM)
    digest.update(salt.toByteArray(Charsets.UTF_8))
    val hashBytes = digest.digest(input.toByteArray(Charsets.UTF_8))
    return Base64.getEncoder().encodeToString(hashBytes)
  }

  /**
   * Verifies [input] against [expectedHash] and [salt] in constant time.
   */
  fun verifyCredential(input: String, expectedHash: String, salt: String): Boolean {
    if (expectedHash.isBlank() || salt.isBlank()) return false
    val actualHash = hashCredential(input, salt)
    return MessageDigest.isEqual(
      actualHash.toByteArray(Charsets.UTF_8),
      expectedHash.toByteArray(Charsets.UTF_8),
    )
  }

  /**
   * Normalizes a security question answer (trimmed & lowercased) so minor
   * casing or leading/trailing whitespace differences do not block recovery.
   */
  fun normalizeAnswer(answer: String): String = answer.trim().lowercase()

  /**
   * Hashes a normalized recovery answer with [salt].
   */
  fun hashSecurityAnswer(answer: String, salt: String): String =
    hashCredential(normalizeAnswer(answer), salt)

  /**
   * Verifies a recovery answer against [expectedHash] and [salt].
   */
  fun verifySecurityAnswer(answer: String, expectedHash: String, salt: String): Boolean =
    verifyCredential(normalizeAnswer(answer), expectedHash, salt)

  /**
   * Serializes a list of 3x3 pattern node indices (0..8) to a canonical string.
   */
  fun serializePattern(nodes: List<Int>): String = nodes.joinToString(",")
}
