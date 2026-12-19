package com.hidespace.app

import android.content.Context
import java.security.MessageDigest
import java.security.SecureRandom

// Lưu mật khẩu dạng hash (SHA-256 + salt) trong SharedPreferences riêng của app.
object LockStore {
    const val NONE = "none"
    const val PIN = "pin"
    const val PATTERN = "pattern"

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("lock", Context.MODE_PRIVATE)

    fun type(ctx: Context): String = prefs(ctx).getString("type", NONE) ?: NONE

    fun isSet(ctx: Context) = type(ctx) != NONE

    fun set(ctx: Context, type: String, secret: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }.toHex()
        prefs(ctx).edit()
            .putString("type", type)
            .putString("salt", salt)
            .putString("hash", hash(salt, secret))
            .apply()
    }

    fun verify(ctx: Context, secret: String): Boolean {
        val p = prefs(ctx)
        val salt = p.getString("salt", null) ?: return false
        val stored = p.getString("hash", null) ?: return false
        return MessageDigest.isEqual(stored.toByteArray(), hash(salt, secret).toByteArray())
    }

    private fun hash(salt: String, secret: String): String =
        MessageDigest.getInstance("SHA-256").digest((salt + secret).toByteArray()).toHex()

    private fun ByteArray.toHex() = joinToString("") { "%02x".format(it) }
}
