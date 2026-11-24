package cl.duoc.bitacoraescolar.ui.bitacora

import cl.duoc.bitacoraescolar.domain.validation.docente.BitacoraValidator
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.bitacoraescolar.data.model.BitacoraEntity
import cl.duoc.bitacoraescolar.data.model.EstadoBitacora
import cl.duoc.bitacoraescolar.data.repository.BitacoraRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CrearBitacoraUiState(
    val titulo: String = "",
    val proposito: String = "",
    val instrucciones: String = "",
    val preguntasOrientadoras: String = "",
    val mes: String = "10",
    val anio: String = "2026",
    val cursoId: Long = 1L,
    val asignaturaId: Long = 1L,
    val tituloError: String? = null,
    val propositoError: String? = null,
    val instruccionesError: String? = null,
    val preguntasError: String? = null,
    val esValido: Boolean = false,
    val guardadoExitoso: Boolean = false
)

class CrearBitacoraViewModel(
    private val repository: BitacoraRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CrearBitacoraUiState())
    val uiState: StateFlow<CrearBitacoraUiState> = _uiState.asStateFlow()

    fun onTituloChanged(valor: String) {
        _uiState.update { it.copy(
            titulo = valor,
            tituloError = BitacoraValidator.titulo(valor)
        ) }
        validarFormulario()
    }

    fun onPropositoChanged(valor: String) {
        _uiState.update { it.copy(
            proposito = valor,
            propositoError = BitacoraValidator.proposito(valor)
        ) }
        validarFormulario()
    }

    fun onInstruccionesChanged(valor: String) {
        _uiState.update { it.copy(
            instrucciones = valor,
            instruccionesError = BitacoraValidator.instrucciones(valor)
        ) }
        validarFormulario()
    }

    fun onPreguntasChanged(valor: String) {
        _uiState.update { it.copy(
            preguntasOrientadoras = valor,
            preguntasError = BitacoraValidator.preguntas(valor)
        ) }
        validarFormulario()
    }

    private fun validarFormulario() {
        val s = _uiState.value
        val esValido = BitacoraValidator.formularioValido(s.titulo, s.proposito, s.instrucciones, s.preguntasOrientadoras)
        _uiState.update { it.copy(esValido = esValido) }
    }

    fun guardarBitacora(docenteId: Long, publicar: Boolean) {
        if (!_uiState.value.esValido) return

        viewModelScope.launch {
            val estado = if (publicar) EstadoBitacora.PUBLICADA else EstadoBitacora.BORRADOR
            val nuevaBitacora = BitacoraEntity(
                id = 0L,
                titulo = _uiState.value.titulo,
                proposito = _uiState.value.proposito,
                instrucciones = _uiState.value.instrucciones,
                preguntasOrientadoras = _uiState.value.preguntasOrientadoras,
                mes = _uiState.value.mes.toIntOrNull() ?: 10,
                anio = _uiState.value.anio.toIntOrNull() ?: 2026,
                cursoId = _uiState.value.cursoId,
                asignaturaId = _uiState.value.asignaturaId,
                docenteId = docenteId,
                estado = estado
            )
            repository.crearBitacora(nuevaBitacora)
            _uiState.update { it.copy(guardadoExitoso = true) }
        }
    }
}