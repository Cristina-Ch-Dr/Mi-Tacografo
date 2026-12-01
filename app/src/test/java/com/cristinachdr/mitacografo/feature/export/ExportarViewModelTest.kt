package com.cristinachdr.mitacografo.feature.export

import com.cristinachdr.mitacografo.MainDispatcherRule
import com.cristinachdr.mitacografo.domain.fake.FakeDescansoRepository
import com.cristinachdr.mitacografo.domain.fake.FakeJornadaRepository
import com.cristinachdr.mitacografo.domain.fake.FakeSettingsRepository
import com.cristinachdr.mitacografo.domain.fake.FakeViajeRepository
import com.cristinachdr.mitacografo.domain.model.ArchivosCsv
import com.cristinachdr.mitacografo.domain.model.Jornada
import com.cristinachdr.mitacografo.domain.model.PeriodoExport
import com.cristinachdr.mitacografo.domain.model.Viaje
import com.cristinachdr.mitacografo.domain.usecase.Informe
import com.cristinachdr.mitacografo.domain.usecase.ObtenerInformeReglas
import com.cristinachdr.mitacografo.domain.usecase.PrepararInforme
import com.cristinachdr.mitacografo.platform.ArchivosInforme
import com.cristinachdr.mitacografo.platform.GeneradorCsv
import com.cristinachdr.mitacografo.platform.GeneradorPdf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId

