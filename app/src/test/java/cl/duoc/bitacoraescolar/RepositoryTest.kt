package cl.duoc.bitacoraescolar

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import cl.duoc.bitacoraescolar.data.dao.CursoDao
import cl.duoc.bitacoraescolar.data.dao.RecordatorioDao
import cl.duoc.bitacoraescolar.data.dao.UsuarioDao
import cl.duoc.bitacoraescolar.data.database.AppDatabase
import cl.duoc.bitacoraescolar.data.model.*
import cl.duoc.bitacoraescolar.data.remote.BackendAuth
import cl.duoc.bitacoraescolar.data.repository.BitacoraRepository
import io.mockk.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.ByteArrayInputStream

// Se simulan la base de datos Room y las respuestas del backend
class RepositoryTest {

    private val context = mockk<Context>(relaxed = true)
    private val db = mockk<AppDatabase>(relaxed = true)
    private val cursoDao = mockk<CursoDao>(relaxed = true)
    private val usuarioDao = mockk<UsuarioDao>(relaxed = true)
    private val recordatorioDao = mockk<RecordatorioDao>(relaxed = true)
    private lateinit var repo: BitacoraRepository

    private val curso = CursoEntity(1L, "5° Básico A", "5° Básico")
    private val bitacora = """{"id":10,"titulo":"T","proposito":"P","instrucciones":"I","preguntasOrientadoras":"Q",
        "mes":10,"anio":2026,"curso":"5° Básico A","asignatura":"Música","docente":"19000001-0",
        "estado":"PUBLICADA","fechaCreacion":1,"fechaCierre":null}"""
    private val registro = """{"id":20,"bitacoraId":10,"estudiante":"19000003-0","contenido":"C",
        "estado":"ENVIADO","retroalimentacion":null,"fechaCreacion":1,"fechaRevision":null}"""

    @Before
    fun preparar() {
        mockkObject(AppDatabase.Companion)
        mockkObject(BackendAuth)
        every { AppDatabase.getDatabase(any()) } returns db
        every { db.cursoDao() } returns cursoDao
        every { db.usuarioDao() } returns usuarioDao
        every { db.recordatorioDao() } returns recordatorioDao
        every { cursoDao.getAllCursos() } returns flowOf(listOf(curso))
        coEvery { cursoDao.getCursoById(any()) } returns curso
        coEvery { cursoDao.getAsignaturaById(any()) } returns AsignaturaEntity(7L, "Música")
        coEvery { cursoDao.obtenerOCrearAsignatura(any()) } returns 7L
        every { BackendAuth.token } returns "t"
        coEvery { BackendAuth.request(any(), any(), any()) } answers {
            val ruta = firstArg<String>()
            val metodo = secondArg<String>()
            when {
                ruta == "curso" -> """{"cursoAsignado":"5° Básico A"}"""
                ruta == "bitacoras" && metodo == "GET" -> "[$bitacora]"
                ruta == "registros" && metodo == "GET" -> "[$registro]"
                metodo == "DELETE" -> """{"deleted":1}"""
                ruta.endsWith("/evidencias") && metodo == "GET" ->
                    """[{"id":30,"fileUri":"remote:30","nombreArchivo":"a.jpg"}]"""
                else -> """{"id":99}"""
            }
        }
        repo = BitacoraRepository(context)
    }

    @After
    fun limpiar() = unmockkAll()

    private fun respuesta(id: String, rol: String) = JSONObject()
        .put("id", id).put("correo", "a@duoc.cl").put("nombre", "Ana")
        .put("rol", rol).put("cursoAsignado", "5° Básico A")

