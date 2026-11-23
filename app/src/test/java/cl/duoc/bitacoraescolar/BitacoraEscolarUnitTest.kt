package cl.duoc.bitacoraescolar

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import cl.duoc.bitacoraescolar.data.database.AppDatabase
import cl.duoc.bitacoraescolar.data.model.EstadoRegistro
import cl.duoc.bitacoraescolar.data.model.RegistroEntity
import cl.duoc.bitacoraescolar.data.network.FeriadoDto
import cl.duoc.bitacoraescolar.data.network.RegistroDto
import cl.duoc.bitacoraescolar.data.repository.BitacoraRepository
import cl.duoc.bitacoraescolar.ui.dashboard.EstudianteViewModel
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BitacoraEscolarUnitTest {

    private lateinit var application: Application
    private lateinit var repository: BitacoraRepository
    private lateinit var estudianteViewModel: EstudianteViewModel

    @Before
    fun setUp() {
        application = ApplicationProvider.getApplicationContext()
        repository = BitacoraRepository(application)
        estudianteViewModel = EstudianteViewModel(application)
    }

    @After
    fun tearDown() {
        try {
            val db = AppDatabase.getDatabase(application)
            if (db.isOpen) {
                db.close()
            }
            AppDatabase::class.java.declaredFields.firstOrNull {
                it.type == AppDatabase::class.java
            }?.apply {
                isAccessible = true
                set(null, null)
            }
        } catch (_: Exception) {
        }
    }

    @Test
    fun `guardarRegistro rechaza contenido vacio o solo espacios`() {
        var resultadoExitoso = true
        var mensajeError: String? = null

        estudianteViewModel.guardarRegistro(
            bitacoraId = 1L,
            estudianteId = 3L,
            contenido = "   ",
            esEnvio = true
        ) { ok, error ->
            resultadoExitoso = ok
            mensajeError = error
        }

        assertFalse("No debe permitir guardar un registro vacío", resultadoExitoso)
        assertEquals("El contenido del registro no puede estar vacío", mensajeError)
    }

    @Test
    fun `guardarRegistro en repositorio persiste borrador en Room`() = runTest {
        val (bitacoraIdValida, estudianteIdValido) = withContext(Dispatchers.IO) {
            withTimeout(5000) {
                val bitacora = repository.getAllBitacoras().first { it.isNotEmpty() }.first()
                val estudiante = repository.getEstudiantesByCurso(bitacora.cursoId).first { it.isNotEmpty() }.first()
                bitacora.id to estudiante.id
            }
        }

        val nuevoRegistro = RegistroEntity(
            bitacoraId = bitacoraIdValida,
            estudianteId = estudianteIdValido,
            contenido = "Avance de prueba unitaria en laboratorio",
            estado = EstadoRegistro.BORRADOR
        )

        val idGenerado = repository.guardarRegistro(nuevoRegistro)
        val recuperado = repository.getRegistroByBitacoraYEstudiante(bitacoraIdValida, estudianteIdValido)

        assertTrue("El ID generado debe ser mayor a 0", idGenerado > 0L)
        assertNotNull("El registro debe recuperarse desde Room", recuperado)
        assertEquals("Avance de prueba unitaria en laboratorio", recuperado?.contenido)
        assertEquals(EstadoRegistro.BORRADOR, recuperado?.estado)
    }

    @Test
    fun `login falla con credenciales inexistentes`() = runTest {
        val resultado = repository.login("usuario.inexistente@duocuc.cl", "clave123")

        assertTrue("El login debe fallar si el usuario no existe", resultado.isFailure)
        assertEquals("Correo o contraseña incorrectos", resultado.exceptionOrNull()?.message)
    }

    @Test
    fun `deserializacion JSON de FeriadoDto desde API externa funciona correctamente`() {
        val jsonRespuesta = """
            {
                "date": "2026-09-18",
                "localName": "Independencia Nacional",
                "name": "National Independence Day"
            }
        """.trimIndent()

        val feriado = Gson().fromJson(jsonRespuesta, FeriadoDto::class.java)

        assertEquals("2026-09-18", feriado.date)
        assertEquals("Independencia Nacional", feriado.localName)
        assertEquals("National Independence Day", feriado.name)
    }

    @Test
    fun `serializacion de RegistroDto para backend Spring Boot mantiene sus campos`() {
        val dto = RegistroDto(
            id = 5L,
            titulo = "Bitácora Ciencias",
            descripcion = "Observación de experimento"
        )

        val json = Gson().toJson(dto)
        val reconstruido = Gson().fromJson(json, RegistroDto::class.java)

        assertEquals(5L, reconstruido.id)
        assertEquals("Bitácora Ciencias", reconstruido.titulo)
        assertEquals("Observación de experimento", reconstruido.descripcion)
    }
}