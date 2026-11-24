package cl.duoc.bitacoraescolar.domain.validation.docente

object BitacoraValidator {
    private fun normalizar(valor: String): String = java.text.Normalizer
        .normalize(valor.trim(), java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")
        .lowercase(java.util.Locale.ROOT)
        .replace(Regex("\\s+"), " ")

    private fun catalogo(nivel: String): Map<String, List<String>> {
        val grado = nivel.substringBefore("°").trim().toIntOrNull() ?: 0
        val medio = normalizar(nivel).contains("medio")
        return linkedMapOf(
            "Historia y Geografía" to listOf("Historia", "Historia, Geografía y Ciencias Sociales"),
            "Matemáticas" to listOf("Matemática"),
            "Lenguaje y Comunicación" to listOf("Lenguaje", "Lengua y Literatura"),
            "Ciencias Naturales" to listOf("Ciencias"),
            "Inglés" to listOf("Idioma Inglés"),
            "Educación Física" to listOf("Educación Física y Salud"),
            "Artes Visuales" to listOf("Arte", "Artes"),
            "Música" to emptyList(),
            "Tecnología" to listOf("Educación Tecnológica"),
            "Orientación" to emptyList(),
            "Religión" to emptyList()
        ).apply {
            if (medio) {
                put("Física", emptyList())
                put("Química", emptyList())
                put("Biología", emptyList())
                if (grado >= 3) {
                    put("Filosofía", emptyList())
                    put("Educación Ciudadana", emptyList())
                    put("Ciencias para la Ciudadanía", emptyList())
                    put("Probabilidades y Estadística", listOf("Estadística"))
                    put("Economía", emptyList())
                }
            }
        }
    }

    fun asignaturasPermitidas(nivel: String): List<String> = catalogo(nivel).keys.toList()

    fun asignaturaCanonica(valor: String, nivel: String): String? =
        catalogo(nivel).entries.firstOrNull { (nombre, alias) ->
            (listOf(nombre) + alias).any { normalizar(it) == normalizar(valor) }
        }?.key

    fun asignatura(valor: String, nivel: String): String? = when {
        nivel.isBlank() -> "Selecciona primero el curso"
        valor.isBlank() -> "Ingresa la asignatura"
        asignaturaCanonica(valor, nivel) == null -> "Asignatura no válida para este curso. Revisa las opciones permitidas."
        else -> null
    }

    fun titulo(valor: String): String? = if (valor.isBlank()) "El título es obligatorio" else null
    fun proposito(valor: String): String? = if (valor.isBlank()) "El propósito es obligatorio" else null
    fun instrucciones(valor: String): String? = if (valor.isBlank()) "Las instrucciones son obligatorias" else null
    fun preguntas(valor: String): String? = if (valor.isBlank()) "Debe ingresar al menos una pregunta" else null

    fun camposBasicosValidos(titulo: String, proposito: String, instrucciones: String): Boolean =
        this.titulo(titulo) == null && this.proposito(proposito) == null && this.instrucciones(instrucciones) == null

    fun formularioValido(titulo: String, proposito: String, instrucciones: String, preguntas: String): Boolean =
        camposBasicosValidos(titulo, proposito, instrucciones) && this.preguntas(preguntas) == null
}
