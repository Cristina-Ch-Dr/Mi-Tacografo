package com.cristinachdr.mitacografo.feature.home

import android.app.NotificationManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cristinachdr.mitacografo.R
import com.cristinachdr.mitacografo.domain.model.ANTELACIONES_DESPERTADOR
import com.cristinachdr.mitacografo.platform.PermisosAvisos
import com.cristinachdr.mitacografo.ui.FormatoHora
import com.cristinachdr.mitacografo.ui.components.ALTURA_TACTIL
import com.cristinachdr.mitacografo.ui.components.CampoNumero
import com.cristinachdr.mitacografo.ui.components.DialogoHora
import com.cristinachdr.mitacografo.ui.formatoDiaSemana
import com.cristinachdr.mitacografo.ui.textoDuracion
import java.time.Duration
import java.time.LocalTime
import java.time.ZonedDateTime

/** Las acciones de «Cuándo salir» y el despertador (MT-57). */
data class AccionesDespertador(
    val onPoner: (ZonedDateTime) -> Unit = {},
    val onQuitar: () -> Unit = {},
    val onAntelacion: (Duration) -> Unit = {},
    /** Cambiar a mano la hora de salida de una opción (MT-60). */
    val onSalida: (Duration, LocalTime) -> Unit = { _, _ -> },
    val onRestaurarSalida: (Duration) -> Unit = {},
    /** «⏰ Hora propia»: el despertador a cualquier hora (MT-60). */
    val onHoraPropia: (LocalTime) -> Unit = {},
)

/**
 * «Cuándo salir» (MT-57), al terminar la jornada: con 9 h y con 11 h de descanso, a qué hora puede salir y a
 * qué hora despertar, con un ⏰ para poner el despertador. Debajo, cuánto antes despertar.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TarjetaCuandoSalir(
    state: HomeUiState,
    acciones: AccionesDespertador,
    modifier: Modifier = Modifier,
) {
    var otraAntelacion by remember { mutableStateOf(false) }
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                stringResource(R.string.cuando_salir_titulo),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            state.salidas.forEach { salida -> FilaSalida(salida, acciones) }
            Text(
                stringResource(R.string.cuando_salir_toca_salida),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            HoraPropia(state.despertador, acciones.onHoraPropia)
            state.despertador?.let { DespertadorPuesto(it, acciones.onQuitar) }
            HorizontalDivider()
            Text(stringResource(R.string.cuando_salir_antelacion), style = MaterialTheme.typography.bodyLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ANTELACIONES_DESPERTADOR.forEach { opcion ->
                    FilterChip(
                        selected = state.antelacion == opcion,
                        onClick = { acciones.onAntelacion(opcion) },
                        label = { Text(stringResource(R.string.formato_minutos, opcion.toMinutes())) },
                        modifier = Modifier.heightIn(min = ALTURA_TACTIL),
                    )
                }
                FilterChip(
                    selected = state.antelacion !in ANTELACIONES_DESPERTADOR,
                    onClick = { otraAntelacion = true },
                    label = {
                        Text(
                            if (state.antelacion in ANTELACIONES_DESPERTADOR) {
                                stringResource(R.string.cuando_salir_otra)
                            } else {
                                stringResource(R.string.formato_minutos, state.antelacion.toMinutes())
                            },
                        )
                    },
                    modifier = Modifier.heightIn(min = ALTURA_TACTIL),
                )
            }
        }
    }
    if (otraAntelacion) {
        DialogoAntelacion(
            actual = state.antelacion,
            onAceptar = {
                acciones.onAntelacion(it)
                otraAntelacion = false
            },
            onCancelar = { otraAntelacion = false },
        )
    }
}

/**
 * «Con 9 h de descanso · Salida mié 04:40 · Despertar 03:40» y el ⏰. La salida se toca para cambiarla a mano
 * (MT-60); entonces sale ↺ para volver a la calculada y, si no llega a 9 h de descanso, en rojo.
 */
