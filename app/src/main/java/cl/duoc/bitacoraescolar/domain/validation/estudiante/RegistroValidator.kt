package cl.duoc.bitacoraescolar.domain.validation.estudiante

object RegistroValidator {
    fun contenido(valor: String): String? =
        if (valor.isBlank()) "El contenido del registro no puede estar vacío" else null
}
