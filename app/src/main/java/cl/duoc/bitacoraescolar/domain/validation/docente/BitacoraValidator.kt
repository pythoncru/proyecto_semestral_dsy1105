package cl.duoc.bitacoraescolar.domain.validation.docente

object BitacoraValidator {
    fun titulo(valor: String): String? = if (valor.isBlank()) "El título es obligatorio" else null
    fun proposito(valor: String): String? = if (valor.isBlank()) "El propósito es obligatorio" else null
    fun instrucciones(valor: String): String? = if (valor.isBlank()) "Las instrucciones son obligatorias" else null
    fun preguntas(valor: String): String? = if (valor.isBlank()) "Debe ingresar al menos una pregunta" else null

    fun camposBasicosValidos(titulo: String, proposito: String, instrucciones: String): Boolean =
        this.titulo(titulo) == null && this.proposito(proposito) == null && this.instrucciones(instrucciones) == null

    fun formularioValido(titulo: String, proposito: String, instrucciones: String, preguntas: String): Boolean =
        camposBasicosValidos(titulo, proposito, instrucciones) && this.preguntas(preguntas) == null
}