@Composable
private fun FilaSalida(
    salida: SalidaUi,
    acciones: AccionesDespertador,
) {
    var eligiendo by remember { mutableStateOf(false) }
    var confirmarCorto by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                if (salida.manual) {
                    stringResource(R.string.cuando_salir_descanso_real, textoDuracion(salida.descansoReal))
                } else {
                    stringResource(R.string.cuando_salir_descanso, salida.descanso.toHours())
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (salida.corto) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 4.dp),
            ) {
                val cambiar = stringResource(R.string.cuando_salir_cambiar_salida)
                OutlinedButton(
                    onClick = { eligiendo = true },
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier =
                        Modifier
                            .heightIn(min = ALTURA_TACTIL)
                            .semantics { onClick(label = cambiar, action = null) },
                ) {
                    Text(
                        stringResource(R.string.cuando_salir_salida, textoDiaYHora(salida.salida)) + " ✎",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
                if (salida.manual) {
                    val volver = stringResource(R.string.cuando_salir_volver_calculada)
                    OutlinedButton(
                        onClick = { acciones.onRestaurarSalida(salida.descanso) },
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.size(ALTURA_TACTIL).semantics { contentDescription = volver },
                    ) {
                        // TalkBack lee la descripción, no el símbolo.
                        Text(
                            "↺",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.clearAndSetSemantics {},
                        )
                    }
                }
            }
            Text(
                stringResource(R.string.cuando_salir_despertar, textoDiaYHora(salida.despertar)),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            // Una salida a mano que deja menos de 9 h: se dice por qué no vale (MT-62).
            if (salida.corto) {
                Text(
                    stringResource(R.string.cuando_salir_no_cumple),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
        FilledTonalButton(
            onClick = { if (salida.corto) confirmarCorto = true else acciones.onPoner(salida.despertar) },
            enabled = !salida.pasada,
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Text(stringResource(R.string.accion_poner_despertador))
        }
    }
    if (confirmarCorto) {
        AlertDialog(
            onDismissRequest = { confirmarCorto = false },
            title = { Text(stringResource(R.string.cuando_salir_corto_titulo)) },
            text = { Text(stringResource(R.string.cuando_salir_corto_texto, textoDuracion(salida.descansoReal))) },
            confirmButton = {
                TextButton(onClick = {
                    acciones.onPoner(salida.despertar)
                    confirmarCorto = false
                }) { Text(stringResource(R.string.cuando_salir_corto_poner), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmarCorto = false }) { Text(stringResource(R.string.accion_cancelar)) }
            },
        )
    }
    if (eligiendo) {
        DialogoHora(
            inicial = salida.salida.toLocalTime(),
            onAceptar = {
                acciones.onSalida(salida.descanso, it)
                eligiendo = false
            },
            onCancelar = { eligiendo = false },
        )
    }
}

/** «⏰ Hora propia» (MT-60): el despertador a la hora que quiera, aunque no sea la de una de las dos salidas. */
@Composable
private fun HoraPropia(
    despertador: ZonedDateTime?,
    onHora: (LocalTime) -> Unit,
) {
    var eligiendo by remember { mutableStateOf(false) }
    OutlinedButton(onClick = { eligiendo = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Text(stringResource(R.string.accion_hora_propia))
    }
    if (eligiendo) {
        DialogoHora(
            inicial = despertador?.toLocalTime() ?: LocalTime.of(5, 0),
            onAceptar = {
                onHora(it)
                eligiendo = false
            },
            onCancelar = { eligiendo = false },
        )
    }
}

/** «⏰ Despertador a las 03:40» con «Quitar», y lo que falta para que suene bien (permisos). */
@Composable
private fun DespertadorPuesto(
    hora: ZonedDateTime,
    onQuitar: () -> Unit,
) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.despertador_puesto, textoDiaYHora(hora)),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.weight(1f),
            )
            OutlinedButton(onClick = onQuitar, modifier = Modifier.heightIn(min = ALTURA_TACTIL)) {
                Text(stringResource(R.string.accion_quitar))
            }
        }
        if (!PermisosAvisos.alarmasExactasPermitidas(context)) {
            Aviso(stringResource(R.string.despertador_sin_exactas)) {
                context.startActivity(PermisosAvisos.intentAlarmasExactas(context))
            }
        }
        // Android 14+: sin este permiso no sale la pantalla de alarma encima del bloqueo (sí suena).
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
            !context.getSystemService(NotificationManager::class.java).canUseFullScreenIntent()
        ) {
            Aviso(stringResource(R.string.despertador_sin_pantalla_completa)) {
                context.startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                        Uri.parse("package:${context.packageName}"),
                    ),
                )
            }
        }
    }
}

@Composable
private fun Aviso(
    texto: String,
    onArreglar: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(texto, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
        OutlinedButton(onClick = onArreglar, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.accion_activar))
        }
    }
}

/** Otra antelación, en minutos (hasta 240). */
@Composable
private fun DialogoAntelacion(
    actual: Duration,
    onAceptar: (Duration) -> Unit,
    onCancelar: () -> Unit,
) {
    var minutos by remember { mutableStateOf(actual.toMinutes().toString()) }
    val valor = minutos.toLongOrNull()?.takeIf { it in 0..MAXIMO_MINUTOS }
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(stringResource(R.string.cuando_salir_antelacion)) },
        text = { CampoNumero(minutos, { minutos = it.take(3) }, stringResource(R.string.campo_minutos)) },
        confirmButton = {
            TextButton(onClick = { valor?.let { onAceptar(Duration.ofMinutes(it)) } }, enabled = valor != null) {
                Text(stringResource(R.string.accion_aceptar))
            }
        },
        dismissButton = { TextButton(onClick = onCancelar) { Text(stringResource(R.string.accion_cancelar)) } },
    )
}

private const val MAXIMO_MINUTOS = 240L

@Composable
private fun textoDiaYHora(hora: ZonedDateTime): String =
    "${hora.format(formatoDiaSemana())} ${hora.format(FormatoHora)}"

/** Tras un descanso largo ya no hay hora de salida que esperar (MT-62): «ya puedes salir cuando quieras». */
@Composable
fun TarjetaYaPuedesSalir(
    descansado: java.time.Duration,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primaryContainer),
    ) {
        Text(
            stringResource(R.string.cuando_salir_ya_puedes, textoDuracion(descansado)),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(16.dp),
        )
    }
}
