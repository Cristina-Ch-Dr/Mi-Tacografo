package com.cristinachdr.mitacografo.feature.settings

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.cristinachdr.mitacografo.R
import com.cristinachdr.mitacografo.platform.IdiomaApp

/**
 * Ajustes → «Idioma de la app» (MT-34): igual que el móvil, español o ucraniano. Cambia al momento, sin tocar
 * el idioma del móvil. Cada idioma se escribe en su propio idioma, para que se encuentre aunque no se entienda
 * el que está puesto.
 */
@Composable
fun SeccionIdioma(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val actual = remember { IdiomaApp.elegido(context) }
    val opciones =
        listOf(
            null to stringResource(R.string.idioma_movil),
            "es" to "Español",
            "uk" to "Українська",
        )
    Column(modifier.selectableGroup()) {
        opciones.forEach { (idioma, nombre) ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .selectable(
                            selected = actual == idioma,
                            role = Role.RadioButton,
                            onClick = { if (activity != null && idioma != actual) IdiomaApp.cambiar(activity, idioma) },
                        ),
            ) {
                RadioButton(selected = actual == idioma, onClick = null)
                Text(nombre, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 12.dp))
            }
        }
    }
}
