package com.cristinachdr.mitacografo.feature.export

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cristinachdr.mitacografo.R
import com.cristinachdr.mitacografo.domain.model.PeriodoExport
import com.cristinachdr.mitacografo.ui.components.BigButton
import com.cristinachdr.mitacografo.ui.components.ICONO_FLECHA
import com.cristinachdr.mitacografo.ui.components.TAMANO_FLECHA
import com.cristinachdr.mitacografo.ui.format
import com.cristinachdr.mitacografo.ui.formatoFecha
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Botón «Exportar» y su diálogo (MT-33). [periodoInicial] es lo que se ve en la pantalla (la semana de Resumen,
 * el viaje abierto…): el diálogo empieza ahí y se puede cambiar.
 */
@Composable
fun BotonExportar(
    periodoInicial: () -> PeriodoExport?,
    modifier: Modifier = Modifier,
    viewModel: ExportarViewModel = hiltViewModel(),
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val guardarPdf =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
            uri?.let { viewModel.onGuardarPdf(it.toString()) }
        }
    // Cuando los archivos están listos, se abre el menú de compartir de Android (WhatsApp, correo, Drive…).
    val tituloCompartir = stringResource(R.string.pdf_compartir_titulo)
    LaunchedEffect(estado.compartir) {
        val listo = estado.compartir ?: return@LaunchedEffect
        val uris = listo.uris.map { it.toUri() }
        val envio =
            if (uris.size == 1) {
                Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, uris.single())
            } else {
                Intent(
                    Intent.ACTION_SEND_MULTIPLE,
                ).putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList<Uri>(uris))
            }.apply {
                type = listo.tipo
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        context.startActivity(Intent.createChooser(envio, tituloCompartir))
        viewModel.onCompartido()
    }

    BigButton(
        text = stringResource(R.string.exportar),
        onClick = { periodoInicial()?.let(viewModel::onAbrir) },
        icon = Icons.Filled.Share,
        modifier = modifier,
    )
    if (estado.abierto) {
        DialogoExportar(
            estado = estado,
            acciones =
                AccionesExportar(
                    onTipo = viewModel::onTipo,
                    onAnterior = viewModel::onAnterior,
                    onSiguiente = viewModel::onSiguiente,
                    onViaje = viewModel::onViaje,
                    onDesde = viewModel::onDesde,
                    onHasta = viewModel::onHasta,
                    onCompartirPdf = viewModel::onCompartirPdf,
                    onGuardarPdf = { guardarPdf.launch(viewModel.nombreArchivo("pdf")) },
                    onCompartirCsv = viewModel::onCompartirCsv,
                    onCerrar = viewModel::onCerrar,
                ),
        )
    }
}

data class AccionesExportar(
    val onTipo: (TipoPeriodo) -> Unit = {},
    val onAnterior: () -> Unit = {},
    val onSiguiente: () -> Unit = {},
    val onViaje: (Long) -> Unit = {},
    val onDesde: (LocalDate) -> Unit = {},
    val onHasta: (LocalDate) -> Unit = {},
    val onCompartirPdf: () -> Unit = {},
    val onGuardarPdf: () -> Unit = {},
    val onCompartirCsv: () -> Unit = {},
    val onCerrar: () -> Unit = {},
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DialogoExportar(
    estado: ExportarUiState,
    acciones: AccionesExportar,
) {
    AlertDialog(
        onDismissRequest = acciones.onCerrar,
        title = { Text(stringResource(R.string.exportar)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TipoPeriodo.entries.forEach { tipo ->
                        FilterChip(
                            selected = estado.tipo == tipo,
                            onClick = { acciones.onTipo(tipo) },
                            label = { Text(stringResource(tipo.texto)) },
                            // Azul, no naranja: el naranja queda para los avisos (MT-44).
                            colors =
                                FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                        )
                    }
                }
                when (estado.tipo) {
                    TipoPeriodo.VIAJE -> ElegirViaje(estado, acciones.onViaje)
                    TipoPeriodo.FECHAS -> ElegirFechas(estado, acciones)
                    else -> PeriodoConFlechas(estado, acciones)
                }
                BigButton(
                    text = stringResource(R.string.accion_compartir_pdf),
                    onClick = acciones.onCompartirPdf,
                    enabled = !estado.exportando,
                    icon = Icons.Filled.Share,
                )
                OutlinedButton(
                    onClick = acciones.onGuardarPdf,
                    enabled = !estado.exportando,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.accion_guardar_pdf)) }
                OutlinedButton(
                    onClick = acciones.onCompartirCsv,
                    enabled = !estado.exportando,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.exportar_csv)) }
                Text(
                    stringResource(R.string.exportar_csv_ayuda),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                estado.mensaje?.let { MensajeExportarTexto(it) }
            }
        },
        confirmButton = { TextButton(onClick = acciones.onCerrar) { Text(stringResource(R.string.accion_cerrar)) } },
    )
}

