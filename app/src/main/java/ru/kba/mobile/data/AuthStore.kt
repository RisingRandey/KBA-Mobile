package ru.kba.mobile.data

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.google.gson.Gson

class AuthStore(context: Context) {
    private val gson = Gson()
    private val prefs by lazy {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            "kba_secure_auth",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    fun save(user: AuthResponse) {
        prefs.edit().putString("auth_user", gson.toJson(user)).apply()
    }

    fun user(): AuthResponse? = runCatching {
        prefs.getString("auth_user", null)?.let { gson.fromJson(it, AuthResponse::class.java) }
    }.getOrNull()

    fun clear() { prefs.edit().clear().apply() }

    fun authorizationHeader(): String? = user()?.let {
        "{\"user_id\":${it.userId},\"user_group\":\"${it.userGroup.replace("\\", "\\\\").replace("\"", "\\\"")}\"}"
    }
}
