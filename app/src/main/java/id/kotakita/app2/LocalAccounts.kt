package id.kotakita.app2

import android.content.Context
import android.util.Base64
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import org.json.JSONArray
import org.json.JSONObject

data class LocalAccount(val username: String, val role: String)

object LocalAccounts {
    private const val PREFS = "kota_kita_app"
    private const val KEY = "local_accounts"
    private const val ITERATIONS = 120_000
    private const val KEY_BITS = 256

    fun all(context: Context): List<LocalAccount> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]") ?: "[]"
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { i ->
                val item = array.optJSONObject(i) ?: return@mapNotNull null
                LocalAccount(item.optString("username"), item.optString("role"))
            }
        }.getOrDefault(emptyList())
    }

    fun ownerExists(context: Context): Boolean = all(context).any { it.role == "Owner" }

    fun create(context: Context, username: String, password: String, role: String): String? {
        val clean = username.trim()
        if (clean.length < 3) return "Username minimal 3 karakter."
        if (password.length < 8) return "Password minimal 8 karakter."
        if (role !in listOf("Owner", "Admin", "Operator", "Viewer")) return "Role tidak valid."
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val array = runCatching { JSONArray(prefs.getString(KEY, "[]") ?: "[]") }.getOrDefault(JSONArray())
        for (i in 0 until array.length()) {
            if (array.optJSONObject(i)?.optString("username")?.equals(clean, ignoreCase = true) == true) {
                return "Username sudah digunakan."
            }
        }
        if (role == "Owner" && ownerExists(context)) return "Akun Owner sudah dibuat."
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = derive(password, salt)
        array.put(JSONObject().apply {
            put("username", clean)
            put("role", role)
            put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            put("hash", Base64.encodeToString(hash, Base64.NO_WRAP))
            put("active", true)
        })
        prefs.edit().putString(KEY, array.toString()).apply()
        return null
    }

    fun authenticate(context: Context, username: String, password: String): LocalAccount? {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]") ?: "[]"
        val array = runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            if (!item.optBoolean("active", true) || !item.optString("username").equals(username.trim(), true)) continue
            val salt = runCatching { Base64.decode(item.optString("salt"), Base64.NO_WRAP) }.getOrNull() ?: continue
            val expected = runCatching { Base64.decode(item.optString("hash"), Base64.NO_WRAP) }.getOrNull() ?: continue
            val actual = derive(password, salt)
            if (java.security.MessageDigest.isEqual(expected, actual)) {
                return LocalAccount(item.optString("username"), item.optString("role"))
            }
        }
        return null
    }

    private fun derive(password: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_BITS)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
