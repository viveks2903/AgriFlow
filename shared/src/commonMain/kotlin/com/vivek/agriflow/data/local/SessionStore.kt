package com.vivek.agriflow.data.local

import com.vivek.agriflow.domain.models.User
import com.russhwolf.settings.Settings
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class SessionStore(
    private val settings: Settings,
    private val json: Json,
) {
    fun saveUser(user: User) {
        settings.putString(KEY_CURRENT_USER, json.encodeToString(user))
    }

    fun getUser(): User? =
        settings.getStringOrNull(KEY_CURRENT_USER)?.let {
            runCatching { json.decodeFromString<User>(it) }.getOrNull()
        }

    fun clear() {
        settings.remove(KEY_CURRENT_USER)
    }

    private companion object {
        private const val KEY_CURRENT_USER = "auth_current_user"
    }
}
