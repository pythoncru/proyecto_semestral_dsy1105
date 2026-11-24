package cl.duoc.bitacoraescolar.domain.validation.auth

import android.util.Patterns

data class LoginValidationResult(val emailError: String?, val passwordError: String?) {
    val isValid: Boolean get() = emailError == null && passwordError == null
}

object LoginValidator {
    fun validate(email: String, password: String): LoginValidationResult {
        val emailError = when {
            email.isBlank() -> "El correo electrónico es obligatorio"
            !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> "Ingrese un correo electrónico válido"
            else -> null
        }
        val passwordError = if (password.isBlank()) "La contraseña es obligatoria" else null
        return LoginValidationResult(emailError, passwordError)
    }
}
