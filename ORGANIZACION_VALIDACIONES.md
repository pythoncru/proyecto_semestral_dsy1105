# Organización de validaciones

Las reglas se encuentran en `app/src/main/java/cl/duoc/bitacoraescolar/domain/validation`.

- `auth/LoginValidator.kt`: correo obligatorio, formato de correo y contraseña obligatoria (ambos roles).
- `auth/CredencialesValidator.kt`: comparación de credenciales existentes.
- `docente/BitacoraValidator.kt`: título, propósito, instrucciones y preguntas orientadoras. Se conservan las reglas originales de cada flujo: el formulario completo exige preguntas, el método de creación básica no.
- `estudiante/RegistroValidator.kt`: contenido obligatorio del registro.

Los ViewModel llaman a los validadores y gestionan el estado de pantalla. El repositorio conserva el acceso a Room. Las entidades Room y su esquema no cambian. La comparación de contraseñas original se conserva; no constituye un sistema de hashing seguro.

No se modificaron las pantallas, animaciones ni el popup de recordatorios.
