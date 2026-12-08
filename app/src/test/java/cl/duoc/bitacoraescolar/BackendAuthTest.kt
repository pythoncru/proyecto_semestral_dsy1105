package cl.duoc.bitacoraescolar

import cl.duoc.bitacoraescolar.data.remote.ApiException
import cl.duoc.bitacoraescolar.data.remote.BackendAuth
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.InputStream
import java.net.ServerSocket
import kotlin.concurrent.thread

// Un servidor falso en el PC reemplaza al backend real
class BackendAuthTest {

    private lateinit var servidor: ServerSocket
    private lateinit var urlOriginal: String

    @Before
    fun encender() {
        urlOriginal = BackendAuth.BASE_URL
        servidor = ServerSocket(0)
        BackendAuth.BASE_URL = "http://127.0.0.1:${servidor.localPort}/api"
        BackendAuth.clear()
        thread(isDaemon = true) {
            while (!servidor.isClosed) {
                runCatching { servidor.accept().use { socket ->
                    val entrada = socket.getInputStream()
                    val cabecera = leerCabecera(entrada)
                    val largo = Regex("(?i)content-length: *(\\d+)").find(cabecera)?.groupValues?.get(1)?.toInt() ?: 0
                    var cuerpo = ""
                    repeat(largo) { cuerpo += entrada.read().toChar() }
                    val (estado, json) = when {
                        cuerpo.contains("mala") -> 401 to "{}"
                        cabecera.contains("/auth/login") -> 200 to """{"token":"abc","usuario":{"id":"1"}}"""
                        cabecera.contains("/mobile/vencida") -> 401 to """{"message":"Sesion vencida"}"""
                        cabecera.contains("/mobile/falla") -> 500 to "texto"
                        else -> 200 to """{"ok":true}"""
                    }
                    val datos = json.toByteArray()
                    val salida = socket.getOutputStream()
                    salida.write("HTTP/1.1 $estado X\r\nContent-Length: ${datos.size}\r\nConnection: close\r\n\r\n".toByteArray())
                    salida.write(datos)
                    salida.flush()
                } }
            }
        }
    }

    private fun leerCabecera(entrada: InputStream): String {
        val texto = StringBuilder()
        while (!texto.endsWith("\r\n\r\n")) {
            val c = entrada.read()
            if (c < 0) break
            texto.append(c.toChar())
        }
        return texto.toString()
    }

    @After
    fun apagar() {
        servidor.close()
        BackendAuth.BASE_URL = urlOriginal
        BackendAuth.clear()
    }

    @Test
    fun `login guarda el token y permite pedir datos`() = runBlocking {
        assertEquals("1", BackendAuth.login("a@duoc.cl", "123456").getString("id"))
        assertEquals("abc", BackendAuth.token)
        assertTrue(BackendAuth.request("bitacoras").contains("ok"))
        assertTrue(BackendAuth.request("curso", "POST", JSONObject().put("curso", "x")).contains("ok"))

        val error = runCatching { BackendAuth.request("falla") }.exceptionOrNull() as ApiException
        assertEquals(500, error.status)
        runCatching { BackendAuth.request("vencida") }
        assertNull(BackendAuth.token)
    }

    @Test
    fun `login rechazado y peticion sin sesion fallan`() = runBlocking {
        assertTrue(runCatching { BackendAuth.login("a@duoc.cl", "mala") }.isFailure)
        assertTrue(runCatching { BackendAuth.request("bitacoras") }.isFailure)
    }
}
