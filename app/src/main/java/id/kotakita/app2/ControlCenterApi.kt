package id.kotakita.app2

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object ControlCenterApi {
    suspend fun request(baseUrl: String, path: String, method: String = "GET", body: JSONObject? = null, token: String? = null): JSONObject =
        withContext(Dispatchers.IO) {
            val clean = baseUrl.trim().trimEnd('/')
            require(clean.startsWith("https://") || clean.startsWith("http://10.") ||
                    clean.startsWith("http://192.168.") || clean.startsWith("http://localhost")) {
                "Gunakan alamat HTTPS untuk backend publik."
            }
            val connection = (URL(clean + path).openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = 8000
                readTimeout = 10000
                setRequestProperty("Accept", "application/json")
                if (token != null) setRequestProperty("Authorization", "Bearer $token")
                if (body != null) {
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                }
            }
            try {
                if (body != null) connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                val status = connection.responseCode
                val stream = if (status in 200..299) connection.inputStream else connection.errorStream
                val raw = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                val result = runCatching { JSONObject(raw) }.getOrElse {
                    throw IllegalStateException("Respons backend tidak valid (HTTP $status).")
                }
                if (status !in 200..299 || result.optBoolean("ok", true).not()) {
                    throw IllegalStateException(result.optString("error").ifBlank { "Backend menolak permintaan (HTTP $status)." })
                }
                result
            } finally {
                connection.disconnect()
            }
        }

    suspend fun setupSession(baseUrl: String, pin: String): JSONObject =
        request(baseUrl, "/api/v1/setup/session", "POST", JSONObject().put("setup_pin", pin))

    suspend fun diagnostics(baseUrl: String, token: String): JSONObject =
        request(baseUrl, "/api/v1/diagnostics?limit=100", token = token)

    suspend fun notifications(baseUrl: String, token: String): JSONObject =
        request(baseUrl, "/api/v1/notifications?limit=50", token = token)

    suspend fun clearNotifications(baseUrl: String, token: String): JSONObject =
        request(baseUrl, "/api/v1/notifications", "DELETE", token = token)

    suspend fun reportDiagnostic(baseUrl: String, token: String, operation: String, code: String, message: String, endpoint: String = ""): JSONObject =
        request(baseUrl, "/api/v1/diagnostics", "POST",
            JSONObject().put("source", "client").put("operation", operation)
                .put("code", code).put("message", message.take(500))
                .put("endpoint", endpoint).put("level", "error"), token)

    suspend fun health(baseUrl: String) = request(baseUrl, "/api/v1/health")
    suspend fun botStatus(baseUrl: String, token: String) = request(baseUrl, "/api/v1/bots/status", token = token)
    suspend fun setupStatus(baseUrl: String) = request(baseUrl, "/api/v1/setup/status")
    suspend fun bootstrap(baseUrl: String, pin: String, username: String, password: String): JSONObject =
        request(baseUrl, "/api/v1/setup/bootstrap", "POST", JSONObject().put("setup_pin", pin).put("username", username).put("password", password))
    suspend fun login(baseUrl: String, username: String, password: String): JSONObject =
        request(baseUrl, "/api/v1/auth/login", "POST", JSONObject().put("username", username).put("password", password))
    suspend fun accounts(baseUrl: String, token: String) = request(baseUrl, "/api/v1/accounts", token = token)
    suspend fun createAccount(baseUrl: String, token: String, username: String, displayName: String, password: String, role: String): JSONObject =
        request(baseUrl, "/api/v1/accounts", "POST", JSONObject().put("username", username).put("display_name", displayName).put("password", password).put("role", role), token)
    suspend fun setActive(baseUrl: String, token: String, id: String, active: Boolean) =
        request(baseUrl, "/api/v1/accounts/$id", "PATCH", JSONObject().put("active", active), token)
    suspend fun deleteAccount(baseUrl: String, token: String, id: String) =
        request(baseUrl, "/api/v1/accounts/$id", "DELETE", token = token)

    suspend fun updateProfile(
        baseUrl: String, token: String, displayName: String,
        photoBase64: String?, currentPassword: String, newPassword: String
    ): JSONObject {
        val body = JSONObject().put("display_name", displayName)
        if (photoBase64 != null) body.put("profile_photo", photoBase64)
        if (newPassword.isNotBlank()) {
            body.put("current_password", currentPassword)
            body.put("new_password", newPassword)
        }
        return request(baseUrl, "/api/v1/auth/profile", "PATCH", body, token)
    }
}
