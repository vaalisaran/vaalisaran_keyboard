package com.neonglass.keyboard.security

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.biometric.BiometricManager
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec

/**
 * Manages optional Settings App Lock (PIN + optional Biometric unlock).
 * - Never stores PINs in plain text.
 * - Uses PBKDF2WithHmacSHA256 with a random 16-byte salt.
 * - Encrypts the salt+hash blob at rest using an Android Keystore AES-256-GCM key.
 * - Never blocks IME typing; only gates the Settings / Companion app UI.
 */
class SettingsLockManager(context: Context) {

    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val random = SecureRandom()

    fun isLockEnabled(): Boolean =
        prefs.getBoolean(KEY_LOCK_ENABLED, false) && prefs.contains(KEY_PIN_BLOB)

    fun isBiometricEnabled(): Boolean =
        prefs.getBoolean(KEY_BIOMETRIC_ENABLED, false) && isBiometricAvailable()

    fun setBiometricEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BIOMETRIC_ENABLED, enabled).apply()
    }

    fun getAutoLockTimeoutSeconds(): Int =
        prefs.getInt(KEY_AUTO_LOCK_SECONDS, DEFAULT_AUTO_LOCK_SECONDS)

    fun setAutoLockTimeoutSeconds(seconds: Int) {
        prefs.edit().putInt(KEY_AUTO_LOCK_SECONDS, seconds.coerceIn(0, 3600)).apply()
    }

    fun isBiometricAvailable(): Boolean {
        val manager = BiometricManager.from(appContext)
        return manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK) ==
            BiometricManager.BIOMETRIC_SUCCESS
    }

    fun setPin(pin: String): Boolean {
        if (!isValidPinFormat(pin)) return false
        val salt = ByteArray(16).also { random.nextBytes(it) }
        val hash = deriveHash(pin, salt)
        val payload = Base64.encodeToString(salt, Base64.NO_WRAP) + ":" +
            Base64.encodeToString(hash, Base64.NO_WRAP)
        val encrypted = encryptWithKeystore(payload.toByteArray(Charsets.UTF_8))
        prefs.edit()
            .putString(KEY_PIN_BLOB, encrypted)
            .putBoolean(KEY_LOCK_ENABLED, true)
            .putLong(KEY_LAST_UNLOCK_MS, System.currentTimeMillis())
            .apply()
        return true
    }

    fun verifyPin(pin: String): Boolean {
        if (!isLockEnabled()) return true
        val encrypted = prefs.getString(KEY_PIN_BLOB, null) ?: return false
        return try {
            val decrypted = String(decryptWithKeystore(encrypted), Charsets.UTF_8)
            val parts = decrypted.split(":")
            if (parts.size != 2) return false
            val salt = Base64.decode(parts[0], Base64.NO_WRAP)
            val expectedHash = Base64.decode(parts[1], Base64.NO_WRAP)
            val actualHash = deriveHash(pin, salt)
            val match = MessageDigest.isEqual(expectedHash, actualHash)
            if (match) recordUnlock()
            match
        } catch (_: Exception) {
            false
        }
    }

    fun changePin(currentPin: String, newPin: String): Boolean {
        if (!verifyPin(currentPin)) return false
        return setPin(newPin)
    }

    fun disableLock(currentPin: String): Boolean {
        if (!verifyPin(currentPin)) return false
        clearLockConfig()
        return true
    }

    /**
     * Local recovery flow: removes lock configuration without network calls.
     * Security limitation: anyone with physical access to the unlocked device can invoke
     * local recovery if they choose to reset lock protection.
     */
    fun resetLockForRecovery() {
        clearLockConfig()
    }

    fun clearLockConfig() {
        prefs.edit()
            .remove(KEY_PIN_BLOB)
            .putBoolean(KEY_LOCK_ENABLED, false)
            .putBoolean(KEY_BIOMETRIC_ENABLED, false)
            .remove(KEY_LAST_UNLOCK_MS)
            .apply()
    }

    fun recordUnlock() {
        prefs.edit().putLong(KEY_LAST_UNLOCK_MS, System.currentTimeMillis()).apply()
    }

    fun shouldRequireUnlock(): Boolean {
        if (!isLockEnabled()) return false
        val timeoutSec = getAutoLockTimeoutSeconds()
        if (timeoutSec == 0) return true
        val lastUnlock = prefs.getLong(KEY_LAST_UNLOCK_MS, 0L)
        if (lastUnlock == 0L) return true
        val elapsedSec = (System.currentTimeMillis() - lastUnlock) / 1000L
        return elapsedSec >= timeoutSec
    }

    private fun isValidPinFormat(pin: String): Boolean =
        pin.length in 4..8 && pin.all { it.isDigit() }

    private fun deriveHash(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, PBKDF2_ITERATIONS, 256)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec)
                .encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun getOrCreateKeystoreKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private fun encryptWithKeystore(plain: ByteArray): String {
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKeystoreKey())
        val iv = cipher.iv
        val cipherText = cipher.doFinal(plain)
        return Base64.encodeToString(iv, Base64.NO_WRAP) + ":" +
            Base64.encodeToString(cipherText, Base64.NO_WRAP)
    }

    private fun decryptWithKeystore(encoded: String): ByteArray {
        val parts = encoded.split(":")
        require(parts.size == 2) { "Invalid encrypted blob" }
        val iv = Base64.decode(parts[0], Base64.NO_WRAP)
        val cipherText = Base64.decode(parts[1], Base64.NO_WRAP)
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKeystoreKey(), GCMParameterSpec(128, iv))
        return cipher.doFinal(cipherText)
    }

    companion object {
        private const val PREFS_NAME = "neonglass_security_lock"
        private const val KEY_LOCK_ENABLED = "lock_enabled"
        private const val KEY_BIOMETRIC_ENABLED = "biometric_enabled"
        private const val KEY_AUTO_LOCK_SECONDS = "auto_lock_seconds"
        private const val KEY_PIN_BLOB = "pin_blob"
        private const val KEY_LAST_UNLOCK_MS = "last_unlock_ms"
        private const val DEFAULT_AUTO_LOCK_SECONDS = 60
        private const val PBKDF2_ITERATIONS = 100_000
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "neonglass_settings_lock_key"
        private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
    }
}

