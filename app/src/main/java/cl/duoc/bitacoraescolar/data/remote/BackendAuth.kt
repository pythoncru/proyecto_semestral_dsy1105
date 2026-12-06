package cl.duoc.bitacoraescolar.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object BackendAuth {
    const val BASE_URL = "http://10.0.2.2:8080/api"
    @Volatile var token: String? = null
        private set

    suspend fun login(email: String, password: String): JSONObject = withContext(Dispatchers.IO) {
        token = null
        val connection = URL("$BASE_URL/auth/login").openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 10000
            connection.readTimeout = 10000
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")
            val body = JSONObject().put("rut", email.trim()).put("contrasena", password)
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            if (connection.responseCode !in 200..299) error("Inicio de sesión rechazado por el servidor (HTTP ${connection.responseCode})")
            val result = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            val user = result.getJSONObject("usuario")
            token = result.getString("token")
            user
        } finally { connection.disconnect() }
    }
    suspend fun request(path: String, method: String = "GET", body: JSONObject? = null): String = withContext(Dispatchers.IO) {
        val session = token ?: error("Inicia sesión nuevamente")
        val c = URL("$BASE_URL/mobile/$path").openConnection() as HttpURLConnection
        try {
            c.requestMethod = method
            c.connectTimeout = 10000; c.readTimeout = 20000
            c.setRequestProperty("Authorization", "Bearer $session")
            if (body != null) { c.doOutput = true; c.setRequestProperty("Content-Type", "application/json"); c.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) } }
            val status = c.responseCode
            if (status !in 200..299) {
                val raw = c.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                val message = runCatching { JSONObject(raw).optString("message") }.getOrDefault("")
                if (status == 401 && token == session) clear()
                throw ApiException(status, message.ifBlank { "Error del servidor" })
            }
            c.inputStream.bufferedReader().use { it.readText() }
        } finally { c.disconnect() }
    }
    fun clear() { token = null }
}

class ApiException(val status: Int, message: String) : Exception("$message (HTTP $status)")
