package com.cristinachdr.mitacografo.feature.welcome

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cristinachdr.mitacografo.R
import com.cristinachdr.mitacografo.feature.settings.SeccionIdioma
import com.cristinachdr.mitacografo.ui.components.ALTURA_TACTIL
import com.cristinachdr.mitacografo.ui.components.BigButton
import com.cristinachdr.mitacografo.ui.components.CampoPais
import com.cristinachdr.mitacografo.ui.components.EstadoPermisosAvisos

/**
 * Bienvenida del primer arranque (MT-36, espec. §15 y §3.2): en tres pasos, el idioma y el aviso legal, los
 * permisos para que los avisos lleguen (en Android 14 las alarmas exactas vienen denegadas) y los países de la
 * empresa y de residencia (sin ellos las reglas de los reducidos quedan «No verificado»). Todo se puede cambiar
 * después en Ajustes.
 */
@Composable
fun BienvenidaScreen(viewModel: BienvenidaViewModel) {
    val paises by viewModel.paises.collectAsStateWithLifecycle()
    var paso by rememberSaveable { mutableIntStateOf(0) }
    BienvenidaContent(
        paso = paso,
        paises = paises,
        acciones =
            AccionesBienvenida(
                onSiguiente = { paso++ },
                onAtras = { paso-- },
                onPaisEmpresa = viewModel::onPaisEmpresa,
                onPaisResidencia = viewModel::onPaisResidencia,
                onTerminar = viewModel::onTerminar,
            ),
        permisos = { EstadoPermisosAvisos(soloSiFalta = false) },
        idioma = { SeccionIdioma() },
    )
}

data class AccionesBienvenida(
    val onSiguiente: () -> Unit = {},
    val onAtras: () -> Unit = {},
    val onPaisEmpresa: (String) -> Unit = {},
    val onPaisResidencia: (String) -> Unit = {},
    val onTerminar: () -> Unit = {},
)

/** @param permisos y [idioma] se pasan aparte porque leen Android: así los tests pintan la pantalla sin ellos. */
@Composable
fun BienvenidaContent(
    paso: Int,
    paises: PaisesBienvenida,
    acciones: AccionesBienvenida,
    modifier: Modifier = Modifier,
    permisos: @Composable () -> Unit = {},
    idioma: @Composable () -> Unit = {},
) {
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // Franja azul arriba, como la barra del resto de la app: los iconos de la barra de estado son blancos.
        Surface(color = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary) {
            Text(
                stringResource(R.string.bienvenida_paso, paso + 1, PASOS),
                style = MaterialTheme.typography.titleMedium,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }
        Column(
            Modifier
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when (paso) {
                0 -> PasoAviso(idioma)
                1 -> PasoPermisos(permisos)
                else -> PasoPaises(paises, acciones)
            }
            BigButton(
                text =
                    stringResource(
                        when (paso) {
                            0 -> R.string.bienvenida_entendido
                            PASOS - 1 -> R.string.bienvenida_empezar
                            else -> R.string.bienvenida_siguiente
                        },
                    ),
                onClick = if (paso >= PASOS - 1) acciones.onTerminar else acciones.onSiguiente,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (paso > 0) {
                    TextButton(onClick = acciones.onAtras, modifier = Modifier.heightIn(min = ALTURA_TACTIL)) {
                        Text(stringResource(R.string.bienvenida_atras))
                    }
                }
                if (paso in 1 until PASOS - 1) {
                    TextButton(onClick = acciones.onSiguiente, modifier = Modifier.heightIn(min = ALTURA_TACTIL)) {
                        Text(stringResource(R.string.bienvenida_luego))
                    }
                }
            }
        }
    }
}

private const val PASOS = 3

@Composable
private fun Titulo(texto: String) {
    Text(
        texto,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun Explicacion(texto: String) {
    Text(texto, style = MaterialTheme.typography.bodyLarge)
}

/** Paso 1: qué es, el idioma (por si el móvil está en otro) y el aviso legal. */
@Composable
private fun PasoAviso(idioma: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Image(
                painter = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = null,
                modifier = Modifier.size(72.dp),
            )
            Titulo(stringResource(R.string.bienvenida_titulo))
        }
        Explicacion(stringResource(R.string.bienvenida_que_es))
        Text(
            stringResource(R.string.ajustes_seccion_idioma),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
        idioma()
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors =
                CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(R.string.aviso_legal_titulo),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(stringResource(R.string.pdf_aviso_legal), style = MaterialTheme.typography.bodyLarge)
                Text(stringResource(R.string.aviso_privacidad), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** Paso 2: lo que Android necesita para que los avisos de la jornada y el despertador lleguen a su hora. */
@Composable
private fun PasoPermisos(permisos: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Titulo(stringResource(R.string.bienvenida_permisos_titulo))
        Explicacion(stringResource(R.string.bienvenida_permisos_texto))
        permisos()
    }
}

/** Paso 3: los países que piden las reglas de los descansos reducidos. */
@Composable
private fun PasoPaises(
    paises: PaisesBienvenida,
    acciones: AccionesBienvenida,
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Titulo(stringResource(R.string.bienvenida_paises_titulo))
        Explicacion(stringResource(R.string.ajustes_paises_ayuda))
        CampoPais(
            valor = paises.empresa,
            onCambio = acciones.onPaisEmpresa,
            etiqueta = stringResource(R.string.ajustes_pais_empresa),
            preferencias = paises.preferencias,
        )
        CampoPais(
            valor = paises.residencia,
            onCambio = acciones.onPaisResidencia,
            etiqueta = stringResource(R.string.ajustes_pais_residencia),
            preferencias = paises.preferencias,
        )
        Text(
            stringResource(R.string.bienvenida_despues),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
