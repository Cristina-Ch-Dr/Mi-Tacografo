package com.cristinachdr.mitacografo.feature.settings

import android.content.ClipData
import android.content.ClipboardManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cristinachdr.mitacografo.R
import com.cristinachdr.mitacografo.domain.model.CopiaGuardada
import com.cristinachdr.mitacografo.domain.model.CopiaSeguridad
import com.cristinachdr.mitacografo.domain.model.ErrorCopia
import com.cristinachdr.mitacografo.domain.model.EstadoCopias
import com.cristinachdr.mitacografo.ui.FormatoHora
import com.cristinachdr.mitacografo.ui.format
import com.cristinachdr.mitacografo.ui.formatoDiaSemana
import com.cristinachdr.mitacografo.ui.formatoFecha
import java.time.Instant
import java.time.ZoneId

/**
 * Ajustes → «Copia de seguridad»: guardar todo en un archivo o como texto y restaurarlo en este u otro móvil,
 * y la copia automática de cada día en una carpeta (MT-61).
 */
@Composable
fun SeccionCopia(
    modifier: Modifier = Modifier,
    viewModel: CopiaViewModel = hiltViewModel(),
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()

    // Android abre su pantalla para elegir dónde guardar (Descargas, Drive…) o qué archivo abrir.
    val guardar =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            uri?.let { viewModel.onGuardarEn(it.toString()) }
        }
    val abrir =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri?.let { viewModel.onAbrir(it.toString()) }
        }
    val elegirCarpeta =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            uri?.let { viewModel.onCarpetaElegida(it.toString()) }
        }
    val context = LocalContext.current
    val etiqueta = stringResource(R.string.app_name)
    val portapapeles = remember(context) { context.getSystemService(ClipboardManager::class.java) }
    LaunchedEffect(estado.textoParaCopiar) {
        val texto = estado.textoParaCopiar ?: return@LaunchedEffect
        portapapeles?.setPrimaryClip(ClipData.newPlainText(etiqueta, texto))
        viewModel.onTextoCopiado()
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.copia_ayuda),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(
            onClick = { guardar.launch(viewModel.nombreArchivo()) },
            enabled = !estado.trabajando,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Filled.Share, contentDescription = null)
            Text(stringResource(R.string.copia_guardar), modifier = Modifier.padding(start = 8.dp))
        }
        OutlinedButton(
            // Algunos gestores de archivos no marcan los .json como JSON: se deja elegir cualquiera
            // y, si no es una copia, se dice.
            onClick = { abrir.launch(arrayOf("application/json", "application/octet-stream", "text/*")) },
            enabled = !estado.trabajando,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Filled.Refresh, contentDescription = null)
            Text(stringResource(R.string.copia_restaurar), modifier = Modifier.padding(start = 8.dp))
        }
        // Para pegarla en Telegram, notas o correo, y restaurarla pegándola (como en su app, b20).
        OutlinedButton(
            onClick = viewModel::onCopiarTexto,
            enabled = !estado.trabajando,
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.copia_texto_copiar)) }
        OutlinedButton(
            onClick = {
                val texto =
                    portapapeles
                        ?.primaryClip
                        ?.takeIf { it.itemCount > 0 }
                        ?.getItemAt(0)
                        ?.coerceToText(context)
                viewModel.onRestaurarTexto(texto?.toString())
            },
            enabled = !estado.trabajando,
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.copia_texto_restaurar)) }

        Text(
            stringResource(R.string.copia_auto_titulo),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(top = 8.dp),
        )
        CopiaAutomatica(
            estado = estado.automatica,
            nombreCarpeta = estado.nombreCarpeta,
            trabajando = estado.trabajando,
            onElegirCarpeta = { elegirCarpeta.launch(null) },
            onCopiarAhora = { viewModel.onCopiarAhora() },
            onCopiarIgualmente = { viewModel.onCopiarAhora(forzar = true) },
            onVerCopias = viewModel::onVerCopiasAutomaticas,
            onApagar = viewModel::onApagarAutomatica,
        )
        estado.mensaje?.let { MensajeCopiaTexto(it) }
    }

    estado.copiasGuardadas?.let { lista ->
        ElegirCopiaAutomatica(
            copias = lista,
            onElegir = viewModel::onElegirCopiaAutomatica,
            onCancelar = viewModel::onCerrarCopiasAutomaticas,
        )
    }

    estado.porRestaurar?.let { copia ->
        ConfirmarRestaurar(
            copia = copia,
            jornadasActuales = estado.jornadasActuales,
            onConfirmar = viewModel::onConfirmarRestaurar,
            onCancelar = viewModel::onCancelarRestaurar,
        )
    }
}

