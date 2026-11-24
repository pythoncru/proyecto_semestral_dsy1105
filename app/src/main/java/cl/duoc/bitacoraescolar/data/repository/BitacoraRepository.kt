package cl.duoc.bitacoraescolar.data.repository

import cl.duoc.bitacoraescolar.domain.validation.auth.CredencialesValidator
import android.content.Context
import cl.duoc.bitacoraescolar.data.database.AppDatabase
import cl.duoc.bitacoraescolar.data.model.BitacoraEntity
import cl.duoc.bitacoraescolar.data.model.EstadoBitacora
import cl.duoc.bitacoraescolar.data.model.EvidenciaEntity
import cl.duoc.bitacoraescolar.data.model.RecordatorioEntity
import cl.duoc.bitacoraescolar.data.model.RegistroEntity
import cl.duoc.bitacoraescolar.data.model.UsuarioEntity
import kotlinx.coroutines.flow.Flow
import android.util.Log
import cl.duoc.bitacoraescolar.data.network.RegistroDto
import cl.duoc.bitacoraescolar.data.network.RetrofitClient
import cl.duoc.bitacoraescolar.data.network.ExternalRetrofitClient
import cl.duoc.bitacoraescolar.data.network.FeriadoDto

class BitacoraRepository(context: Context) {
    private val db = AppDatabase.getDatabase(context)
    private val usuarioDao = db.usuarioDao()
    private val cursoDao = db.cursoDao()
    private val bitacoraDao = db.bitacoraDao()
    private val registroDao = db.registroDao()
    private val recordatorioDao = db.recordatorioDao()

    private val apiService = RetrofitClient.apiService

    suspend fun login(email: String, password: String): Result<UsuarioEntity> {
        val user = usuarioDao.getUsuarioByEmail(email.trim())
        return if (user != null && CredencialesValidator.sonValidas(user, password)) {
            Result.success(user)
        } else {
            Result.failure(Exception("Correo o contraseña incorrectos"))
        }
    }

    suspend fun getUsuarioById(id: Long): UsuarioEntity? {
        return usuarioDao.getUsuarioById(id)
    }

    fun getEstudiantesByCurso(cursoId: Long) = usuarioDao.getEstudiantesByCurso(cursoId)

    fun getCursos() = cursoDao.getAllCursos()
    fun getAsignaturas() = cursoDao.getAllAsignaturas()
    suspend fun obtenerOCrearAsignatura(nombre: String) = cursoDao.obtenerOCrearAsignatura(nombre)
    suspend fun getCursoById(id: Long) = cursoDao.getCursoById(id)
    suspend fun getAsignaturaById(id: Long) = cursoDao.getAsignaturaById(id)

    fun getBitacorasByDocente(docenteId: Long) = bitacoraDao.getBitacorasByDocente(docenteId)
    fun getBitacorasPublicadasPorCurso(cursoId: Long) = bitacoraDao.getBitacorasPublicadasPorCurso(cursoId)
    fun getAllBitacoras() = bitacoraDao.getAllBitacoras()
    suspend fun getBitacoraById(id: Long) = bitacoraDao.getBitacoraById(id)

    suspend fun crearBitacora(bitacora: BitacoraEntity): Long {
        return bitacoraDao.insertBitacora(bitacora)
    }

    suspend fun actualizarBitacora(bitacora: BitacoraEntity) {
        bitacoraDao.updateBitacora(bitacora)
    }

    suspend fun cambiarEstadoBitacora(bitacoraId: Long, estado: EstadoBitacora, fechaCierre: Long? = null) {
        bitacoraDao.cambiarEstadoBitacora(bitacoraId, estado, fechaCierre)
    }

    fun getRegistrosByBitacora(bitacoraId: Long) = registroDao.getRegistrosByBitacora(bitacoraId)
    fun getRegistrosByEstudiante(estudianteId: Long) = registroDao.getRegistrosByEstudiante(estudianteId)
    suspend fun getRegistroById(id: Long) = registroDao.getRegistroById(id)
    suspend fun getRegistroByBitacoraYEstudiante(bitacoraId: Long, estudianteId: Long) =
        registroDao.getRegistroByBitacoraYEstudiante(bitacoraId, estudianteId)

    suspend fun guardarRegistro(registro: RegistroEntity): Long {
        val localId = if (registro.id == 0L) {
            registroDao.insertRegistro(registro)
        } else {
            registroDao.updateRegistro(registro)
            registro.id
        }

        // Sincronizar con el backend Spring Boot (/api/registros)
        try {
            val bitacora = bitacoraDao.getBitacoraById(registro.bitacoraId)
            val tituloEnvio = bitacora?.titulo?.takeIf { it.isNotBlank() }
                ?: "Registro Bitácora #${registro.bitacoraId}"
            val descripcionEnvio = registro.contenido.ifBlank { "Sin contenido" }

            val dto = RegistroDto(
                id = if (registro.id == 0L) null else registro.id,
                titulo = tituloEnvio,
                descripcion = descripcionEnvio
            )

            val response = if (registro.id == 0L) {
                apiService.crearRegistro(dto)
            } else {
                apiService.actualizarRegistro(registro.id, dto)
            }

            if (response.isSuccessful) {
                Log.d("API_BITACORA", "Sincronizado con MySQL: ${response.body()}")
            } else {
                Log.e("API_BITACORA", "Error HTTP ${response.code()}: ${response.errorBody()?.string()}")
            }
        } catch (e: Exception) {
            Log.e("API_BITACORA", "No se pudo conectar al servidor: ${e.message}")
        }

        return localId
    }

    suspend fun obtenerRegistrosRemotos(): List<RegistroDto> {
        return try {
            val response = apiService.listarRegistros()
            if (response.isSuccessful) response.body() ?: emptyList() else emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun eliminarRegistroRemoto(id: Long): Boolean {
        return try {
            apiService.eliminarRegistro(id).isSuccessful
        } catch (e: Exception) {
            false
        }
    }

    suspend fun agregarEvidencia(evidencia: EvidenciaEntity): Long {
        return registroDao.insertarEvidenciaConLimite(evidencia)
    }

    suspend fun eliminarEvidencia(id: Long, registroId: Long) = registroDao.eliminarEvidencia(id, registroId)

    fun getEvidenciasByRegistro(registroId: Long) = registroDao.getEvidenciasByRegistro(registroId)

    fun getRecordatorios(): Flow<List<RecordatorioEntity>> = recordatorioDao.getAllRecordatorios()
    suspend fun marcarRecordatorioCompletado(id: Long, completado: Boolean) {
        recordatorioDao.setCompletado(id, completado)
    }
    suspend fun obtenerFeriados(): List<FeriadoDto> {
        return try {
            val response = ExternalRetrofitClient.apiService.obtenerFeriados(2026)
            if (response.isSuccessful) response.body() ?: emptyList() else emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }
}
