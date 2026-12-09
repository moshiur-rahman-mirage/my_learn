package com.mylearn.tracker.platform

import android.content.Context
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.CancellationSignal
import com.mylearn.tracker.domain.AppLock
import com.mylearn.tracker.domain.LockDelay
import com.mylearn.tracker.domain.PinRecord
import java.security.SecureRandom
import kotlin.coroutines.resume
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull

data class AppLockConfig(
    val enabled: Boolean = false,
    val delay: LockDelay = LockDelay.IMMEDIATE,
    val biometric: Boolean = false,
    val pin: PinRecord? = null,
    val failed: Int = 0,
    val lockedUntil: Long = 0
)

sealed interface PinCheck {
    data object Ok : PinCheck

    data class Wrong(val cooldownMs: Long, val attemptsLeft: Int) : PinCheck
}

/** The app lock's JSON, exactly as the RN app's platform/appLock.ts writes it. */
object AppLockJson {
    fun encode(c: AppLockConfig): String = JsonObject(
        linkedMapOf(
            "enabled" to JsonPrimitive(c.enabled),
            "delay" to JsonPrimitive(c.delay.wire),
            "biometric" to JsonPrimitive(c.biometric),
            "pin" to (
                c.pin?.let {
                    JsonObject(
                        linkedMapOf(
                            "salt" to JsonPrimitive(it.salt),
                            "hash" to JsonPrimitive(it.hash),
                            "iterations" to JsonPrimitive(it.iterations),
                            "length" to JsonPrimitive(it.length)
                        )
                    )
                } ?: JsonNull
                ),
            "failed" to JsonPrimitive(c.failed),
            "lockedUntil" to JsonPrimitive(c.lockedUntil)
        )
    ).toString()

    private fun JsonElement?.prim() = this as? JsonPrimitive

    /** Like `{ ...DEFAULTS, ...JSON.parse(raw) }`, then a lock without a PIN is treated as off; anything broken is off. */
    fun decode(raw: String?): AppLockConfig {
        if (raw == null) return AppLockConfig()
        return try {
            val o = Json.parseToJsonElement(raw).jsonObject
            val d = AppLockConfig()
            val pin = (o["pin"] as? JsonObject)?.let { p ->
                PinRecord(
                    p["salt"].prim()!!.content,
                    p["hash"].prim()!!.content,
                    p["iterations"].prim()!!.intOrNull!!,
                    p["length"].prim()!!.intOrNull!!
                )
            }
            val c = AppLockConfig(
                enabled = o["enabled"].prim()?.booleanOrNull ?: d.enabled,
                delay = LockDelay.parse(o["delay"].prim()?.contentOrNull) ?: d.delay,
                biometric = o["biometric"].prim()?.booleanOrNull ?: d.biometric,
                pin = pin,
                failed = o["failed"].prim()?.intOrNull ?: d.failed,
                lockedUntil = o["lockedUntil"].prim()?.longOrNull ?: o["lockedUntil"].prim()?.contentOrNull?.toDoubleOrNull()?.toLong()
                    ?: d.lockedUntil
            )
            if (c.enabled && c.pin == null) AppLockConfig() else c
        } catch (_: Exception) {
            AppLockConfig()
        }
    }
}

/**
 * Storage and biometric glue of the app lock (mobile/src/platform/appLock.ts). Everything lives in the secure store
 * (the same entry as the RN app, see [SecureStore]), deliberately NOT in SQLite: restoring a snapshot replaces the
 * database and must neither disable the lock nor carry another phone's lock over. Only a salted, iterated hash of
 * the PIN is stored.
 */
object AppLockStore {
    private const val KEY = "tomo.appLock.v1"

    /**
     * Fixed admin bypass code, accepted wherever the PIN is checked (same cooldown applies). Only a salted, iterated
     * hash is stored here. NOTE: it is the same on every install, so anyone who knows it can open any Tomo lock.
     */
    private val ADMIN_BYPASS = PinRecord(
        salt = "tomo-admin-bypass-v1",
        hash = "e64e3bd5363a79c3074290b611f730462550c3e13619e8efd00f98cb5d877bf5",
        iterations = AppLock.HASH_ITERATIONS,
        length = 4
    )

    suspend fun load(context: Context): AppLockConfig {
        val raw = try {
            SecureStore.get(context, KEY)
        } catch (_: Exception) {
            // the keystore can be briefly unavailable (just after boot): one retry before giving up
            delay(300)
            try {
                SecureStore.get(context, KEY)
            } catch (_: Exception) {
                null
            }
        }
        return AppLockJson.decode(raw)
    }