private val TipoPeriodo.texto: Int
    get() =
        when (this) {
            TipoPeriodo.SEMANA -> R.string.resumen_semana
            TipoPeriodo.BISEMANA -> R.string.resumen_bisemana
            TipoPeriodo.MES -> R.string.exportar_mes
            TipoPeriodo.VIAJE -> R.string.exportar_viaje
            TipoPeriodo.FECHAS -> R.string.exportar_fechas
        }

/** Semana, bisemana o mes: «‹ Del 2 nov 2026 al 8 nov 2026 ›». */
@Composable
private fun PeriodoConFlechas(
    estado: ExportarUiState,
    acciones: AccionesExportar,
) {
    val (desde, hasta) = estado.dias ?: return
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = acciones.onAnterior, modifier = Modifier.size(TAMANO_FLECHA)) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = stringResource(R.string.resumen_anterior),
                modifier = Modifier.size(ICONO_FLECHA),
            )
        }
        Text(
            stringResource(R.string.resumen_periodo, desde.format(formatoFecha()), hasta.format(formatoFecha())),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        IconButton(
            onClick = acciones.onSiguiente,
            enabled = estado.puedeAvanzar,
            modifier = Modifier.size(TAMANO_FLECHA),
        ) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = stringResource(R.string.resumen_siguiente),
                modifier = Modifier.size(ICONO_FLECHA),
            )
        }
    }
}

/** El viaje elegido; al tocarlo, la lista de todos (del más reciente al más antiguo). */
@Composable
private fun ElegirViaje(
    estado: ExportarUiState,
    onViaje: (Long) -> Unit,
) {
    var abierto by remember { mutableStateOf(false) }
    Column {
        OutlinedButton(onClick = { abierto = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(estado.viaje?.nombre ?: stringResource(R.string.exportar_elegir_viaje))
        }
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            estado.viajes.forEach { viaje ->
                DropdownMenuItem(
                    text = { Text(viaje.nombre) },
                    onClick = {
                        onViaje(viaje.id)
                        abierto = false
                    },
                )
            }
        }
    }
}

private enum class CampoFecha { NINGUNO, DESDE, HASTA }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ElegirFechas(
    estado: ExportarUiState,
    acciones: AccionesExportar,
) {
    val (desde, hasta) = estado.dias ?: return
    var campo by remember { mutableStateOf(CampoFecha.NINGUNO) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            onClick = { campo = CampoFecha.DESDE },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text(stringResource(R.string.exportar_desde, desde.format(formatoFecha())))
        }
        OutlinedButton(
            onClick = { campo = CampoFecha.HASTA },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text(stringResource(R.string.exportar_hasta, hasta.format(formatoFecha())))
        }
    }
    if (campo != CampoFecha.NINGUNO) {
        val inicial = if (campo == CampoFecha.DESDE) desde else hasta
        // El DatePicker trabaja con milisegundos a medianoche UTC.
        val picker =
            rememberDatePickerState(
                initialSelectedDateMillis = inicial.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli(),
            )
        DatePickerDialog(
            onDismissRequest = { campo = CampoFecha.NINGUNO },
            confirmButton = {
                TextButton(onClick = {
                    picker.selectedDateMillis?.let { ms ->
                        val dia = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
                        if (campo == CampoFecha.DESDE) acciones.onDesde(dia) else acciones.onHasta(dia)
                    }
                    campo = CampoFecha.NINGUNO
                }) { Text(stringResource(R.string.accion_aceptar)) }
            },
            dismissButton = {
                TextButton(onClick = { campo = CampoFecha.NINGUNO }) { Text(stringResource(R.string.accion_cancelar)) }
            },
        ) { DatePicker(state = picker) }
    }
}

@Composable
private fun MensajeExportarTexto(mensaje: MensajeExportar) {
    val (texto, error) =
        when (mensaje) {
            MensajeExportar.GUARDADO -> R.string.pdf_guardado to false
            MensajeExportar.ERROR -> R.string.pdf_error to true
            MensajeExportar.SIN_VIAJES -> R.string.exportar_sin_viajes to true
        }
    Text(
        stringResource(texto),
        style = MaterialTheme.typography.bodyLarge,
        color = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
    )
}
