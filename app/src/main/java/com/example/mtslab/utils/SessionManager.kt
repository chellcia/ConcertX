
package com.example.mtslab.utils

import android.content.Context
import android.content.SharedPreferences

class SessionManager(context: Context) {

    private val preferences: SharedPreferences =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREF_NAME = "ConcertXSession"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_IS_LOGGED_IN = "is_logged_in"
    }

    // Save user session after successful login
    fun createLoginSession(userID: Int) {
        preferences.edit()
            .putInt(KEY_USER_ID, userID)
            .putBoolean(KEY_IS_LOGGED_IN, true)
            .apply()
    }

    // Get currently logged-in user ID
    fun getUserID(): Int {
        return preferences.getInt(KEY_USER_ID, -1)
    }

    // Check whether user is logged in
    fun isLoggedIn(): Boolean {
        return preferences.getBoolean(KEY_IS_LOGGED_IN, false)
    }

    // Clear session when user logs out
    fun logout() {
        preferences.edit()
            .clear()
            .apply()
    }
}
