# Corrección del popup al rotar la pantalla

Se cambió `remember(usuarioId)` por `rememberSaveable(usuarioId)` en `RecordatorioPopup.kt`.

Esto conserva el estado de visibilidad del popup durante cambios de configuración, como rotación, en los paneles de docente y estudiante. Al cerrar sesión y volver a entrar, se puede mostrar de nuevo al crearse una nueva sesión visual.

No se modificaron las animaciones de ingreso o salida.
