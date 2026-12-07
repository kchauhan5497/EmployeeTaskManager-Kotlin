package com.example.employeetaskmanager.data.auth

import android.content.Context
import android.content.SharedPreferences
import com.example.employeetaskmanager.data.auth.model.UserSession

open class SessionManager(context: Context? = null) {

    private val prefs: SharedPreferences? = context?.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    open fun saveSession(session: UserSession) {
        prefs?.edit()?.apply {
            putString(KEY_USER_ID, session.userId)
            putString(KEY_EMAIL, session.email)
            putString(KEY_FULL_NAME, session.fullName)
            putString(KEY_ROLE, session.role)
            putString(KEY_TOKEN, session.token)
            putLong(KEY_TIMESTAMP, session.loginTimestamp)
            apply()
        }
    }

    open fun getSession(): UserSession? {
        val prefs = prefs ?: return null
        val userId = prefs.getString(KEY_USER_ID, null) ?: return null
        val email = prefs.getString(KEY_EMAIL, "") ?: ""
        val fullName = prefs.getString(KEY_FULL_NAME, "") ?: ""
        val role = prefs.getString(KEY_ROLE, "") ?: ""
        val token = prefs.getString(KEY_TOKEN, null) ?: return null
        val timestamp = prefs.getLong(KEY_TIMESTAMP, 0L)

        return UserSession(
            userId = userId,
            email = email,
            fullName = fullName,
            role = role,
            token = token,
            loginTimestamp = timestamp
        )
    }

    open fun isLoggedIn(): Boolean {
        return getSession() != null
    }

    open fun clearSession() {
        prefs?.edit()?.clear()?.apply()
    }

    companion object {
        private const val PREF_NAME = "employee_store_visit_session"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_EMAIL = "email"
        private const val KEY_FULL_NAME = "full_name"
        private const val KEY_ROLE = "role"
        private const val KEY_TOKEN = "token"
        private const val KEY_TIMESTAMP = "login_timestamp"
    }
}
