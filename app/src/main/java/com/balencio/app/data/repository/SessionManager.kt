package com.balencio.app.data.repository

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class SessionManager(context: Context) {

    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val prefs = EncryptedSharedPreferences.create(
        context,
        "balencio_session",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    companion object {
        private const val KEY_USER_ID = "user_id"
        private const val KEY_LOGGED_IN = "is_logged_in"
        private const val NO_USER = -1L
    }

    fun saveSession(userId: Long) {
        prefs.edit()
            .putLong(KEY_USER_ID, userId)
            .putBoolean(KEY_LOGGED_IN, true)
            .apply()
    }

    fun getUserId(): Long = prefs.getLong(KEY_USER_ID, NO_USER)

    fun isLoggedIn(): Boolean = prefs.getBoolean(KEY_LOGGED_IN, false) && getUserId() != NO_USER

    fun clearSession() {
        prefs.edit().clear().apply()
    }
}
