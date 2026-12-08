package cl.duoc.bitacoraescolar

import cl.duoc.bitacoraescolar.data.auth.UserSession
import cl.duoc.bitacoraescolar.data.model.Rol
import cl.duoc.bitacoraescolar.data.model.UsuarioEntity
import cl.duoc.bitacoraescolar.domain.validation.auth.CredencialesValidator
import cl.duoc.bitacoraescolar.domain.validation.auth.LoginValidator
import cl.duoc.bitacoraescolar.domain.validation.docente.BitacoraValidator
import cl.duoc.bitacoraescolar.domain.validation.estudiante.RegistroValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Reglas de negocio y validaciones (no necesitan mocks)
class BitacoraEscolarUnitTest {

    private val usuario = UsuarioEntity(1L, "a@duoc.cl", "123456", "Ana", Rol.DOCENTE)

    @Test
    fun `login valida correo y contrasena`() {
        assertTrue(LoginValidator.validate("docente1@duoc.cl", "123456").isValid)
        assertNotNull(LoginValidator.validate("", "123456").emailError)
        assertNotNull(LoginValidator.validate("sin-arroba", "123456").emailError)
        assertNotNull(LoginValidator.validate("a@duoc.cl", " ").passwordError)
    }

    @Test
    fun `credenciales deben coincidir`() {
        assertTrue(CredencialesValidator.sonValidas(usuario, "123456"))
        assertFalse(CredencialesValidator.sonValidas(usuario, "otra"))
        assertFalse(CredencialesValidator.sonValidas(null, "123456"))
    }

    @Test
    fun `asignaturas dependen del curso`() {
        assertEquals("Matemáticas", BitacoraValidator.asignaturaCanonica("matematica", "5° Básico"))
        assertNull(BitacoraValidator.asignaturaCanonica("Filosofía", "5° Básico"))
        assertTrue("Filosofía" in BitacoraValidator.asignaturasPermitidas("3° Medio"))
        assertTrue("Física" in BitacoraValidator.asignaturasPermitidas("1° Medio"))
        assertNotNull(BitacoraValidator.asignatura("Música", ""))
        assertNotNull(BitacoraValidator.asignatura("", "5° Básico"))
        assertNotNull(BitacoraValidator.asignatura("Cocina", "5° Básico"))
        assertNull(BitacoraValidator.asignatura("Música", "5° Básico"))
    }

    @Test
    fun `campos obligatorios de bitacora y registro`() {
        assertTrue(BitacoraValidator.formularioValido("t", "p", "i", "q"))
        assertFalse(BitacoraValidator.formularioValido("t", "p", "i", ""))
        assertFalse(BitacoraValidator.camposBasicosValidos("", "p", "i"))
        assertFalse(BitacoraValidator.camposBasicosValidos("t", "", "i"))
        assertFalse(BitacoraValidator.camposBasicosValidos("t", "p", ""))
        assertNotNull(RegistroValidator.contenido("   "))
        assertNull(RegistroValidator.contenido("Aprendí fracciones"))
    }

    @Test
    fun `sesion guarda y borra el usuario`() {
        UserSession.login(usuario)
        assertTrue(UserSession.isLoggedIn)
        assertEquals(usuario, UserSession.currentUser.value)
        UserSession.logout()
        assertFalse(UserSession.isLoggedIn)
    }
}
