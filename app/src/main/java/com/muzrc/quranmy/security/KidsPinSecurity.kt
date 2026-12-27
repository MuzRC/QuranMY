package com.muzrc.quranmy.security

import android.content.Context
import android.content.SharedPreferences
import android.os.SystemClock
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Pengurus keselamatan PIN 4-digit untuk kunci keluar Mod Kanak-Kanak.
 * Menggunakan hash SHA-256 (10,000 pusingan) + salt rawak 16-byte + perbandingan masa tetap,
 * serta sekatan automatik 30 saat selepas 5 percubaan salah.
 */
class KidsPinSecurity(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isPinEnabled(): Boolean {
        return !prefs.getString(KEY_PIN_HASH, null).isNullOrEmpty() &&
            !prefs.getString(KEY_PIN_SALT, null).isNullOrEmpty()
    }

    fun isValidPinFormat(pin: String): Boolean {
        return pin.length == 4 && pin.all { it.isDigit() }
    }

    fun setPin(pin: String): Boolean {
        if (!isValidPinFormat(pin)) return false
        val salt = ByteArray(16)
        SecureRandom().nextBytes(salt)
        val hash = computeHash(pin, salt)
        prefs.edit()
            .putString(KEY_PIN_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString(KEY_PIN_HASH, Base64.encodeToString(hash, Base64.NO_WRAP))
            .putInt(KEY_FAILED_ATTEMPTS, 0)
            .putLong(KEY_LOCKOUT_UNTIL_ELAPSED, 0L)
            .apply()
        return true
    }

    fun clearPin() {
        prefs.edit()
            .remove(KEY_PIN_SALT)
            .remove(KEY_PIN_HASH)
            .putInt(KEY_FAILED_ATTEMPTS, 0)
            .putLong(KEY_LOCKOUT_UNTIL_ELAPSED, 0L)
            .apply()
    }

    fun getRemainingLockoutSeconds(): Int {
        val until = prefs.getLong(KEY_LOCKOUT_UNTIL_ELAPSED, 0L)
        if (until <= 0L) return 0
        val now = SystemClock.elapsedRealtime()
        // Jika peranti baru di-reboot dan elapsedRealtime reset lebih kecil, kosongkan lockout lama
        if (until - now > LOCKOUT_DURATION_MS + 5000L) {
            prefs.edit().putLong(KEY_LOCKOUT_UNTIL_ELAPSED, 0L).putInt(KEY_FAILED_ATTEMPTS, 0).apply()
            return 0
        }
        val diff = until - now
        return if (diff > 0L) ((diff + 999L) / 1000L).toInt() else 0
    }

    fun verifyPin(inputPin: String): Boolean {
        if (getRemainingLockoutSeconds() > 0) return false
        val saltB64 = prefs.getString(KEY_PIN_SALT, null) ?: return false
        val hashB64 = prefs.getString(KEY_PIN_HASH, null) ?: return false
        return try {
            val salt = Base64.decode(saltB64, Base64.NO_WRAP)
            val expectedHash = Base64.decode(hashB64, Base64.NO_WRAP)
            val candidateHash = computeHash(inputPin, salt)
            val matched = MessageDigest.isEqual(expectedHash, candidateHash)
            if (matched) {
                prefs.edit()
                    .putInt(KEY_FAILED_ATTEMPTS, 0)
                    .putLong(KEY_LOCKOUT_UNTIL_ELAPSED, 0L)
                    .apply()
            } else {
                val fails = prefs.getInt(KEY_FAILED_ATTEMPTS, 0) + 1
                val editor = prefs.edit().putInt(KEY_FAILED_ATTEMPTS, fails)
                if (fails >= MAX_FAILED_ATTEMPTS) {
                    editor.putLong(
                        KEY_LOCKOUT_UNTIL_ELAPSED,
                        SystemClock.elapsedRealtime() + LOCKOUT_DURATION_MS
                    )
                    editor.putInt(KEY_FAILED_ATTEMPTS, 0)
                }
                editor.apply()
            }
            matched
        } catch (_: Exception) {
            false
        }
    }

    private fun computeHash(pin: String, salt: ByteArray): ByteArray {
        val digest = MessageDigest.getInstance("SHA-256")
        var current = salt + pin.toByteArray(Charsets.UTF_8)
        for (i in 0 until HASH_ITERATIONS) {
            digest.reset()
            current = digest.digest(current)
        }
        return current
    }

    companion object {
        private const val PREFS_NAME = "quranmy_kids_security"
        private const val KEY_PIN_SALT = "kids_pin_salt"
        private const val KEY_PIN_HASH = "kids_pin_hash"
        private const val KEY_FAILED_ATTEMPTS = "kids_pin_fails"
        private const val KEY_LOCKOUT_UNTIL_ELAPSED = "kids_pin_lockout"
        private const val HASH_ITERATIONS = 10_000
        private const val MAX_FAILED_ATTEMPTS = 5
        private const val LOCKOUT_DURATION_MS = 30_000L
    }
}
