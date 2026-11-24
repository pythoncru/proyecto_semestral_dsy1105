package cl.duoc.bitacoraescolar.ui.dashboard

import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.bitacoraescolar.data.auth.UserSession
import cl.duoc.bitacoraescolar.data.model.EstadoRegistro
import cl.duoc.bitacoraescolar.data.model.BitacoraEntity
import cl.duoc.bitacoraescolar.data.model.EvidenciaEntity
import cl.duoc.bitacoraescolar.data.model.RecordatorioEntity
import cl.duoc.bitacoraescolar.data.model.RegistroEntity
import cl.duoc.bitacoraescolar.data.network.FeriadoDto
import androidx.activity.result.PickVisualMediaRequest
import kotlinx.coroutines.launch


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EstudianteDashboardScreen(
    onLogout: () -> Unit,
    darkMode: Boolean = false,
    onToggleTheme: () -> Unit = {},
    viewModel: EstudianteViewModel = viewModel()
) {
    val currentUser by UserSession.currentUser.collectAsState()
    val user = currentUser ?: return
    val estudianteId = user.id
    val cursoId = user.cursoId ?: 1L

    val bitacorasFlow = remember(viewModel, cursoId) {
        viewModel.getBitacorasPublicadasPorCurso(cursoId)
    }
    val registrosFlow = remember(viewModel, estudianteId) {
        viewModel.getRegistrosByEstudiante(estudianteId)
    }
    val bitacorasPublicadas by bitacorasFlow.collectAsState()
    val misRegistros by registrosFlow.collectAsState()
    val recordatorios by viewModel.recordatorios.collectAsState()
    val feriados by viewModel.feriados.collectAsState()

    RecordatorioPopup(usuarioId = estudianteId, recordatorios = recordatorios)

    var selectedTab by rememberSaveable(estudianteId) { mutableIntStateOf(0) }
    var selectedBitacoraForResponder by remember { mutableStateOf<BitacoraEntity?>(null) }
    val dashboardScope = rememberCoroutineScope()
    var searchQuery by remember { mutableStateOf("") }

    val filteredBitacoras = bitacorasPublicadas.filter {
        it.titulo.contains(searchQuery, ignoreCase = true) || it.proposito.contains(searchQuery, ignoreCase = true)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(selectedBitacoraForResponder?.let { "Responder Bitácora" } ?: "Panel Estudiante") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onTertiaryContainer
                ),
                navigationIcon = {
                    if (selectedBitacoraForResponder != null) {
                        IconButton(onClick = { selectedBitacoraForResponder = null }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onToggleTheme) {
                        Text(if (darkMode) "☀" else "☾", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                    IconButton(onClick = {
                        onLogout()
                    }) {
                        Icon(Icons.Default.ExitToApp, contentDescription = "Cerrar Sesión")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (selectedBitacoraForResponder != null) {
                EstudianteResponderBitacoraView(
                    bitacora = selectedBitacoraForResponder!!,
                    estudianteId = estudianteId,
                    viewModel = viewModel,
                    onBack = { selectedBitacoraForResponder = null }
                )
            } else {
                ScrollableTabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Bitácoras Activas (${filteredBitacoras.size})") }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Mis Registros (${misRegistros.size})") }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("Recordatorios (${recordatorios.size})") }
                    )
                    Tab(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        text = { Text("Feriados (${feriados.size})") }
                    )
                }

                when (selectedTab) {
                    0 -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                label = { Text("Buscar bitácoras...") },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().padding(16.dp)
                            )
                            EstudianteBitacorasList(
                                bitacoras = filteredBitacoras,
                                onBitacoraClick = { selectedBitacoraForResponder = it }
                            )
                        }
                    }
                    1 -> EstudianteRegistrosList(registros = misRegistros, viewModel = viewModel, onRegistroClick = { registro ->
                        dashboardScope.launch {
                            selectedBitacoraForResponder = viewModel.getBitacoraById(registro.bitacoraId)
                        }
                    })
                    2 -> EstudianteRecordatoriosList(recordatorios = recordatorios)
                    3 -> EstudianteFeriadosList(feriados = feriados)
                }
            }
        }
    }
}

