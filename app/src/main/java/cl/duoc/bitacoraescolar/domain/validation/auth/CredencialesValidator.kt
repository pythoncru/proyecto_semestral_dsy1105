package cl.duoc.bitacoraescolar.domain.validation.auth

import cl.duoc.bitacoraescolar.data.model.UsuarioEntity

object CredencialesValidator {
    fun sonValidas(usuario: UsuarioEntity?, password: String): Boolean =
        usuario != null && usuario.passwordHash == password
}
