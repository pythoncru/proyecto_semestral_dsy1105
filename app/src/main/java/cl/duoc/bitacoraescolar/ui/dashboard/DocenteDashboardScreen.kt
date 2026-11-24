package cl.duoc.bitacoraescolar.ui.dashboard

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.bitacoraescolar.data.auth.UserSession
import cl.duoc.bitacoraescolar.domain.validation.docente.BitacoraValidator
import cl.duoc.bitacoraescolar.data.model.AsignaturaEntity
import cl.duoc.bitacoraescolar.data.model.BitacoraEntity
import cl.duoc.bitacoraescolar.data.model.CursoEntity
import cl.duoc.bitacoraescolar.data.model.EstadoBitacora
import cl.duoc.bitacoraescolar.data.model.RecordatorioEntity
import cl.duoc.bitacoraescolar.data.model.RegistroEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocenteDashboardScreen(
    onLogout: () -> Unit,
    darkMode: Boolean = false,
    onToggleTheme: () -> Unit = {},
    viewModel: DocenteViewModel = viewModel()
) {
    val currentUser by UserSession.currentUser.collectAsState()
    val docenteId = currentUser?.id ?: 1L

    val bitacoras by viewModel.getBitacorasByDocente(docenteId).collectAsState(initial = emptyList())
    val cursos by viewModel.cursos.collectAsState()
    val asignaturas by viewModel.asignaturas.collectAsState()
    val recordatorios by viewModel.recordatorios.collectAsState()
    val feriados by viewModel.feriados.collectAsState()

    RecordatorioPopup(usuarioId = docenteId, recordatorios = recordatorios)

    var selectedTab by remember { mutableIntStateOf(0) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var selectedBitacoraForDetail by remember { mutableStateOf<BitacoraEntity?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(selectedBitacoraForDetail?.let { "Detalle Bitácora" } ?: "Panel Docente") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                navigationIcon = {
                    if (selectedBitacoraForDetail != null) {
                        IconButton(onClick = { selectedBitacoraForDetail = null }) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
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
        },
        floatingActionButton = {
            if (selectedBitacoraForDetail == null && selectedTab == 0) {
                FloatingActionButton(onClick = { showCreateDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Crear Bitácora")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (selectedBitacoraForDetail != null) {
                DocenteBitacoraDetailView(
                    bitacora = selectedBitacoraForDetail!!,
                    viewModel = viewModel,
                    onBack = { selectedBitacoraForDetail = null }
                )
            } else {
                ScrollableTabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Mis Bitácoras (${bitacoras.size})") }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Recordatorios (${recordatorios.size})") }

                    )
                    Tab(modifier = Modifier.interactiveFeedback(),
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("Feriados (${feriados.size})") }
                    )
                }

                when (selectedTab) {
                    0 -> DocenteBitacorasList(
                        bitacoras = bitacoras,
                        onBitacoraClick = { selectedBitacoraForDetail = it },
                        onCambiarEstado = { bitacora, nuevoEstado ->
                            viewModel.cambiarEstadoBitacora(bitacora.id, nuevoEstado)
                        }
                    )
                    1 -> DocenteRecordatoriosList(
                        recordatorios = recordatorios,
                        onToggleCompletado = { id, comp ->
                            viewModel.marcarRecordatorioCompletado(id, comp)
                        }
                    )
                    2 -> EstudianteFeriadosList(feriados = feriados)

                }
            }
        }
    }

    if (showCreateDialog) {
        CrearBitacoraDialog(
            cursos = cursos,
            asignaturas = asignaturas,
            docenteId = docenteId,
            viewModel = viewModel,
            onDismiss = { showCreateDialog = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocenteBitacorasList(
    bitacoras: List<BitacoraEntity>,
    onBitacoraClick: (BitacoraEntity) -> Unit,
    onCambiarEstado: (BitacoraEntity, EstadoBitacora) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var estadoFiltro by remember { mutableStateOf<EstadoBitacora?>(null) }

    val bitacorasFiltradas = remember(bitacoras, searchQuery, estadoFiltro) {
        bitacoras.filter { b ->
            val coincideTexto = b.titulo.contains(searchQuery, ignoreCase = true) ||
                    b.proposito.contains(searchQuery, ignoreCase = true)
            val coincideEstado = estadoFiltro == null || b.estado == estadoFiltro
            coincideTexto && coincideEstado
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text("Buscar por título o propósito...") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = estadoFiltro == null,
                onClick = { estadoFiltro = null },
                label = { Text("Todas") }
            )
            FilterChip(
                selected = estadoFiltro == EstadoBitacora.BORRADOR,
                onClick = { estadoFiltro = EstadoBitacora.BORRADOR },
                label = { Text("Borrador") }
            )
            FilterChip(
                selected = estadoFiltro == EstadoBitacora.PUBLICADA,
                onClick = { estadoFiltro = EstadoBitacora.PUBLICADA },
                label = { Text("Publicada") }
            )
            FilterChip(
                selected = estadoFiltro == EstadoBitacora.CERRADA,
                onClick = { estadoFiltro = EstadoBitacora.CERRADA },
                label = { Text("Cerrada") }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (bitacorasFiltradas.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No se encontraron bitácoras.")
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(bitacorasFiltradas) { bitacora ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onBitacoraClick(bitacora) },
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = bitacora.titulo,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = bitacora.estado.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = when (bitacora.estado) {
                                        EstadoBitacora.PUBLICADA -> MaterialTheme.colorScheme.primary
                                        EstadoBitacora.CERRADA -> MaterialTheme.colorScheme.error
                                        else -> MaterialTheme.colorScheme.secondary
                                    }
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = bitacora.proposito,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                if (bitacora.estado == EstadoBitacora.BORRADOR) {
                                    TextButton(onClick = { onCambiarEstado(bitacora, EstadoBitacora.PUBLICADA) }) {
                                        Icon(Icons.Default.Send, contentDescription = null)
                                        Spacer(modifier = Modifier.padding(2.dp))
                                        Text("Publicar")
                                    }
                                } else if (bitacora.estado == EstadoBitacora.PUBLICADA) {
                                    TextButton(onClick = { onCambiarEstado(bitacora, EstadoBitacora.CERRADA) }) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null)
                                        Spacer(modifier = Modifier.padding(2.dp))
                                        Text("Cerrar")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DocenteBitacoraDetailView(
    bitacora: BitacoraEntity,
    viewModel: DocenteViewModel,
    onBack: () -> Unit
) {
    val registros by viewModel.getRegistrosByBitacora(bitacora.id).collectAsState(initial = emptyList())
    var selectedRegistroForReview by remember { mutableStateOf<RegistroEntity?>(null) }
    var retroText by remember { mutableStateOf("") }
    val asignaturas by viewModel.asignaturas.collectAsState()

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(text = bitacora.titulo, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = "Asignatura: ${asignaturas.find { it.id == bitacora.asignaturaId }?.nombre.orEmpty()}", style = MaterialTheme.typography.bodyMedium)
                Text(text = "Propósito: ${bitacora.proposito}", style = MaterialTheme.typography.bodyMedium)
                Text(text = "Instrucciones: ${bitacora.instrucciones}", style = MaterialTheme.typography.bodySmall)
                Text(text = "Preguntas: ${bitacora.preguntasOrientadoras}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                Text(text = "Estado: ${bitacora.estado}", style = MaterialTheme.typography.labelMedium)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(text = "Aportes de Estudiantes (${registros.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))

        if (registros.isEmpty()) {
            Text("Aún no hay registros enviados por los estudiantes para esta bitácora.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(registros) { registro ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable {
                            selectedRegistroForReview = registro
                            retroText = registro.retroalimentacion ?: ""
                        }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(text = "Estudiante ID: ${registro.estudianteId}", fontWeight = FontWeight.Bold)
                            Text(text = "Contenido: ${registro.contenido}", style = MaterialTheme.typography.bodyMedium)
                            Text(text = "Estado: ${registro.estado}", style = MaterialTheme.typography.labelSmall)
                            if (!registro.retroalimentacion.isNullOrBlank()) {
                                Text(text = "Feedback: ${registro.retroalimentacion}", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }

    if (selectedRegistroForReview != null) {
        AlertDialog(
            onDismissRequest = { selectedRegistroForReview = null },
            title = { Text("Revisar y Retroalimentar") },
            text = {
                Column {
                    Text("Aporte del Estudiante:")
                    Text(selectedRegistroForReview!!.contenido, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 4.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = retroText,
                        onValueChange = { retroText = it },
                        label = { Text("Comentarios / Retroalimentación") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.retroalimentarRegistro(selectedRegistroForReview!!.id, retroText)
                    selectedRegistroForReview = null
                }) {
                    Text("Guardar y Enviar Feedback")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedRegistroForReview = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CrearBitacoraDialog(
    cursos: List<CursoEntity>,
    asignaturas: List<AsignaturaEntity>,
    docenteId: Long,
    viewModel: DocenteViewModel,
    onDismiss: () -> Unit
) {
    var titulo by remember { mutableStateOf("") }
    var proposito by remember { mutableStateOf("") }
    var instrucciones by remember { mutableStateOf("") }
    var preguntas by remember { mutableStateOf("") }
    var cursoSelectedId by remember { mutableLongStateOf(0L) }
    var cursosExpanded by remember { mutableStateOf(false) }
    val cursosOrdenados = cursos.sortedWith(compareBy<CursoEntity> {
        if (it.nivel.contains("Medio")) 1 else 0
    }.thenBy { it.nivel.substringBefore("°").toIntOrNull() ?: 0 }.thenBy { it.nombre })
    var asignaturaNombre by remember { mutableStateOf("") }
    val nivelSeleccionado = cursos.find { it.id == cursoSelectedId }?.nivel.orEmpty()
    val asignaturaError = BitacoraValidator.asignatura(asignaturaNombre, nivelSeleccionado)
    var guardando by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Crear Nueva Bitácora") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = titulo, onValueChange = { titulo = it }, label = { Text("Título *") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = proposito, onValueChange = { proposito = it }, label = { Text("Propósito *") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = instrucciones, onValueChange = { instrucciones = it }, label = { Text("Instrucciones *") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = preguntas, onValueChange = { preguntas = it }, label = { Text("Preguntas Orientadoras") }, modifier = Modifier.fillMaxWidth())

                Text("Curso *", style = MaterialTheme.typography.titleSmall)
                OutlinedButton(
                    onClick = { cursosExpanded = true },
                    enabled = cursosOrdenados.isNotEmpty() && !guardando,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                ) {
                    Text(cursos.find { it.id == cursoSelectedId }?.nombre ?: "Seleccionar curso", style = MaterialTheme.typography.bodyLarge)
                }
                OutlinedTextField(
                    value = asignaturaNombre,
                    onValueChange = { asignaturaNombre = it; errorMessage = null },
                    enabled = nivelSeleccionado.isNotBlank() && !guardando,
                    isError = asignaturaNombre.isNotBlank() && asignaturaError != null,
                    supportingText = {
                        Text(if (asignaturaNombre.isNotBlank() && asignaturaError != null) asignaturaError else "Escribe una asignatura del curso seleccionado")
                    },
                    label = { Text("Asignatura *") },
                    placeholder = { Text("Ej. Matemáticas") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (nivelSeleccionado.isNotBlank()) {
                    Text("Asignaturas permitidas: " + BitacoraValidator.asignaturasPermitidas(nivelSeleccionado).joinToString(", "), style = MaterialTheme.typography.bodySmall)
                }
                errorMessage?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(enabled = !guardando && cursos.any { it.id == cursoSelectedId } && asignaturaError == null, onClick = {
                guardando = true
                viewModel.crearBitacora(
                    titulo = titulo,
                    proposito = proposito,
                    instrucciones = instrucciones,
                    preguntasOrientadoras = preguntas,
                    mes = 10,
                    anio = 2026,
                    cursoId = cursoSelectedId,
                    asignaturaNombre = asignaturaNombre,
                    docenteId = docenteId,
                    onComplete = { success, error ->
                        guardando = false
                        if (success) {
                            onDismiss()
                        } else {
                            errorMessage = error
                        }
                    }
                )
            }) {
                Text("Crear")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
    if (cursosExpanded) {
        Dialog(onDismissRequest = { cursosExpanded = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(
                modifier = Modifier.padding(16.dp).widthIn(max = 560.dp).fillMaxWidth().fillMaxHeight(0.85f),
                shape = MaterialTheme.shapes.large
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("Seleccionar curso", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Educación Básica", "Educación Media").forEachIndexed { index, nivel ->
                            item { Text(nivel, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(vertical = 8.dp)) }
                            items(cursosOrdenados.filter { it.nivel.contains("Medio") == (index == 1) }, key = { it.id }) { curso ->
                                OutlinedButton(
                                    onClick = { cursoSelectedId = curso.id; cursosExpanded = false },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                                ) {
                                    Text(curso.nombre, style = MaterialTheme.typography.bodyLarge)
                                    if (cursoSelectedId == curso.id) {
                                        Spacer(Modifier.weight(1f))
                                        Icon(Icons.Default.CheckCircle, contentDescription = "Seleccionado")
                                    }
                                }
                            }
                        }
                    }
                    TextButton(onClick = { cursosExpanded = false }, modifier = Modifier.align(Alignment.End)) { Text("Cancelar") }
                }
            }
        }
    }

}

@Composable
fun DocenteRecordatoriosList(
    recordatorios: List<RecordatorioEntity>,
    onToggleCompletado: (Long, Boolean) -> Unit
) {
    if (recordatorios.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No hay recordatorios institucionales.")
        }
    } else {
        LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(recordatorios) { rec ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(text = rec.titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = rec.mensaje, style = MaterialTheme.typography.bodyMedium)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "Tipo: ${rec.tipo}", style = MaterialTheme.typography.labelSmall)
                            TextButton(onClick = { onToggleCompletado(rec.id, !rec.completado) }) {
                                Text(if (rec.completado) "Marcar pendiente" else "Marcar completado")
                            }
                        }
                    }
                }
            }
        }
    }
}