@Composable
fun EstudianteBitacorasList(
    bitacoras: List<BitacoraEntity>,
    onBitacoraClick: (BitacoraEntity) -> Unit
) {
    if (bitacoras.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No hay bitácoras publicadas que coincidan con la búsqueda.")
        }
    } else {
        LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(bitacoras, key = { it.id }) { bitacora ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { onBitacoraClick(bitacora) },
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(text = bitacora.titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = "Propósito: ${bitacora.proposito}", style = MaterialTheme.typography.bodyMedium)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(text = "Mes: ${bitacora.mes}/${bitacora.anio}", style = MaterialTheme.typography.labelSmall)
                            Text("Toca para responder →", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EstudianteResponderBitacoraView(
    bitacora: BitacoraEntity,
    estudianteId: Long,
    viewModel: EstudianteViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var contenidoText by remember { mutableStateOf("") }
    var mensajeEstado by remember { mutableStateOf<String?>(null) }
    var existingRegistro by remember { mutableStateOf<RegistroEntity?>(null) }
    var evidencias by remember { mutableStateOf<List<EvidenciaEntity>>(emptyList()) }

    var cargado by remember { mutableStateOf(false) }
    var editando by rememberSaveable(bitacora.id, estudianteId) { mutableStateOf(false) }
    var enviado by remember { mutableStateOf(false) }
    val puedeEditar = cargado && (!enviado || editando)

    LaunchedEffect(bitacora.id, estudianteId) {
        val reg = viewModel.getRegistroByBitacoraYEstudiante(bitacora.id, estudianteId)
        if (reg != null) {
            existingRegistro = reg
            contenidoText = reg.contenido
            enviado = reg.estado != EstadoRegistro.BORRADOR
        }
        cargado = true
    }

    LaunchedEffect(existingRegistro?.id) {
        existingRegistro?.id?.let { regId ->
            viewModel.getEvidenciasByRegistro(regId).collect { evs ->
                evidencias = evs
            }
        }
    }

    var preview by remember { mutableStateOf<EvidenciaEntity?>(null) }
    var eliminar by remember { mutableStateOf<EvidenciaEntity?>(null) }
    var guardando by remember { mutableStateOf(false) }
    var errorLimite by rememberSaveable { mutableStateOf(false) }

    // Photo Picker launcher (Recurso nativo 1)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        uri?.let {
            val regId = existingRegistro?.id
            if (regId != null) {
                try { context.contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: SecurityException) { }
                viewModel.agregarEvidencia(regId, it.toString(), "Evidencia_Galeria_${System.currentTimeMillis()}.jpg", "FOTO") { success, limite ->
                    if (limite) errorLimite = true
                    mensajeEstado = if (success) "Imagen adjuntada correctamente desde la galería." else "No se pudo adjuntar la imagen."
                }
            } else {
                mensajeEstado = "Primero guarda un borrador antes de adjuntar evidencias."
            }
        }
    }

    // Cámara nativa: conserva la URI y el registro mientras la cámara está abierta.
    var fotoPendiente by rememberSaveable { mutableStateOf<String?>(null) }
    var archivoPendiente by rememberSaveable { mutableStateOf<String?>(null) }
    var registroPendiente by rememberSaveable { mutableStateOf<Long?>(null) }
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = fotoPendiente
        val path = archivoPendiente
        val regId = registroPendiente
        fotoPendiente = null
        archivoPendiente = null
        registroPendiente = null
        if (success && uri != null && path != null && regId != null && File(path).length() > 0) {
            viewModel.agregarEvidencia(regId, uri, File(path).name, "FOTO") { ok, limite ->
                if (limite) errorLimite = true
                if (!ok) File(path).delete()
                mensajeEstado = if (ok) "Foto adjuntada correctamente." else "No se pudo adjuntar la foto."
            }
        } else {
            path?.let { File(it).delete() }
            mensajeEstado = if (success) "No se pudo guardar la foto." else "Captura cancelada."
        }
    }

    if (errorLimite) {
        AlertDialog(
            onDismissRequest = { errorLimite = false },
            title = { Text("Límite de evidencias") },
            text = { Text("Has alcanzado el máximo de 5 imágenes. Debes eliminar una imagen antes de agregar otra.") },
            confirmButton = { TextButton(onClick = { errorLimite = false }) { Text("Aceptar") } }
        )
    }

    preview?.let { ev ->
        AlertDialog(onDismissRequest = { preview = null }, title = { Text("Vista previa") },
            text = { EvidenciaFoto(ev.fileUri, Modifier.fillMaxWidth().height(320.dp), ContentScale.Fit) },
            confirmButton = { TextButton(onClick = { preview = null }) { Text("Cerrar") } })
    }
    eliminar?.let { ev ->
        AlertDialog(onDismissRequest = { eliminar = null }, title = { Text("Eliminar evidencia") },
            text = { Text("¿Quitar esta foto del registro?") },
            confirmButton = { TextButton(onClick = {
                eliminar = null
                viewModel.eliminarEvidencia(ev) { ok -> mensajeEstado = if (ok) "Evidencia eliminada." else "No se pudo eliminar la evidencia." }
            }) { Text("Eliminar") } },
            dismissButton = { TextButton(onClick = { eliminar = null }) { Text("Cancelar") } })
    }
    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = bitacora.titulo, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = "Propósito: ${bitacora.proposito}", style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = "Instrucciones: ${bitacora.instrucciones}", style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = "Preguntas Orientadoras:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                    Text(text = bitacora.preguntasOrientadoras, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = contenidoText,
                onValueChange = { if (puedeEditar && !guardando) contenidoText = it },
                readOnly = !puedeEditar || guardando,
                label = { Text("Tu Respuesta / Registro de Aprendizaje *") },
                modifier = Modifier.fillMaxWidth().height(160.dp)
            )
        }

        // Native resources section (Photo Picker / Evidencias)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = "Evidencias Adjuntas (${evidencias.size}/5)", fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    if (evidencias.isEmpty()) {
                        Text("No hay evidencias adjuntas. Usa el botón inferior para agregar fotos desde tu galería.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        evidencias.forEach { ev ->
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                EvidenciaFoto(ev.fileUri, Modifier.size(72.dp).clickable { preview = ev }, ContentScale.Crop)
                                Spacer(modifier = Modifier.padding(4.dp))
                                Text(text = ev.nombreArchivo, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f).clickable { preview = ev })
                                TextButton(enabled = puedeEditar && !guardando, onClick = { eliminar = ev }) { Text("Eliminar") }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        enabled = puedeEditar && !guardando,
                        onClick = {
                            if (evidencias.size >= 5) {
                                errorLimite = true
                            } else {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.padding(4.dp))
                        Text("Adjuntar Evidencia (Photo Picker nativo)")
                    }
                    OutlinedButton(
                        onClick = {
                            val regId = existingRegistro?.id
                            if (evidencias.size >= 5) {
                                errorLimite = true
                            } else if (regId == null) {
                                mensajeEstado = "Primero guarda un borrador antes de tomar una foto."
                            } else {
                                try {
                                    val dir = File(context.filesDir, "evidencias_camara")
                                    dir.mkdirs()
                                    val file = File.createTempFile("Evidencia_Camara_", ".jpg", dir)
                                    archivoPendiente = file.absolutePath
                                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.evidencias", file)
                                    fotoPendiente = uri.toString()
                                    registroPendiente = regId
                                    cameraLauncher.launch(uri)
                                } catch (_: Exception) {
                                    archivoPendiente?.let { File(it).delete() }
                                    archivoPendiente = null
                                    fotoPendiente = null
                                    registroPendiente = null
                                    mensajeEstado = "No se pudo abrir la cámara."
                                }
                            }
                        },
                        enabled = puedeEditar && !guardando && fotoPendiente == null,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Tomar foto/evidencia")
                    }
                }
            }
        }

        if (existingRegistro?.retroalimentacion != null) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(text = "Retroalimentación del Docente:", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer)
                        Text(text = existingRegistro!!.retroalimentacion!!, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        mensajeEstado?.let {
            item {
                Text(text = it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
            }
        }

        item {
            if (cargado && !puedeEditar) {
                Button(onClick = { editando = true; mensajeEstado = null }, modifier = Modifier.fillMaxWidth()) {
                    Text("Editar bitácora")
                }
            } else if (puedeEditar) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        enabled = puedeEditar && !guardando,
                        onClick = {
                            guardando = true
                            viewModel.guardarRegistro(bitacora.id, estudianteId, contenidoText, esEnvio = false) { success, err ->
                                guardando = false
                                if (success) {
                                    scope.launch { existingRegistro = viewModel.getRegistroByBitacoraYEstudiante(bitacora.id, estudianteId) }
                                    enviado = false
                                    mensajeEstado = "Borrador guardado exitosamente."
                                } else {
                                    mensajeEstado = err
                                }
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Guardar Borrador")
                    }

                    Button(
                        enabled = puedeEditar && !guardando,
                        onClick = {
                            guardando = true
                            viewModel.guardarRegistro(bitacora.id, estudianteId, contenidoText, esEnvio = true) { success, err ->
                                guardando = false
                                if (success) {
                                    scope.launch { existingRegistro = viewModel.getRegistroByBitacoraYEstudiante(bitacora.id, estudianteId) }
                                    enviado = true
                                    editando = false
                                    mensajeEstado = "¡Registro enviado correctamente al docente!"
                                } else {
                                    mensajeEstado = err
                                }
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Enviar al Docente")
                    }
                }
            }
        }
    }
}

@Composable
fun EstudianteRegistrosList(
    registros: List<RegistroEntity>,
    viewModel: EstudianteViewModel,
    onRegistroClick: (RegistroEntity) -> Unit
) {
    if (registros.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Aún no tienes registros guardados o enviados.")
        }
    } else {
        LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(registros, key = { it.id }) { registro ->
                var asignatura by remember(registro.bitacoraId) { mutableStateOf("Cargando asignatura…") }
                LaunchedEffect(registro.bitacoraId) {
                    asignatura = viewModel.getNombreAsignatura(registro.bitacoraId)
                }
                Card(modifier = Modifier.fillMaxWidth().clickable { onRegistroClick(registro) }) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(text = "Asignatura: $asignatura", style = MaterialTheme.typography.labelMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = registro.contenido, style = MaterialTheme.typography.bodyMedium)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(text = "Estado: ${registro.estado}", style = MaterialTheme.typography.labelSmall)
                            if (!registro.retroalimentacion.isNullOrBlank()) {
                                Text(text = "Con Retroalimentación ✓", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EstudianteRecordatoriosList(
    recordatorios: List<RecordatorioEntity>
) {
    if (recordatorios.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No hay recordatorios institucionales.")
        }
    } else {
        LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(recordatorios) { rec ->
                AnimatedVisibility(visible = true, enter = fadeIn()) {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(text = rec.titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(text = rec.mensaje, style = MaterialTheme.typography.bodyMedium)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(text = "Tipo: ${rec.tipo}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EstudianteFeriadosList(
    feriados: List<FeriadoDto>
) {
    if (feriados.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Cargando calendario de feriados o sin conexión...")
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(feriados) { feriado ->
                AnimatedVisibility(visible = true, enter = fadeIn()) {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = feriado.localName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Fecha: ${feriado.date}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Referencia: ${feriado.name}",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EvidenciaFoto(uri: String, modifier: Modifier, scale: ContentScale) {
    val context = LocalContext.current
    var bitmap by remember(uri) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(uri) {
        bitmap = withContext(Dispatchers.IO) {
            try {
                val parsed = Uri.parse(uri)
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(parsed)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                var sample = 1
                while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 1200) sample *= 2
                val options = BitmapFactory.Options().apply { inSampleSize = sample }
                context.contentResolver.openInputStream(parsed)?.use { BitmapFactory.decodeStream(it, null, options) }
            } catch (_: Exception) { null }
        }
    }
    val photo = bitmap
    if (photo != null) Image(photo.asImageBitmap(), contentDescription = "Foto de evidencia", modifier = modifier, contentScale = scale)
    else Box(modifier = modifier, contentAlignment = Alignment.Center) { Text("Sin vista previa", style = MaterialTheme.typography.labelSmall) }
}