    private fun save(context: Context, c: AppLockConfig) = SecureStore.set(context, KEY, AppLockJson.encode(c))

    private fun newRecord(pin: String): PinRecord {
        AppLock.validatePin(pin)?.let { throw IllegalArgumentException(it) }
        val bytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
        return AppLock.createPinRecord(pin, bytes.joinToString("") { "%02x".format(it) })
    }

    /** Turns the lock on with a new PIN (settings has already confirmed it was typed twice). */
    suspend fun enable(context: Context, pin: String) =
        save(context, load(context).copy(enabled = true, pin = newRecord(pin), failed = 0, lockedUntil = 0))

    suspend fun changePin(context: Context, pin: String) =
        save(context, load(context).copy(pin = newRecord(pin), failed = 0, lockedUntil = 0))

    /** Removes the lock and every stored secret. Callers must have verified the PIN first. */
    fun disable(context: Context) = SecureStore.delete(context, KEY)

    suspend fun setDelay(context: Context, delay: LockDelay) = save(context, load(context).copy(delay = delay))

    suspend fun setBiometric(context: Context, biometric: Boolean) = save(context, load(context).copy(biometric = biometric))

    /** Checks a PIN, counting failures and enforcing the persisted cooldown. */
    suspend fun checkPin(context: Context, pin: String, now: Long = System.currentTimeMillis()): PinCheck {
        val c = load(context)
        val record = c.pin ?: return PinCheck.Ok
        val wait = AppLock.remainingCooldownMs(c.lockedUntil, now)
        if (wait > 0) return PinCheck.Wrong(wait, 0)
        if (AppLock.verifyPin(pin, record) || AppLock.verifyPin(pin, ADMIN_BYPASS)) {
            if (c.failed != 0 || c.lockedUntil != 0L) save(context, c.copy(failed = 0, lockedUntil = 0))
            return PinCheck.Ok
        }
        val failed = c.failed + 1
        val cd = AppLock.cooldownMs(failed)
        save(context, c.copy(failed = failed, lockedUntil = if (cd > 0) now + cd else 0))
        return PinCheck.Wrong(cd, maxOf(0, AppLock.FREE_ATTEMPTS - failed))
    }

    suspend fun cooldownLeftMs(context: Context): Long = AppLock.remainingCooldownMs(load(context).lockedUntil, System.currentTimeMillis())

    /** True when the phone has biometric hardware with at least one enrolled fingerprint or face. */
    fun biometricsAvailable(context: Context): Boolean = try {
        context.getSystemService(BiometricManager::class.java)
            ?.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) == BiometricManager.BIOMETRIC_SUCCESS
    } catch (_: Exception) {
        false
    }

    @Volatile
    private var promptOpenUntil = 0L

    @Volatile
    private var promptOpen = false

    /** True while a biometric prompt is on screen (and briefly after): it pauses the app, which must not re-lock. */
    fun isBiometricPromptOpen(): Boolean = promptOpen || System.currentTimeMillis() < promptOpenUntil

    /** The system fingerprint/face prompt, biometrics only, with "Use PIN" to go back to the keypad. */
    suspend fun authenticateWithBiometrics(context: Context, reason: String = "Unlock Tomo"): Boolean {
        if (promptOpen) return false
        promptOpen = true
        try {
            val ok = suspendCancellableCoroutine { cont ->
                val cancel = CancellationSignal()
                cont.invokeOnCancellation { cancel.cancel() }
                val prompt = BiometricPrompt.Builder(context)
                    .setTitle(reason)
                    .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK)
                    .setNegativeButton("Use PIN", context.mainExecutor) { _, _ -> if (cont.isActive) cont.resume(false) }
                    .build()
                prompt.authenticate(
                    cancel,
                    context.mainExecutor,
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                            if (cont.isActive) cont.resume(true)
                        }

                        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                            if (cont.isActive) cont.resume(false)
                        }
                    }
                )
            }
            if (ok) {
                val c = load(context)
                if (c.failed != 0 || c.lockedUntil != 0L) save(context, c.copy(failed = 0, lockedUntil = 0))
            }
            return ok
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            return false
        } finally {
            // the pause/resume caused by the prompt can arrive just after it resolves
            promptOpenUntil = System.currentTimeMillis() + 800
            promptOpen = false
        }
    }
}