    @Test
    fun `login convierte la respuesta del servidor`() = runBlocking {
        coEvery { BackendAuth.login(any(), any()) } returns respuesta("19000001-0", "DOCENTE")
        assertEquals(1L, repo.login("a@duoc.cl", "x").getOrThrow().id)

        coEvery { BackendAuth.login(any(), any()) } returns respuesta("19000003-0", "ESTUDIANTE")
        val estudiante = repo.login("a@duoc.cl", "x").getOrThrow()
        assertEquals(1L, estudiante.cursoId)
        assertEquals(1L, repo.seleccionarCurso(estudiante, "5° Básico A").cursoId)

        coEvery { BackendAuth.login(any(), any()) } returns respuesta("00000000-0", "DOCENTE")
        assertTrue(repo.login("a@duoc.cl", "x").isFailure)
    }

    @Test
    fun `lee bitacoras y registros del backend`() = runBlocking {
        assertEquals(10L, repo.getBitacorasByDocente(1L).first().single().id)
        assertEquals(1, repo.getBitacorasPublicadasPorCurso(1L).first().size)
        assertEquals(1, repo.getAllBitacoras().first().size)
        assertNotNull(repo.getBitacoraById(10L))
        assertEquals(1, repo.getRegistrosByBitacora(10L).first().size)
        assertEquals(1, repo.getRegistrosByEstudiante(3L).first().size)
        assertNotNull(repo.getRegistroById(20L))
        assertNotNull(repo.getRegistroByBitacoraYEstudiante(10L, 3L))
        assertEquals("a.jpg", repo.getEvidenciasByRegistro(20L).first().single().nombreArchivo)
    }

    @Test
    fun `crea actualiza y elimina en el backend`() = runBlocking {
        val b = BitacoraEntity(0L, "T", "P", "I", "Q", 10, 2026, 1L, 7L, 1L)
        assertEquals(99L, repo.crearBitacora(b))
        repo.actualizarBitacora(b)
        repo.cambiarEstadoBitacora(10L, EstadoBitacora.CERRADA, 5L)
        assertEquals(99L, repo.guardarRegistro(RegistroEntity(bitacoraId = 10L, estudianteId = 3L, contenido = "C")))
        repo.editarRegistro(20L)
        assertEquals(1, repo.eliminarEvidencia(30L, 20L))
        coVerify { BackendAuth.request("registros/20/editar", "POST", any()) }
    }

    @Test
    fun `comprime y envia una evidencia`() = runBlocking {
        mockkStatic(Uri::class, BitmapFactory::class, Base64::class)
        every { Uri.parse(any()) } returns mockk(relaxed = true)
        every { context.contentResolver.openInputStream(any()) } answers { ByteArrayInputStream(byteArrayOf(1)) }
        every { BitmapFactory.decodeStream(any(), any(), any()) } returns mockk<Bitmap>(relaxed = true)
        every { Base64.encodeToString(any<ByteArray>(), any()) } returns "abc"

        assertEquals(99L, repo.agregarEvidencia(EvidenciaEntity(registroId = 20L, fileUri = "u", nombreArchivo = "a")))
    }

    @Test
    fun `usa Room para cursos y recordatorios`() = runBlocking {
        every { cursoDao.getAllAsignaturas() } returns flowOf(emptyList())
        every { recordatorioDao.getAllRecordatorios() } returns flowOf(emptyList())
        every { usuarioDao.getEstudiantesByCurso(1L) } returns flowOf(emptyList())
        coEvery { usuarioDao.getUsuarioById(1L) } returns null

        assertEquals(1, repo.getCursos().first().size)
        assertTrue(repo.getAsignaturas().first().isEmpty())
        assertTrue(repo.getRecordatorios().first().isEmpty())
        assertTrue(repo.getEstudiantesByCurso(1L).first().isEmpty())
        repo.getUsuarioById(1L)
        assertEquals(7L, repo.obtenerOCrearAsignatura("Música"))
        assertNotNull(repo.getCursoById(1L))
        assertNotNull(repo.getAsignaturaById(7L))
        repo.marcarRecordatorioCompletado(1L, true)
        coVerify { recordatorioDao.setCompletado(1L, true) }
    }
}
