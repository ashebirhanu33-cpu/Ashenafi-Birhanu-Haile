package com.example.util

import java.security.MessageDigest

object SecurityUtils {
    private const val SALT = "BSZ-SALT::"
    const val MAX_FAILS = 5
    const val LOCK_DURATION_MS = 5 * 60 * 1000L
    const val IDLE_TIMEOUT_MS = 15 * 60 * 1000L

    fun hashPassword(password: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest((SALT + password).toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
