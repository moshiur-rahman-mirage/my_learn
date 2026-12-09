package com.mylearn.tracker.domain

import java.security.MessageDigest
import java.util.Base64

/** SHA-256 and base64 (mobile/src/domain/hash.ts, base64.ts): plain Java here, no injection needed. */
object Codec {
    /** SHA-256 as lower-case hex of a UTF-8 string. */
    fun sha256Hex(text: String): String =
        MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }

    fun bytesToBase64(bytes: ByteArray): String = Base64.getEncoder().encodeToString(bytes)

    fun base64ToBytes(b64: String): ByteArray = Base64.getDecoder().decode(b64)
}
