package com.example.data.security

import android.content.Context
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.securityDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "duebook_security_prefs")

data class SecurityState(
  val isPinEnabled: Boolean = false,
  val lockOnLaunch: Boolean = true,
  val lastBackupTimestamp: Long? = null,
)

class SecurityPreferences(private val context: Context) {
  private object Keys {
    val PIN_ENABLED = booleanPreferencesKey("pin_enabled")
    val PIN_HASH = stringPreferencesKey("pin_hash")
    val PIN_SALT = stringPreferencesKey("pin_salt")
    val LOCK_ON_LAUNCH = booleanPreferencesKey("lock_on_launch")
    val LAST_BACKUP_AT = longPreferencesKey("last_backup_at")
  }

  val securityState: Flow<SecurityState> =
    context.securityDataStore.data.map { prefs ->
      SecurityState(
        isPinEnabled = prefs[Keys.PIN_ENABLED] == true && !prefs[Keys.PIN_HASH].isNullOrBlank(),
        lockOnLaunch = prefs[Keys.LOCK_ON_LAUNCH] ?: true,
        lastBackupTimestamp = prefs[Keys.LAST_BACKUP_AT],
      )
    }

  suspend fun enablePin(pin: String) {
    require(pin.matches(Regex("^\\d{4}$"))) { "PIN must be 4 digits." }
    val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
    val hash = hashPin(pin, salt)
    context.securityDataStore.edit { prefs ->
      prefs[Keys.PIN_ENABLED] = true
      prefs[Keys.PIN_SALT] = Base64.encodeToString(salt, Base64.NO_WRAP)
      prefs[Keys.PIN_HASH] = Base64.encodeToString(hash, Base64.NO_WRAP)
      prefs[Keys.LOCK_ON_LAUNCH] = true
    }
  }

  suspend fun verifyPin(pin: String): Boolean {
    if (!pin.matches(Regex("^\\d{4}$"))) return false
    val prefs = context.securityDataStore.data.first()
    val storedSaltB64 = prefs[Keys.PIN_SALT] ?: return false
    val storedHashB64 = prefs[Keys.PIN_HASH] ?: return false
    val salt = Base64.decode(storedSaltB64, Base64.NO_WRAP)
    val expectedHash = Base64.decode(storedHashB64, Base64.NO_WRAP)
    val actualHash = hashPin(pin, salt)
    return MessageDigest.isEqual(expectedHash, actualHash)
  }

  suspend fun disablePin(currentPin: String): Boolean {
    if (!verifyPin(currentPin)) return false
    context.securityDataStore.edit { prefs ->
      prefs[Keys.PIN_ENABLED] = false
      prefs.remove(Keys.PIN_HASH)
      prefs.remove(Keys.PIN_SALT)
    }
    return true
  }

  suspend fun setLockOnLaunch(enabled: Boolean) {
    context.securityDataStore.edit { prefs -> prefs[Keys.LOCK_ON_LAUNCH] = enabled }
  }

  suspend fun recordBackupTimestamp(timestamp: Long = System.currentTimeMillis()) {
    context.securityDataStore.edit { prefs -> prefs[Keys.LAST_BACKUP_AT] = timestamp }
  }

  private fun hashPin(pin: String, salt: ByteArray): ByteArray {
    val spec = PBEKeySpec(pin.toCharArray(), salt, 65_536, 256)
    val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
    return factory.generateSecret(spec).encoded
  }
}
