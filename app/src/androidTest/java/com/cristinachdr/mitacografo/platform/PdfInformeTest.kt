package com.cristinachdr.mitacografo.platform

import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.cristinachdr.mitacografo.domain.model.Jornada
import com.cristinachdr.mitacografo.domain.model.completarDescansos
import com.cristinachdr.mitacografo.domain.model.resumirDias
import com.cristinachdr.mitacografo.domain.rules.ContextoReglas
import com.cristinachdr.mitacografo.domain.rules.MotorReglas
import com.cristinachdr.mitacografo.domain.rules.reglasDelPeriodo
import com.cristinachdr.mitacografo.domain.usecase.Informe
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * T26 (MT-33B): el PDF de verdad, con `PdfDocument`, y contado con `PdfRenderer`. Datos inventados.
 *
 * Se lanza con `./gradlew :app:connectedDebugAndroidTest` (lo hace la CI en un emulador limpio). Ojo: ese comando
 * desinstala la app al terminar y borra sus datos; en un emulador con datos de verdad, instalar los dos APK y lanzar
 * `adb shell am instrument -w com.cristinachdr.mitacografo.test/com.cristinachdr.mitacografo.HiltTestRunner`.
 */
@RunWith(AndroidJUnit4::class)
class PdfInformeTest {
    private val contexto = InstrumentationRegistry.getInstrumentation().targetContext
    private val madrid = ZoneId.of("Europe/Madrid")

    private fun jornadas(dias: Int): List<Jornada> {
        val primero = LocalDate.of(2026, 9, 7)
        return (0 until dias).map { i ->
            val dia = primero.plusDays(i.toLong())
            Jornada(
                id = i + 1L,
                inicio = LocalDateTime.of(dia, java.time.LocalTime.of(6, 0)).atZone(madrid).toInstant(),
                zonaInicio = madrid,
                kmInicio = i * 600,
                fin = LocalDateTime.of(dia, java.time.LocalTime.of(17, 0)).atZone(madrid).toInstant(),
                zonaFin = madrid,
                kmFin = i * 600 + 600,
                paisInicio = "ES",
                paisFin = "FR",
                // Uno de cada siete pasa de 10 h: sale «Excedido» en la tabla de reglas.
                conduccionTacografo = Duration.ofMinutes(if (i % 7 == 1) 640L else 500L),
            )
        }
    }

    private fun informe(dias: Int): Informe {
        val js = jornadas(dias)
        val descansos = completarDescansos(js, emptyList())
        val resumen =
            resumirDias(
                js,
                descansos,
                js
                    .first()
                    .inicio
                    .atZone(madrid)
                    .toLocalDate(),
                js
                    .last()
                    .inicio
                    .atZone(madrid)
                    .toLocalDate(),
            )
        val reglas =
            MotorReglas().evaluar(
                ContextoReglas(
                    jornadas = js,
                    descansos = descansos,
                    descansoEntreJornadas = true,
                    zonaReferencia = madrid,
                    ahora = js.last().fin!!.plus(Duration.ofDays(1)),
                    paisEmpresa = "ES",
                    paisResidencia = "ES",
                ),
            )
        return Informe(
            resumen = resumen,
            conductor = "Conductor de prueba",
            generado = js.last().fin!!,
            zona = madrid,
            reglas = reglasDelPeriodo(reglas, resumen),
        )
    }

    private fun paginas(bytes: ByteArray): Int {
        val archivo = File(contexto.cacheDir, "prueba-t26.pdf").apply { writeBytes(bytes) }
        ParcelFileDescriptor.open(archivo, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
            PdfRenderer(fd).use { return it.pageCount }
        }
    }

    @Test
    fun unaSemanaCabeEnUnaPaginaConSusReglas() =
        runBlocking {
            val informe = informe(dias = 3)
            assertEquals(1, informe.reglas?.semanas?.size)

            val bytes = PdfInformeAndroid(contexto).generar(informe)

            assertEquals(1, paginas(bytes))
        }

    @Test
    fun dosMesesOcupanVariasPaginas() =
        runBlocking {
            val informe = informe(dias = 60)
            assertTrue(informe.reglas!!.semanas.size >= 9)

            val bytes = PdfInformeAndroid(contexto).generar(informe)

            assertTrue("Páginas: ${paginas(bytes)}", paginas(bytes) >= 4)
        }
}
