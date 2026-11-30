package com.cristinachdr.mitacografo.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.cristinachdr.mitacografo.R
import com.cristinachdr.mitacografo.domain.model.ErrorDescanso
import com.cristinachdr.mitacografo.domain.model.ErrorJornada
import com.cristinachdr.mitacografo.domain.model.ErrorViaje
import com.cristinachdr.mitacografo.ui.ErrorCampo
import com.cristinachdr.mitacografo.ui.mensaje

/** Campo de texto grande, con su mensaje de error debajo si lo hay. */
@Composable
fun CampoTexto(
    valor: String,
    onCambio: (String) -> Unit,
    etiqueta: String,
    modifier: Modifier = Modifier,
    error: ErrorCampo? = null,
    teclado: KeyboardOptions =
        KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
    unaLinea: Boolean = true,
) {
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(etiqueta) },
        isError = error != null,
        supportingText = error?.let { { Text(stringResource(it.mensaje)) } },
        // En las observaciones (varias líneas) la tecla sigue siendo «salto de línea».
        keyboardOptions = if (unaLinea) teclado else teclado.copy(imeAction = ImeAction.Default),
        singleLine = unaLinea,
        minLines = if (unaLinea) 1 else 2,
        textStyle = MaterialTheme.typography.bodyLarge,
        modifier = modifier.fillMaxWidth(),
    )
}

/** Campo solo numérico: abre el teclado de números. */
@Composable
fun CampoNumero(
    valor: String,
    onCambio: (String) -> Unit,
    etiqueta: String,
    modifier: Modifier = Modifier,
    error: ErrorCampo? = null,
) {
    CampoTexto(
        valor = valor,
        onCambio = { nuevo -> onCambio(nuevo.filter(Char::isDigit)) },
        etiqueta = etiqueta,
        error = error,
        // «Siguiente» en el teclado: de los km pasa a las horas y a los minutos sin tocar la pantalla (MT-63).
        teclado = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
        modifier = modifier,
    )
}

/** Lista de errores del dominio, en rojo, encima del botón de guardar. */
@Composable
fun ListaErrores(
    errores: Set<ErrorJornada>,
    modifier: Modifier = Modifier,
) = ListaMensajes(errores.map { it.mensaje }, modifier)

/** Lo mismo para las pausas y los descansos. */
@Composable
fun ListaErroresDescanso(
    errores: Set<ErrorDescanso>,
    modifier: Modifier = Modifier,
) = ListaMensajes(errores.map { it.mensaje }, modifier)

/** Lo mismo para los viajes. */
@Composable
fun ListaErroresViaje(
    errores: Set<ErrorViaje>,
    modifier: Modifier = Modifier,
) = ListaMensajes(errores.map { it.mensaje }, modifier)

@Composable
private fun ListaMensajes(
    @StringRes mensajes: List<Int>,
    modifier: Modifier = Modifier,
) {
    if (mensajes.isEmpty()) return
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        mensajes.distinct().forEach { mensaje ->
            Text(
                text = "• " + stringResource(mensaje),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}

/**
 * «Más datos (ciudad, comunidad, observaciones)» plegable (MT-62): lo que no hace falta cada día no alarga el
 * formulario. Se abre solo si ya hay algo escrito, para que no se esconda lo apuntado.
 */
@Composable
fun MasDatos(
    abierto: Boolean,
    modifier: Modifier = Modifier,
    contenido: @Composable () -> Unit,
) {
    var visible by rememberSaveable { mutableStateOf(abierto) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TextButton(onClick = { visible = !visible }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(
                stringResource(if (visible) R.string.mas_datos_ocultar else R.string.mas_datos),
                style = MaterialTheme.typography.titleSmall,
            )
        }
        if (visible) contenido()
    }
}
