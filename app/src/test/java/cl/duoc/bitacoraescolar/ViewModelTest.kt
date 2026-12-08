@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package cl.duoc.bitacoraescolar

import android.app.Application
import cl.duoc.bitacoraescolar.data.auth.UserSession
import cl.duoc.bitacoraescolar.data.database.AppDatabase
import cl.duoc.bitacoraescolar.data.model.*
import cl.duoc.bitacoraescolar.data.network.FeriadoDto
import cl.duoc.bitacoraescolar.data.network.FeriadosApiService
import cl.duoc.bitacoraescolar.data.repository.BitacoraRepository
import cl.duoc.bitacoraescolar.ui.auth.LoginViewModel
import cl.duoc.bitacoraescolar.ui.bitacora.CrearBitacoraViewModel
import cl.duoc.bitacoraescolar.ui.dashboard.DocenteViewModel
import cl.duoc.bitacoraescolar.ui.dashboard.EstudianteViewModel
import cl.duoc.bitacoraescolar.ui.feriados.FeriadosUiState
import cl.duoc.bitacoraescolar.ui.feriados.FeriadosViewModel
import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response

// El repositorio se simula con MockK: se prueba solo la lógica de cada ViewModel
class ViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val app = mockk<Application>(relaxed = true)

    private val curso = CursoEntity(1L, "5° Básico A", "5° Básico")
    private val docente = UsuarioEntity(1L, "d@duoc.cl", "", "Doc", Rol.DOCENTE)
    private val estudiante = UsuarioEntity(3L, "e@duoc.cl", "", "Est", Rol.ESTUDIANTE, 1L)
    private val bitacora = BitacoraEntity(10L, "T", "P", "I", "Q", 10, 2026, 1L, 7L, 1L)
    private val registro = RegistroEntity(20L, 10L, 3L, "C")

    @Before
    fun preparar() {
        Dispatchers.setMain(dispatcher)
        mockkObject(AppDatabase.Companion)
        every { AppDatabase.getDatabase(any()) } returns mockk(relaxed = true)
        mockkConstructor(BitacoraRepository::class)
        every { anyConstructed<BitacoraRepository>().getCursos() } returns flowOf(listOf(curso))
        every { anyConstructed<BitacoraRepository>().getAsignaturas() } returns flowOf(emptyList())
        every { anyConstructed<BitacoraRepository>().getRecordatorios() } returns flowOf(emptyList())
    }

    @After
    fun limpiar() {
        UserSession.logout()
        Dispatchers.resetMain()
        unmockkAll()
    }

    @Test
    fun `login de docente y errores`() = runTest(dispatcher) {
        val vm = LoginViewModel(app)
        vm.login()
        assertNotNull(vm.uiState.value.emailError)

        vm.onEmailChanged("d@duoc.cl")
        vm.onPasswordChanged("123456")
        coEvery { anyConstructed<BitacoraRepository>().login(any(), any()) } returns Result.failure(Exception("mal"))
        vm.login()
        advanceUntilIdle()
        assertEquals("mal", vm.uiState.value.errorMessage)

        coEvery { anyConstructed<BitacoraRepository>().login(any(), any()) } returns Result.success(docente)
        vm.setQuickUser("d@duoc.cl")
        vm.login()
        advanceUntilIdle()
        assertEquals(docente, vm.uiState.value.loggedInUser)
    }

    @Test
    fun `estudiante elige curso al ingresar`() = runTest(dispatcher) {
        val vm = LoginViewModel(app)
        vm.confirmarCurso("x")
        coEvery { anyConstructed<BitacoraRepository>().login(any(), any()) } returns Result.success(estudiante)
        vm.setQuickUser("e@duoc.cl")
        vm.login()
        advanceUntilIdle()
        assertEquals(estudiante, vm.uiState.value.pendingStudent)

        coEvery { anyConstructed<BitacoraRepository>().seleccionarCurso(any(), any()) } throws Exception("sin red")
        vm.confirmarCurso("5° Básico A")
        advanceUntilIdle()
        assertEquals("sin red", vm.uiState.value.errorMessage)

        coEvery { anyConstructed<BitacoraRepository>().seleccionarCurso(any(), any()) } returns estudiante
        vm.confirmarCurso("5° Básico A")
        advanceUntilIdle()
        assertEquals(estudiante, vm.uiState.value.loggedInUser)
        vm.cancelarCurso()
        assertNull(vm.uiState.value.pendingStudent)
    }

    @Test
    fun `docente crea cambia estado y retroalimenta`() = runTest(dispatcher) {
        every { anyConstructed<BitacoraRepository>().getBitacorasByDocente(1L) } returns flowOf(listOf(bitacora))
        every { anyConstructed<BitacoraRepository>().getRegistrosByBitacora(10L) } returns flowOf(listOf(registro))
        every { anyConstructed<BitacoraRepository>().getEstudiantesByCurso(1L) } returns flowOf(listOf(estudiante))
        coEvery { anyConstructed<BitacoraRepository>().getCursoById(1L) } returns curso
        coEvery { anyConstructed<BitacoraRepository>().obtenerOCrearAsignatura(any()) } returns 7L
        coEvery { anyConstructed<BitacoraRepository>().crearBitacora(any()) } returns 10L
        coEvery { anyConstructed<BitacoraRepository>().cambiarEstadoBitacora(any(), any(), any()) } just Runs
        coEvery { anyConstructed<BitacoraRepository>().getRegistroById(20L) } returns registro
        coEvery { anyConstructed<BitacoraRepository>().guardarRegistro(any()) } returns 20L
        coEvery { anyConstructed<BitacoraRepository>().marcarRecordatorioCompletado(any(), any()) } just Runs

        val vm = DocenteViewModel(app)
        assertEquals(1, vm.getBitacorasByDocente(1L).first { it.isNotEmpty() }.size)
        assertEquals(1, vm.getRegistrosByBitacora(10L).first { it.isNotEmpty() }.size)
        assertEquals(1, vm.getEstudiantesByCurso(1L).first().size)

        var ok = false
        fun crear(titulo: String, asignatura: String) =
            vm.crearBitacora(titulo, "P", "I", "Q", 10, 2026, 1L, asignatura, 1L) { exito, _ -> ok = exito }
        crear("T", "Música")
        assertTrue(ok)
        crear("T", "")
        assertTrue(!ok)
        crear("", "Música")
        crear("T", "Cocina")
        assertTrue(!ok)
        coEvery { anyConstructed<BitacoraRepository>().crearBitacora(any()) } throws Exception("x")
        crear("T", "Música")
        assertTrue(!ok)

        vm.cambiarEstadoBitacora(10L, EstadoBitacora.CERRADA)
        vm.cambiarEstadoBitacora(10L, EstadoBitacora.PUBLICADA)
        vm.retroalimentarRegistro(20L, "Bien")
        vm.marcarRecordatorioCompletado(1L, true)
        coVerify { anyConstructed<BitacoraRepository>().guardarRegistro(match { it.estado == EstadoRegistro.REVISADO }) }
    }

    @Test
    fun `estudiante guarda registros y evidencias`() = runTest(dispatcher) {
        every { anyConstructed<BitacoraRepository>().getBitacorasPublicadasPorCurso(1L) } returns flowOf(listOf(bitacora))
        every { anyConstructed<BitacoraRepository>().getRegistrosByEstudiante(3L) } returns flowOf(listOf(registro))
        every { anyConstructed<BitacoraRepository>().getEvidenciasByRegistro(20L) } returns flowOf(emptyList())
        coEvery { anyConstructed<BitacoraRepository>().getBitacoraById(10L) } returns bitacora
        coEvery { anyConstructed<BitacoraRepository>().getBitacoraById(11L) } returns null
        coEvery { anyConstructed<BitacoraRepository>().getAsignaturaById(7L) } returns AsignaturaEntity(7L, "Música")
        coEvery { anyConstructed<BitacoraRepository>().getRegistroByBitacoraYEstudiante(10L, 3L) } returns registro
        coEvery { anyConstructed<BitacoraRepository>().getRegistroByBitacoraYEstudiante(11L, 3L) } returns null
        coEvery { anyConstructed<BitacoraRepository>().guardarRegistro(any()) } returns 20L
        coEvery { anyConstructed<BitacoraRepository>().editarRegistro(any()) } just Runs
        coEvery { anyConstructed<BitacoraRepository>().agregarEvidencia(any()) } returns 30L
        coEvery { anyConstructed<BitacoraRepository>().eliminarEvidencia(any(), any()) } returns 1

        val vm = EstudianteViewModel(app)
        assertEquals(1, vm.getBitacorasPublicadasPorCurso(1L).first { it.isNotEmpty() }.size)
        assertEquals(1, vm.getRegistrosByEstudiante(3L).first { it.isNotEmpty() }.size)
        assertTrue(vm.getEvidenciasByRegistro(20L).first().isEmpty())
        assertNotNull(vm.getBitacoraById(10L))
        assertNotNull(vm.getRegistroByBitacoraYEstudiante(10L, 3L))
        assertEquals("Música", vm.getNombreAsignatura(10L))
        assertEquals("Sin asignatura", vm.getNombreAsignatura(11L))

        var ok = false
        vm.guardarRegistro(10L, 3L, " ", true) { exito, _ -> ok = exito }
        assertTrue(!ok)
        vm.guardarRegistro(10L, 3L, "Texto", true) { exito, _ -> ok = exito }
        assertTrue(ok)
        vm.guardarRegistro(11L, 3L, "Texto", false) { exito, _ -> ok = exito }
        assertTrue(ok)
        vm.editarRegistro(20L) { exito, _ -> ok = exito }
        assertTrue(ok)
        vm.agregarEvidencia(20L, "u", "a") { exito, _ -> ok = exito }
        assertTrue(ok)
        val evidencia = EvidenciaEntity(30L, 20L, "u", "a")
        vm.eliminarEvidencia(evidencia) { ok = it }
        assertTrue(ok)

        coEvery { anyConstructed<BitacoraRepository>().guardarRegistro(any()) } throws Exception("x")
        coEvery { anyConstructed<BitacoraRepository>().editarRegistro(any()) } throws Exception("x")
        coEvery { anyConstructed<BitacoraRepository>().agregarEvidencia(any()) } throws Exception("x")
        coEvery { anyConstructed<BitacoraRepository>().eliminarEvidencia(any(), any()) } throws Exception("x")
        vm.guardarRegistro(10L, 3L, "Texto", true) { exito, _ -> ok = exito }
        vm.editarRegistro(20L) { exito, _ -> ok = exito }
        vm.agregarEvidencia(20L, "u", "a") { exito, _ -> ok = exito }
        vm.eliminarEvidencia(evidencia) { ok = it }
        assertTrue(!ok)
    }

    @Test
    fun `formulario de bitacora valida antes de guardar`() = runTest(dispatcher) {
        val repo = mockk<BitacoraRepository>()
        coEvery { repo.crearBitacora(any()) } returns 1L
        val vm = CrearBitacoraViewModel(repo)

        vm.guardarBitacora(1L, true)
        coVerify(exactly = 0) { repo.crearBitacora(any()) }
        vm.onTituloChanged("T")
        vm.onPropositoChanged("P")
        vm.onInstruccionesChanged("I")
        vm.onPreguntasChanged("Q")
        assertTrue(vm.uiState.value.esValido)
        vm.guardarBitacora(1L, true)
        vm.guardarBitacora(1L, false)
        assertTrue(vm.uiState.value.guardadoExitoso)
    }

    @Test
    fun `feriados muestra exito y errores de la API externa`() = runTest(dispatcher) {
        val api = mockk<FeriadosApiService>()
        val vm = FeriadosViewModel(api)

        coEvery { api.obtenerFeriados(2026) } returns
                Response.success(listOf(FeriadoDto("2026-09-18", "Independencia", "Independence")))
        vm.cargar(2026)
        assertTrue(vm.uiState.value is FeriadosUiState.Exito)

        val fallida = mockk<Response<List<FeriadoDto>>>()
        every { fallida.isSuccessful } returns false
        every { fallida.body() } returns null
        every { fallida.code() } returns 500
        coEvery { api.obtenerFeriados(2026) } returns fallida
        vm.cargar(2026)
        assertTrue(vm.uiState.value is FeriadosUiState.Error)

        coEvery { api.obtenerFeriados(2026) } throws RuntimeException("sin red")
        vm.cargar(2026)
        assertTrue(vm.uiState.value is FeriadosUiState.Error)
    }
}
