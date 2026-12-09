package com.mylearn.tracker.platform

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import java.security.KeyStore
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import org.json.JSONObject

/**
 * A byte-compatible port of expo-secure-store 58 on Android (its "aes" scheme, without user authentication), so
 * the values the RN app saved (the app lock) are read after the Kotlin app is installed over it, and the other way
 * round. Same SharedPreferences file ("SecureStore"), entry name ("key_v1-<key>"), Keystore alias
 * ("AES/GCM/NoPadding:key_v1:keystoreUnauthenticated", or "AES/GCM/NoPadding:key_v1" for entries from older versions)
 * and JSON item ({ct, iv, tlen, scheme, usesKeystoreSuffix, keystoreAlias, requireAuthentication}).
 */
object SecureStore {
    private const val TAG = "SecureStore"
    private const val PREFS = "SecureStore"
    private const val SERVICE = "key_v1"
    private const val PROVIDER = "AndroidKeyStore"
    private const val CIPHER = "AES/GCM/NoPadding"
    private const val LEGACY_ALIAS = "$CIPHER:$SERVICE"
    private const val ALIAS = "$LEGACY_ALIAS:keystoreUnauthenticated"
    private const val MIN_TAG_BITS = 96

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun entryName(key: String) = "$SERVICE-$key"

    private fun keyStore(): KeyStore = KeyStore.getInstance(PROVIDER).apply { load(null) }

    private fun secretKey(alias: String): SecretKey? = (keyStore().getEntry(alias, null) as? KeyStore.SecretKeyEntry)?.secretKey

    private fun getOrCreateKey(): SecretKey = secretKey(ALIAS) ?: KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVIDER).run {
        init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setKeySize(256)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setUserAuthenticationRequired(false)
                .build()
        )
        generateKey()
    }

    /** The stored text, or null when there is none or it can no longer be decrypted (the entry is then removed). */
    fun get(context: Context, key: String): String? {
        val prefs = prefs(context)
        val raw = prefs.getString(entryName(key), null) ?: prefs.getString(key, null) ?: return null
        val item = JSONObject(raw)
        val scheme = item.optString("scheme")
        require(scheme == "aes") { "SecureStore: unsupported scheme '$scheme' for $key" }
        val secret = secretKey(if (item.optBoolean("usesKeystoreSuffix", false)) ALIAS else LEGACY_ALIAS) ?: run {
            // app reinstalled: the Keystore key is gone, so the value can never be read again
            Log.w(TAG, "No Keystore key for $key; removing it")
            delete(context, key)
            return null
        }
        val tagBits = item.getInt("tlen")
        require(tagBits >= MIN_TAG_BITS) { "SecureStore: authentication tag too short for $key" }
        val cipher = Cipher.getInstance(CIPHER)
        cipher.init(Cipher.DECRYPT_MODE, secret, GCMParameterSpec(tagBits, Base64.decode(item.getString("iv"), Base64.DEFAULT)))
        return try {
            String(cipher.doFinal(Base64.decode(item.getString("ct"), Base64.DEFAULT)), Charsets.UTF_8)
        } catch (_: AEADBadTagException) {
            Log.w(TAG, "Entry $key is out of step with the Keystore; removing it")
            delete(context, key)
            null
        }
    }

    fun set(context: Context, key: String, value: String) {
        val cipher = Cipher.getInstance(CIPHER)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val gcm = cipher.parameters.getParameterSpec(GCMParameterSpec::class.java)
        val item = JSONObject()
            .put("ct", Base64.encodeToString(cipher.doFinal(value.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP))
            .put("iv", Base64.encodeToString(gcm.iv, Base64.NO_WRAP))
            .put("tlen", gcm.tLen)
            .put("scheme", "aes")
            .put("usesKeystoreSuffix", true)
            .put("keystoreAlias", SERVICE)
            .put("requireAuthentication", false)
        val prefs = prefs(context)
        check(prefs.edit().putString(entryName(key), item.toString()).commit()) { "SecureStore: could not write $key" }
        if (prefs.contains(key)) prefs.edit().remove(key).apply()
    }

    fun delete(context: Context, key: String) {
        prefs(context).edit().remove(entryName(key)).remove(key).commit()
    }
}