@Composable
private fun MensajeCopiaTexto(
    mensaje: MensajeCopia,
    modifier: Modifier = Modifier,
) {
    val (texto, esError) =
        when (mensaje) {
            MensajeCopia.Guardada -> {
                R.string.copia_guardada to false
            }

            MensajeCopia.Restaurada -> {
                R.string.copia_restaurada to false
            }

            MensajeCopia.NoSePudoGuardar -> {
                R.string.copia_error_guardar to true
            }

            MensajeCopia.NoSePudoLeer -> {
                R.string.copia_error_leer to true
            }

            MensajeCopia.AutomaticaHecha -> {
                R.string.copia_auto_hecha to false
            }

            MensajeCopia.CarpetaSinAcceso -> {
                R.string.copia_auto_sin_acceso to true
            }

            MensajeCopia.NadaQueCopiar -> {
                R.string.copia_auto_sin_jornadas to true
            }

            MensajeCopia.SinCopiasAutomaticas -> {
                R.string.copia_auto_ninguna_en_carpeta to true
            }

            MensajeCopia.TextoCopiado -> {
                R.string.copia_texto_copiado to false
            }

            is MensajeCopia.NoValida -> {
                when (mensaje.error) {
                    ErrorCopia.NO_ES_UNA_COPIA -> R.string.copia_error_no_es_copia
                    ErrorCopia.VERSION_MAS_NUEVA -> R.string.copia_error_version
                    ErrorCopia.DATOS_INCORRECTOS -> R.string.copia_error_datos
                } to true
            }
        }
    Text(
        stringResource(texto),
        style = MaterialTheme.typography.bodyLarge,
        color = if (esError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
        modifier = modifier,
    )
}

@Composable
private fun ConfirmarRestaurar(
    copia: CopiaSeguridad,
    jornadasActuales: Int,
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit,
) {
    val formato = formatoFecha()
    val zona = ZoneId.systemDefault()

    fun fecha(instante: Instant?) = instante?.atZone(zona)?.format(formato).orEmpty()

    val numero = copia.jornadas.size
    val contenido =
        buildString {
            append(stringResource(R.string.copia_resumen_creada, fecha(copia.creada)))
            append('\n')
            append(pluralStringResource(R.plurals.copia_resumen_jornadas, numero, numero))
            if (numero >
                0
            ) {
                append(
                    ' ',
                ).append(stringResource(R.string.copia_resumen_rango, fecha(copia.desde), fecha(copia.hasta)))
            }
            append("\n\n")
            append(
                if (jornadasActuales == 0) {
                    stringResource(R.string.copia_aviso_sin_jornadas)
                } else {
                    pluralStringResource(R.plurals.copia_aviso_reemplazar, jornadasActuales, jornadasActuales)
                },
            )
        }
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(stringResource(R.string.copia_confirmar_titulo)) },
        text = { Text(contenido) },
        confirmButton = {
            TextButton(onClick = onConfirmar) {
                Text(stringResource(R.string.copia_confirmar), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onCancelar) { Text(stringResource(R.string.accion_cancelar)) } },
    )
}

/** «sáb 28 nov 2026 18:00». */
@Composable
private fun diaHora(instante: Instant): String {
    val hora = instante.atZone(ZoneId.systemDefault())
    return "${hora.format(formatoDiaSemana())} ${hora.format(formatoFecha())} ${hora.format(FormatoHora)}"
}

/** La copia automática: apagada (con «Elegir carpeta») o la carpeta, la última copia y sus botones. */
@Composable
private fun CopiaAutomatica(
    estado: EstadoCopias,
    nombreCarpeta: String?,
    trabajando: Boolean,
    onElegirCarpeta: () -> Unit,
    onCopiarAhora: () -> Unit,
    onCopiarIgualmente: () -> Unit,
    onVerCopias: () -> Unit,
    onApagar: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (estado.carpeta == null) {
            Text(
                stringResource(R.string.copia_auto_apagada),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(onClick = onElegirCarpeta, enabled = !trabajando, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.copia_auto_elegir_carpeta))
            }
        } else {
            Text(
                stringResource(R.string.copia_auto_carpeta, nombreCarpeta.orEmpty()),
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                estado.ultimaAutomatica?.let { ultima ->
                    val jornadas = estado.jornadasUltima ?: 0
                    stringResource(R.string.copia_auto_ultima, diaHora(ultima)) + " " +
                        pluralStringResource(R.plurals.copia_auto_jornadas, jornadas, jornadas)
                } ?: stringResource(R.string.copia_auto_ultima_ninguna),
                style = MaterialTheme.typography.bodyLarge,
            )
            if (estado.frenada) {
                Text(
                    stringResource(R.string.copia_auto_frenada),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.error,
                )
                OutlinedButton(
                    onClick = onCopiarIgualmente,
                    enabled = !trabajando,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.copia_auto_copiar_igualmente), color = MaterialTheme.colorScheme.error)
                }
            } else {
                OutlinedButton(onClick = onCopiarAhora, enabled = !trabajando, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.copia_auto_copiar_ahora))
                }
            }
            OutlinedButton(onClick = onVerCopias, enabled = !trabajando, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.copia_auto_restaurar))
            }
            OutlinedButton(onClick = onElegirCarpeta, enabled = !trabajando, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.copia_auto_cambiar_carpeta))
            }
            TextButton(onClick = onApagar, enabled = !trabajando) {
                Text(stringResource(R.string.copia_auto_apagar))
            }
        }
    }
}

/** Las copias automáticas de la carpeta, por día y con cuántas jornadas tiene cada una. */
@Composable
private fun ElegirCopiaAutomatica(
    copias: List<CopiaGuardada>,
    onElegir: (CopiaGuardada) -> Unit,
    onCancelar: () -> Unit,
) {
    val formato = formatoFecha()
    val diaSemana = formatoDiaSemana()
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(stringResource(R.string.copia_auto_restaurar)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                copias.forEach { copia ->
                    val jornadas =
                        copia.jornadas?.let { pluralStringResource(R.plurals.copia_auto_jornadas, it, it) }
                            ?: stringResource(R.string.copia_auto_rota)
                    TextButton(
                        onClick = { onElegir(copia) },
                        enabled = copia.jornadas != null,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            "${copia.dia.format(diaSemana)} ${copia.dia.format(formato)} · $jornadas",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onCancelar) { Text(stringResource(R.string.accion_cancelar)) } },
    )
}
