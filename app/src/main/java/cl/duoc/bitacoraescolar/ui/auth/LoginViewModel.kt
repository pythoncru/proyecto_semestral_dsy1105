package cl.duoc.bitacoraescolar.ui.auth

import cl.duoc.bitacoraescolar.domain.validation.auth.LoginValidator
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.bitacoraescolar.data.auth.UserSession
import cl.duoc.bitacoraescolar.data.model.UsuarioEntity
import cl.duoc.bitacoraescolar.data.repository.BitacoraRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

data class LoginUiState(
    val emailInput: String = "",
    val passwordInput: String = "",
    val emailError: String? = null,
    val passwordError: String? = null,
    val errorMessage: String? = null,
    val isLoading: Boolean = false,
    val loggedInUser: UsuarioEntity? = null,
    val pendingStudent: UsuarioEntity? = null
)

class LoginViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = BitacoraRepository(application)

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onEmailChanged(email: String) {
        _uiState.value = _uiState.value.copy(emailInput = email, emailError = null, errorMessage = null)
    }

    fun onPasswordChanged(password: String) {
        _uiState.value = _uiState.value.copy(passwordInput = password, passwordError = null, errorMessage = null)
    }

    fun setQuickUser(email: String) {
        _uiState.value = _uiState.value.copy(
            emailInput = email,
            passwordInput = "123456",
            emailError = null,
            passwordError = null,
            errorMessage = null
        )
    }

    fun login() {
        val state = _uiState.value
        val validation = LoginValidator.validate(state.emailInput, state.passwordInput)
        if (!validation.isValid) {
            _uiState.value = state.copy(emailError = validation.emailError, passwordError = validation.passwordError)
            return
        }

        _uiState.value = state.copy(isLoading = true, errorMessage = null)

        viewModelScope.launch {
            val result = repository.login(state.emailInput, state.passwordInput)
            result.onSuccess { user ->
                delay(650) // Permite visualizar el indicador de carga al ingresar.
                if (user.rol == cl.duoc.bitacoraescolar.data.model.Rol.ESTUDIANTE) {
                    _uiState.value = _uiState.value.copy(isLoading = false, pendingStudent = user)
                } else {
                    UserSession.login(user)
                    _uiState.value = _uiState.value.copy(isLoading = false, loggedInUser = user)
                }
            }.onFailure { ex ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = ex.message ?: "Error al iniciar sesión"
                )
            }
        }
    }
    fun confirmarCurso(nombre: String) {
        val state = _uiState.value
        val user = state.pendingStudent ?: return
        if (state.isLoading) return
        _uiState.value = state.copy(isLoading = true, errorMessage = null)
        viewModelScope.launch {
            try {
                val updated = repository.seleccionarCurso(user, nombre)
                UserSession.login(updated)
                _uiState.value = _uiState.value.copy(isLoading = false, pendingStudent = null, loggedInUser = updated)
            } catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = e.message ?: "No se pudo guardar el curso")
            }
        }
    }
    fun cancelarCurso() {
        if (_uiState.value.isLoading) return
        UserSession.logout()
        _uiState.value = _uiState.value.copy(pendingStudent = null, errorMessage = null)
    }
}
