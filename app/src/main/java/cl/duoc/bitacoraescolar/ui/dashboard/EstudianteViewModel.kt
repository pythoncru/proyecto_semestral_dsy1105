package cl.duoc.bitacoraescolar.ui.dashboard

import cl.duoc.bitacoraescolar.domain.validation.estudiante.RegistroValidator
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.bitacoraescolar.data.model.BitacoraEntity
import cl.duoc.bitacoraescolar.data.model.EstadoRegistro
import cl.duoc.bitacoraescolar.data.model.EvidenciaEntity
import cl.duoc.bitacoraescolar.data.model.RecordatorioEntity
import cl.duoc.bitacoraescolar.data.model.RegistroEntity
import cl.duoc.bitacoraescolar.data.network.FeriadoDto
import cl.duoc.bitacoraescolar.data.repository.BitacoraRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.collections.emptyList

class EstudianteViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = BitacoraRepository(application)

    val recordatorios: StateFlow<List<RecordatorioEntity>> = repository.getRecordatorios()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _feriados = MutableStateFlow<List<FeriadoDto>>(emptyList())
    val feriados: StateFlow<List<FeriadoDto>> = _feriados.asStateFlow()

    init {
        viewModelScope.launch {
            _feriados.value = repository.obtenerFeriados()
        }
    }

    private val bitacorasPorCurso = mutableMapOf<Long, StateFlow<List<BitacoraEntity>>>()
    private val registrosPorEstudiante = mutableMapOf<Long, StateFlow<List<RegistroEntity>>>()

    fun getBitacorasPublicadasPorCurso(cursoId: Long): StateFlow<List<BitacoraEntity>> {
        return bitacorasPorCurso.getOrPut(cursoId) {
            repository.getBitacorasPublicadasPorCurso(cursoId)
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
        }
    }

    fun getRegistrosByEstudiante(estudianteId: Long): StateFlow<List<RegistroEntity>> {
        return registrosPorEstudiante.getOrPut(estudianteId) {
            repository.getRegistrosByEstudiante(estudianteId)
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
        }
    }

    suspend fun getBitacoraById(id: Long) = repository.getBitacoraById(id)

    suspend fun getNombreAsignatura(bitacoraId: Long): String {
        val bitacora = repository.getBitacoraById(bitacoraId) ?: return "Sin asignatura"
        return repository.getAsignaturaById(bitacora.asignaturaId)?.nombre ?: "Sin asignatura"
    }

    suspend fun getRegistroByBitacoraYEstudiante(bitacoraId: Long, estudianteId: Long): RegistroEntity? {
        return repository.getRegistroByBitacoraYEstudiante(bitacoraId, estudianteId)
    }

    fun guardarRegistro(
        bitacoraId: Long,
        estudianteId: Long,
        contenido: String,
        esEnvio: Boolean,
        onComplete: (Boolean, String?) -> Unit
    ) {
        val error = RegistroValidator.contenido(contenido)
        if (error != null) {
            onComplete(false, error)
            return
        }

        viewModelScope.launch {
            try {
                val existente = repository.getRegistroByBitacoraYEstudiante(bitacoraId, estudianteId)
                val nuevoEstado = if (esEnvio) EstadoRegistro.ENVIADO else EstadoRegistro.BORRADOR

                val registro = if (existente != null) {
                    existente.copy(
                        contenido = contenido,
                        estado = nuevoEstado
                    )
                } else {
                    RegistroEntity(
                        bitacoraId = bitacoraId,
                        estudianteId = estudianteId,
                        contenido = contenido,
                        estado = nuevoEstado
                    )
                }

                repository.guardarRegistro(registro)
                onComplete(true, null)
            } catch (e: Exception) {
                onComplete(false, e.message ?: "Error al guardar el registro")
            }
        }
    }

    fun agregarEvidencia(registroId: Long, fileUri: String, nombreArchivo: String, tipo: String = "IMAGEN", onComplete: (Boolean, Boolean) -> Unit) {
        viewModelScope.launch {
            try {
                val evidencia = EvidenciaEntity(
                    registroId = registroId,
                    fileUri = fileUri,
                    nombreArchivo = nombreArchivo,
                    tipo = tipo
                )
                val id = repository.agregarEvidencia(evidencia)
                onComplete(id != -1L, id == -1L)
            } catch (_: Exception) {
                onComplete(false, false)
            }
        }
    }

    fun eliminarEvidencia(evidencia: EvidenciaEntity, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            val success = try {
                repository.eliminarEvidencia(evidencia.id, evidencia.registroId) > 0
            } catch (_: Exception) { false }
            onComplete(success)
        }
    }

    fun getEvidenciasByRegistro(registroId: Long) = repository.getEvidenciasByRegistro(registroId)
}