/** «Exportar» (MT-33). Datos inventados. */
class ExportarViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val madrid = ZoneId.of("Europe/Madrid")

    /** "Ahora": jueves 12/11/2026. */
    private val reloj = Clock.fixed(LocalDateTime.of(2026, 11, 12, 20, 0).atZone(madrid).toInstant(), madrid)
    private val lunes = LocalDate.of(2026, 11, 9)

    private fun jornada(
        id: Long,
        dia: Int,
        viaje: Long? = null,
    ) = Jornada(
        id = id,
        inicio = LocalDateTime.of(2026, 11, dia, 6, 0).atZone(madrid).toInstant(),
        zonaInicio = madrid,
        kmInicio = 0,
        fin = LocalDateTime.of(2026, 11, dia, 17, 0).atZone(madrid).toInstant(),
        zonaFin = madrid,
        kmFin = 500,
        viajeId = viaje,
    )

    private val viaje =
        Viaje(
            id = 7,
            nombre = "Murcia – Kyiv (2)",
            inicio = LocalDateTime.of(2026, 11, 3, 5, 0).atZone(madrid).toInstant(),
            zonaInicio = madrid,
        )

    private class FakePdf : GeneradorPdf {
        val informes = mutableListOf<Informe>()

        override suspend fun generar(informe: Informe): ByteArray {
            informes += informe
            return byteArrayOf(1, 2, 3)
        }
    }

    private class FakeCsv : GeneradorCsv {
        override fun generar(
            informe: Informe,
            viajes: List<Viaje>,
        ) = ArchivosCsv("j${informe.resumen.numJornadas}", "v${viajes.size}", "d")
    }

    private class FakeArchivos(
        val falla: Boolean = false,
    ) : ArchivosInforme {
        val guardados = mutableMapOf<String, ByteArray>()
        val compartidos = mutableMapOf<String, ByteArray>()

        override suspend fun guardar(
            destino: String,
            bytes: ByteArray,
        ) {
            if (falla) throw IOException("lleno")
            guardados[destino] = bytes
        }

        override suspend fun paraCompartirVarios(archivos: Map<String, ByteArray>): List<String> {
            compartidos.putAll(archivos)
            return archivos.keys.map { "content://prueba/$it" }
        }
    }

    private val pdf = FakePdf()
    private val archivos = FakeArchivos()

    private fun viewModel(archivos: ArchivosInforme = this.archivos): ExportarViewModel {
        val jornadas = FakeJornadaRepository(listOf(jornada(1, 3, viaje = 7), jornada(2, 4, viaje = 7), jornada(3, 10)))
        val descansos = FakeDescansoRepository()
        val settings = FakeSettingsRepository()
        val preparar =
            PrepararInforme(
                jornadas,
                descansos,
                FakeViajeRepository(listOf(viaje)),
                settings,
                ObtenerInformeReglas(jornadas, descansos, settings, reloj),
                reloj,
            )
        return ExportarViewModel(preparar, pdf, FakeCsv(), archivos, reloj)
    }

    @Test
    fun `el PDF de un viaje en un toque, con su nombre`() {
        val vm = viewModel()
        vm.onAbrir(PeriodoExport.DeViaje(7))

        vm.onCompartirPdf()

        val compartir = vm.uiState.value.compartir
        assertEquals(listOf("content://prueba/mi-tacografo-murcia-kyiv-2.pdf"), compartir?.uris)
        assertEquals("application/pdf", compartir?.tipo)
        assertEquals(
            "Murcia – Kyiv (2)",
            pdf.informes.single().viaje,
        )
        assertEquals(
            2,
            pdf.informes
                .single()
                .resumen.numJornadas,
        )

        vm.onCompartido()
        assertNull(vm.uiState.value.compartir)
    }

    @Test
    fun `cambiar de semana a bisemana, mes y fechas sin perder el ultimo dia`() {
        val vm = viewModel()
        vm.onAbrir(PeriodoExport.Semanas(lunes, 1))
        assertFalse(vm.uiState.value.puedeAvanzar)

        vm.onTipo(TipoPeriodo.BISEMANA)
        assertEquals(PeriodoExport.Semanas(lunes.minusWeeks(1), 2), vm.uiState.value.periodo)

        vm.onTipo(TipoPeriodo.MES)
        assertEquals(PeriodoExport.Mes(YearMonth.of(2026, 11)), vm.uiState.value.periodo)
        vm.onAnterior()
        assertEquals(PeriodoExport.Mes(YearMonth.of(2026, 10)), vm.uiState.value.periodo)
        assertTrue(vm.uiState.value.puedeAvanzar)

        vm.onTipo(TipoPeriodo.FECHAS)
        assertEquals(
            PeriodoExport.Fechas(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31)),
            vm.uiState.value.periodo,
        )
        // Si el «desde» pasa del «hasta», el «hasta» se mueve con él.
        vm.onDesde(LocalDate.of(2026, 11, 5))
        assertEquals(
            PeriodoExport.Fechas(LocalDate.of(2026, 11, 5), LocalDate.of(2026, 11, 5)),
            vm.uiState.value.periodo,
        )
        assertEquals("mi-tacografo-2026-11-05_2026-11-05.pdf", vm.nombreArchivo("pdf"))

        vm.onTipo(TipoPeriodo.VIAJE)
        assertEquals(PeriodoExport.DeViaje(7), vm.uiState.value.periodo)
    }

    @Test
    fun `los tres CSV se comparten juntos`() {
        val vm = viewModel()
        vm.onAbrir(PeriodoExport.Mes(YearMonth.of(2026, 11)))

        vm.onCompartirCsv()

        assertEquals(
            listOf(
                "content://prueba/jornadas-2026-11-01_2026-11-30.csv",
                "content://prueba/viajes-2026-11-01_2026-11-30.csv",
                "content://prueba/descansos-2026-11-01_2026-11-30.csv",
            ),
            vm.uiState.value.compartir
                ?.uris,
        )
        assertEquals(
            "text/csv",
            vm.uiState.value.compartir
                ?.tipo,
        )
        assertEquals("j3", String(archivos.compartidos.getValue("jornadas-2026-11-01_2026-11-30.csv")))
    }

    @Test
    fun `guardar el PDF y si falla se dice`() {
        val vm = viewModel()
        vm.onAbrir(PeriodoExport.Semanas(lunes, 1))
        vm.onGuardarPdf("content://descargas/informe.pdf")
        assertEquals(MensajeExportar.GUARDADO, vm.uiState.value.mensaje)
        assertEquals(3, archivos.guardados["content://descargas/informe.pdf"]?.size)

        val roto = viewModel(FakeArchivos(falla = true))
        roto.onAbrir(PeriodoExport.Semanas(lunes, 1))
        roto.onGuardarPdf("content://lleno")
        assertEquals(MensajeExportar.ERROR, roto.uiState.value.mensaje)
        assertFalse(roto.uiState.value.exportando)
    }
}
