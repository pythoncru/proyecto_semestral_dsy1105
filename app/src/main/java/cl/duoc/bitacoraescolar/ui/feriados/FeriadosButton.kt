package cl.duoc.bitacoraescolar.ui.feriados

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun FeriadosButton(modifier: Modifier = Modifier, viewModel: FeriadosViewModel = viewModel()) {
    var abierto by rememberSaveable { mutableStateOf(false) }
    val estado by viewModel.uiState.collectAsState()

    ExtendedFloatingActionButton(
        onClick = { abierto = true; viewModel.cargar() },
        modifier = modifier
    ) { Text("📅 Feriados") }

    if (abierto) {
        AlertDialog(
            onDismissRequest = { abierto = false },
            confirmButton = { TextButton(onClick = { abierto = false }) { Text("Cerrar") } },
            dismissButton = {
                if (estado is FeriadosUiState.Error) {
                    TextButton(onClick = { viewModel.cargar() }) { Text("Reintentar") }
                }
            },
            title = { Text("Feriados de Chile") },
            text = {
                when (val actual = estado) {
                    is FeriadosUiState.Cargando -> CircularProgressIndicator()
                    is FeriadosUiState.Error -> Text(actual.mensaje, color = MaterialTheme.colorScheme.error)
                    is FeriadosUiState.Exito -> LazyColumn(Modifier.heightIn(max = 360.dp)) {
                        items(actual.feriados) { feriado ->
                            Column(Modifier.padding(vertical = 6.dp)) {
                                Text(feriado.localName, style = MaterialTheme.typography.titleSmall)
                                Text(feriado.date, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        )
    }
}
