# 📘 Bitácora Escolar

Aplicación móvil académica desarrollada para la asignatura **DSY1105 – Desarrollo de Aplicaciones Móviles**, de Duoc UC. Permite registrar, administrar y revisar actividades de aprendizaje mediante bitácoras digitales.

El proyecto es un Producto Mínimo Viable (MVP) que utiliza datos ficticios y almacenamiento local.

## 👥 Integrantes

- Darío Silva
- Matías Navarrete
- Diego Norambuena

## 📱 Funcionalidades

### Docente

- Inicio y cierre de sesión.
- Creación y consulta de bitácoras por curso y asignatura.
- Administración del estado de las bitácoras.
- Revisión de registros y entrega de retroalimentación.
- Consulta y gestión de recordatorios.

### Estudiante

- Inicio y cierre de sesión.
- Consulta de bitácoras publicadas para su curso.
- Creación y almacenamiento de registros de aprendizaje.
- Gestión de borradores, evidencias y consulta de retroalimentación.
- Consulta de recordatorios.

### Funciones compartidas

- Acceso diferenciado según el rol del usuario.
- Tema claro y oscuro.
- Persistencia local mediante Room.
- Indicador circular de carga al iniciar y cerrar sesión.

## 🆕 Últimas mejoras

- **Animaciones de sesión:** indicador circular de carga con una espera de 650 ms al ingresar correctamente y al cerrar sesión, para ambos roles.
- **Popup de recordatorios:** uso de `rememberSaveable` para conservar el estado del aviso durante la rotación de pantalla. Después de pulsar «Entendido», no debería reaparecer por un cambio de orientación. Puede mostrarse al ingresar nuevamente.
- **Validaciones independientes:** separación de las reglas de autenticación, docentes y estudiantes en el paquete `domain/validation`. Los ViewModels utilizan estas reglas para gestionar el estado de los formularios.

## 🛠️ Tecnologías y requisitos

| Componente | Tecnología o versión |
|---|---|
| Entorno | Android Studio compatible con AGP 8.13.2 |
| Lenguaje | Kotlin 2.0.21 |
| Interfaz | Jetpack Compose / Material 3 |
| Arquitectura | MVVM, repositorio y validadores |
| Persistencia | Room 2.6.1 / SQLite |
| Estado | ViewModel, StateFlow y corrutinas |
| Gradle Wrapper | 8.13 |
| Java | JDK 17 |
| Android SDK | compileSdk y targetSdk 36 |
| Android mínimo | API 26 (Android 8.0) |
| Control de versiones | Git y GitHub |

## 🏗️ Estructura del proyecto

Código principal: `app/src/main/java/cl/duoc/bitacoraescolar/`.

```text
cl.duoc.bitacoraescolar/
├── MainActivity.kt
├── data/
│   ├── auth/              # Sesión del usuario
│   ├── dao/               # Consultas y operaciones Room
│   ├── database/          # Base de datos y conversores
│   ├── model/             # Entidades y enumeraciones
│   └── repository/        # Acceso a los datos
├── domain/
│   └── validation/
│       ├── auth/
│       │   ├── LoginValidator.kt
│       │   └── CredencialesValidator.kt
│       ├── docente/
│       │   └── BitacoraValidator.kt
│       └── estudiante/
│           └── RegistroValidator.kt
└── ui/
    ├── auth/              # Inicio de sesión
    ├── bitacora/          # Creación de bitácoras
    ├── dashboard/         # Paneles y recordatorios
    └── theme/             # Colores, tipografía y tema
```

### Validaciones por responsabilidad

| Archivo | Reglas |
|---|---|
| `LoginValidator.kt` | Correo obligatorio, formato válido y contraseña obligatoria. |
| `CredencialesValidator.kt` | Existencia del usuario y coincidencia de contraseña. |
| `BitacoraValidator.kt` | Título, propósito e instrucciones obligatorios; preguntas orientadoras obligatorias en el formulario completo. |
| `RegistroValidator.kt` | Contenido del registro no vacío. |

Las reglas se mantienen separadas de las pantallas y de las entidades Room. El flujo general es pantalla → ViewModel → validador o repositorio, según la operación. El repositorio accede a los DAO y a la base de datos local.

## 🚀 Instalación y ejecución

1. Instalar Android Studio y el SDK de Android 36 mediante SDK Manager.
2. Descargar o clonar el repositorio. Si se descarga un ZIP, descomprimirlo.
3. Abrir en Android Studio la carpeta raíz que contiene `settings.gradle.kts` y `app/`.
4. Configurar un JDK compatible (17) y sincronizar Gradle mediante **File → Sync Project with Gradle Files**.
5. Crear un emulador con API 26 o superior, o conectar un teléfono Android con depuración USB habilitada.
6. Seleccionar la configuración `app` y pulsar **Run**.

La primera sincronización puede requerir conexión a Internet para descargar dependencias. No se necesita configurar un servidor externo de base de datos.

## 🔑 Cuentas de prueba

Las siguientes cuentas ficticias están definidas en los datos iniciales de `AppDatabase.kt`.

| Rol | Correo | Contraseña de demostración |
|---|---|---|
| Docente | `docente1@duoc.cl` | `123456` |
| Docente | `docente2@duoc.cl` | `123456` |
| Estudiante | `estudiante1@duoc.cl` | `123456` |
| Estudiante | `estudiante2@duoc.cl` | `123456` |

## 🧪 Pruebas recomendadas

| Caso | Resultado esperado |
|---|---|
| Inicio con credenciales válidas | Indicador de carga y acceso al panel correspondiente. |
| Correo vacío o inválido | Mensaje de validación. |
| Contraseña vacía o incorrecta | Mensaje de error y acceso denegado. |
| Cierre de sesión de ambos roles | Indicador circular y regreso al inicio de sesión. |
| Rotación después de cerrar el popup | El aviso permanece cerrado. |
| Creación de bitácora con campos obligatorios vacíos | El formulario impide continuar. |
| Registro de estudiante vacío | Se muestra un mensaje de validación. |
| Guardar y volver a consultar datos | Los datos guardados permanecen disponibles localmente. |

Estos casos son una pauta de verificación, no un reporte de pruebas ejecutadas. La compilación y el comportamiento en un dispositivo deben comprobarse en Android Studio.

## 🔐 Seguridad y alcance

- Usar únicamente datos y cuentas ficticias.
- La sesión y los datos se gestionan localmente; no existe autenticación remota en esta versión.
- La comparación de contraseñas es directa y no utiliza hashing seguro, por lo que no es adecuada para producción.
- Evitar incorporar información personal real de estudiantes.
- La aplicación no está destinada a asignar calificaciones automáticas ni a tomar decisiones pedagógicas automatizadas.

## 🤝 Control de versiones

Git y GitHub permiten registrar los cambios del proyecto. Para guardar una actualización, revisar primero los archivos modificados y excluir configuraciones locales y credenciales.

```bash
git status
git add README.md
git commit -m "docs: actualizar README de Bitácora Escolar"
git push
```

## 📚 Documentación adicional

- [Organización de validaciones](ORGANIZACION_VALIDACIONES.md)
- [Corrección del popup al rotar la pantalla](CORRECCION_POPUP_ROTACION.md)

---

**Asignatura:** DSY1105 – Desarrollo de Aplicaciones Móviles  
**Institución:** Duoc UC  
**Tipo de entrega:** MVP académico

Proyecto desarrollado con fines educativos.
