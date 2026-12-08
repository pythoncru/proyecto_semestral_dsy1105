package cl.duoc.bitacoraescolar.ui.feriados

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.bitacoraescolar.data.network.ExternalRetrofitClient
import cl.duoc.bitacoraescolar.data.network.FeriadoDto
import cl.duoc.bitacoraescolar.data.network.FeriadosApiService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

// Los tres estados posibles de la pantalla
sealed interface FeriadosUiState {
    data object Cargando : FeriadosUiState
    data class Exito(val feriados: List<FeriadoDto>) : FeriadosUiState
    data class Error(val mensaje: String) : FeriadosUiState
}

class FeriadosViewModel(
    private val api: FeriadosApiService = ExternalRetrofitClient.apiService
) : ViewModel() {

    private val _uiState = MutableStateFlow<FeriadosUiState>(FeriadosUiState.Cargando)
    val uiState: StateFlow<FeriadosUiState> = _uiState.asStateFlow()

    fun cargar(anio: Int = LocalDate.now().year) {
        _uiState.value = FeriadosUiState.Cargando
        viewModelScope.launch {
            _uiState.value = try {
                val respuesta = api.obtenerFeriados(anio)
                val lista = respuesta.body()
                if (respuesta.isSuccessful && lista != null) {
                    FeriadosUiState.Exito(lista)
                } else {
                    FeriadosUiState.Error("El servicio respondió con error ${respuesta.code()}")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                FeriadosUiState.Error("No se pudo conectar. Revisa tu internet.")
            }
        }
    }
}
