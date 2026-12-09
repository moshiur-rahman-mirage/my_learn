package com.mylearn.tracker.platform

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/** Pairing secrets stay encrypted in the Android Keystore, not in app_meta. */
object SyncSecrets {
    private const val NAME = "tomo_sync_secrets"
    private const val TOKEN = "pairing_token"
    private const val URL = "server_url"

    private fun prefs(context: Context) = EncryptedSharedPreferences.create(
        context,
        NAME,
        MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    fun save(context: Context, url: String, token: String) {
        prefs(context).edit().putString(URL, url).putString(TOKEN, token).apply()
    }

    fun clear(context: Context) {
        prefs(context).edit().remove(URL).remove(TOKEN).apply()
    }

    fun url(context: Context): String? = prefs(context).getString(URL, null)

    fun token(context: Context): String? = prefs(context).getString(TOKEN, null)
}
