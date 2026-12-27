package com.balencio.app.data.repository

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/** Remembers who is logged in on this phone. */
class SessionManager(context: Context) {

    private val prefs = open(context.applicationContext)

    fun saveSession(userId: Long) {
        prefs.edit().putLong(KEY_USER_ID, userId).putBoolean(KEY_LOGGED_IN, true).apply()
    }

    fun getUserId(): Long = prefs.getLong(KEY_USER_ID, NO_USER)

    fun isLoggedIn(): Boolean = prefs.getBoolean(KEY_LOGGED_IN, false) && getUserId() != NO_USER

    fun clearSession() = prefs.edit().clear().apply()

    companion object {
        private const val FILE = "balencio_session"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_LOGGED_IN = "is_logged_in"
        private const val NO_USER = -1L

        private var opened: Pair<Context, SharedPreferences>? = null

        @Synchronized
        private fun open(app: Context): SharedPreferences {
            opened?.let { (context, prefs) -> if (context === app) return prefs }
            return openSafely(app).also { opened = app to it }
        }

        /**
         * The file is locked with a key that never leaves this phone. If the file was copied here
         * from a backup it cannot be unlocked, so start again signed out instead of crashing.
         * A phone with no working key store gets a plain file: it only holds the account's row number.
         */
        private fun openSafely(app: Context): SharedPreferences =
            runCatching { encrypted(app) }
                .recoverCatching { app.deleteSharedPreferences(FILE); encrypted(app) }
                .getOrElse { app.getSharedPreferences("${FILE}_plain", Context.MODE_PRIVATE) }

        private fun encrypted(app: Context): SharedPreferences {
            val key = MasterKey.Builder(app).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build()
            return EncryptedSharedPreferences.create(
                app, FILE, key,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            ).also { it.getLong(KEY_USER_ID, NO_USER) }
        }
    }
}
