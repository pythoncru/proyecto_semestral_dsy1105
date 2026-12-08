package cl.duoc.bitacoraescolar.domain.validation.auth

data class LoginValidationResult(val emailError: String?, val passwordError: String?) {
    val isValid: Boolean get() = emailError == null && passwordError == null
}

object LoginValidator {
    // Regex propia: así se puede probar sin un dispositivo Android
    private val formatoCorreo = Regex("^[A-Za-z0-9+._%-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)+$")

    fun validate(email: String, password: String): LoginValidationResult {
        val emailError = when {
            email.isBlank() -> "El correo electrónico es obligatorio"
            !formatoCorreo.matches(email) -> "Ingrese un correo electrónico válido"
            else -> null
        }
        val passwordError = if (password.isBlank()) "La contraseña es obligatoria" else null
        return LoginValidationResult(emailError, passwordError)
    }
}
