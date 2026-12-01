package com.cristinachdr.mitacografo

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import com.cristinachdr.mitacografo.di.RelojDePrueba
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.Duration

/**
 * T27 (MT-38): de principio a fin, como lo haría el conductor en un móvil nuevo: pasa la bienvenida, inicia una
 * jornada, la termina 9 h después con los km y la conducción del tacógrafo, y la ve en el Historial.
 *
 * Usa una base de datos en memoria (ver `ModulosDePrueba`): no toca los datos que haya en el emulador.
 */
@HiltAndroidTest
class JornadaCompletaTest {
    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val app = createAndroidComposeRule<MainActivity>()

    @Before
    fun preparar() = hilt.inject()

    private fun tocar(texto: String) {
        app.waitUntil(ESPERA_MS) { app.onAllNodesWithText(texto).fetchSemanticsNodes().isNotEmpty() }
        val nodo = app.onAllNodes(hasText(texto) and hasClickAction()).onFirst()
        // La barra de pestañas no está dentro de un scroll: ahí no hace falta (ni se puede) desplazar.
        runCatching { nodo.performScrollTo() }
        nodo.performClick()
    }

    private fun escribir(
        etiqueta: String,
        valor: String,
    ) {
        app.waitUntil(ESPERA_MS) {
            app.onAllNodes(hasText(etiqueta) and hasSetTextAction()).fetchSemanticsNodes().isNotEmpty()
        }
        app
            .onAllNodes(hasText(etiqueta) and hasSetTextAction())
            .onFirst()
            .performScrollTo()
            .performTextReplacement(valor)
    }

    private fun esperarTexto(
        texto: String,
        parcial: Boolean = false,
    ) {
        app.waitUntil(ESPERA_MS) {
            app.onAllNodes(hasText(texto, substring = parcial)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun iniciarFinalizarYVerlaEnElHistorial() {
        // Bienvenida: es un móvil nuevo.
        tocar("Entendido")
        tocar("Ahora no")
        tocar("Empezar")

        // Iniciar: 1.000 km. El reloj se adelanta 9 h antes de guardar: el formulario de finalizar nacerá ya
        // con la hora de fin 9 h después.
        escribir("Km del camión al empezar", "1000")
        RelojDePrueba.ahora = RelojDePrueba.ahora.plus(Duration.ofHours(9))
        tocar("Iniciar jornada")
        esperarTexto("Finalizar jornada")

        // Finalizar: 1.500 km y 7 h 30 de conducción.
        escribir("Km del camión al terminar", "1500")
        escribir("Horas", "7")
        escribir("Minutos", "30")
        tocar("Finalizar jornada")
        esperarTexto("Sin jornada en curso")

        // En el Historial, con sus km y su conducción. Arriba ya sale «500 km» en el total de la semana: se busca
        // la línea de la jornada. El Historial es una lista perezosa y en una pantalla pequeña (la del emulador de
        // la CI) la jornada queda debajo, sin dibujar: hay que bajar hasta ella.
        tocar("Historial")
        val jornada = hasText("500\u00A0km · Conducción 7", substring = true)
        app.waitUntil(ESPERA_MS) { app.onAllNodes(hasScrollToNodeAction()).fetchSemanticsNodes().isNotEmpty() }
        app.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(jornada)
        app.onNode(jornada).assertExists()
    }

    private companion object {
        // Holgado: el emulador de la CI va mucho más lento que un móvil.
        const val ESPERA_MS = 20_000L
    }
}
