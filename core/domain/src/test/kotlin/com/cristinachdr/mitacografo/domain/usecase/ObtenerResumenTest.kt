package com.cristinachdr.mitacografo.domain.usecase

import com.cristinachdr.mitacografo.domain.fake.FakeDescansoRepository
import com.cristinachdr.mitacografo.domain.fake.FakeJornadaRepository
import com.cristinachdr.mitacografo.domain.fake.FakeSettingsRepository
import com.cristinachdr.mitacografo.domain.fake.FakeViajeRepository
import com.cristinachdr.mitacografo.domain.model.Ajustes
import com.cristinachdr.mitacografo.domain.model.Descanso
import com.cristinachdr.mitacografo.domain.model.Jornada
import com.cristinachdr.mitacografo.domain.model.PeriodoExport
import com.cristinachdr.mitacografo.domain.model.TipoDescanso
import com.cristinachdr.mitacografo.domain.model.Viaje
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId

class ObtenerResumenTest {
    private val madrid = ZoneId.of("Europe/Madrid")

    /** "Ahora": jueves 5/11/2026 a las 20:00. */
    private val reloj = Clock.fixed(LocalDateTime.of(2026, 11, 5, 20, 0).atZone(madrid).toInstant(), madrid)

    private val martes =
        Jornada(
            id = 1,
            inicio = LocalDateTime.of(2026, 11, 3, 6, 0).atZone(madrid).toInstant(),
            zonaInicio = madrid,
            kmInicio = 1_000,
            fin = LocalDateTime.of(2026, 11, 3, 17, 0).atZone(madrid).toInstant(),
            zonaFin = madrid,
            kmFin = 1_600,
        )

    private val settings = FakeSettingsRepository(Ajustes(nombreConductor = "Conductor de prueba"))

    private fun obtener(repo: FakeJornadaRepository = FakeJornadaRepository(listOf(martes))) =
        ObtenerResumen(repo, FakeDescansoRepository(), settings, reloj)

    private fun hora(
        dia: Int,
        h: Int,
        mes: Int = 11,
    ) = LocalDateTime.of(2026, mes, dia, h, 0).atZone(madrid).toInstant()

    private fun jornada(
        id: Long,
        dia: Int,
        viaje: Long? = null,
        mes: Int = 11,
    ) = Jornada(
        id = id,
        inicio = hora(dia, 6, mes),
        zonaInicio = madrid,
        kmInicio = 0,
        fin = hora(dia, 17, mes),
        zonaFin = madrid,
        kmFin = 100,
        viajeId = viaje,
    )

    /** Un viaje del 10 al 12 de noviembre, con un día suelto antes y otro después, y una pausa en medio. */
    private val conViaje = listOf(jornada(1, 9), jornada(2, 10, viaje = 7), jornada(3, 12, viaje = 7), jornada(4, 13))
    private val pausa =
        Descanso(id = 1, inicio = hora(10, 10), zonaInicio = madrid, fin = hora(10, 11), tipo = TipoDescanso.PAUSA)

    private fun preparar(
        repo: FakeJornadaRepository = FakeJornadaRepository(listOf(martes)),
        descansos: FakeDescansoRepository = FakeDescansoRepository(),
    ) = PrepararInforme(
        repo,
        descansos,
        FakeViajeRepository(listOf(Viaje(id = 7, nombre = "Murcia – Kyiv", inicio = hora(10, 5), zonaInicio = madrid))),
        settings,
        ObtenerInformeReglas(repo, descansos, settings, reloj),
        reloj,
    )

    @Test
    fun `el informe de un viaje solo trae sus jornadas y los descansos entre ellas`() =
        runTest {
            val informe =
                preparar(
                    FakeJornadaRepository(conViaje),
                    FakeDescansoRepository(listOf(pausa)),
                )(PeriodoExport.DeViaje(7))

            assertEquals("Murcia – Kyiv", informe.viaje)
            assertEquals(LocalDate.of(2026, 11, 10), informe.resumen.desde)
            assertEquals(LocalDate.of(2026, 11, 12), informe.resumen.hasta)
            assertEquals(listOf(2L, 3L), informe.resumen.jornadas.map { it.id })
            // La pausa del día 10 y el descanso entre las jornadas 2 y 3; no el de la 1 a la 2 ni el de la 3 a la 4.
            assertEquals(2, informe.resumen.descansos.size)
            assertEquals(200, informe.resumen.km)
        }

    @Test
    fun `un mes va del dia 1 al ultimo, con sus semanas recortadas`() =
        runTest {
            val repo = FakeJornadaRepository(conViaje + jornada(5, 30, mes = 10) + jornada(6, 1, mes = 12))

            val resumen = preparar(repo)(PeriodoExport.Mes(YearMonth.of(2026, 11))).resumen

            assertEquals(LocalDate.of(2026, 11, 1), resumen.desde)
            assertEquals(LocalDate.of(2026, 11, 30), resumen.hasta)
            assertEquals(4, resumen.numJornadas)
            assertEquals(30, resumen.kmPorDia.size)
            // El 1 de noviembre es domingo: la primera «semana» es solo ese día. Del 1 al 30 hay 6 semanas.
            assertEquals(6, resumen.porSemana.size)
            assertEquals(LocalDate.of(2026, 11, 1), resumen.porSemana.first().desde)
            assertEquals(LocalDate.of(2026, 11, 1), resumen.porSemana.first().hasta)
            assertEquals(LocalDate.of(2026, 11, 30), resumen.porSemana.last().hasta)
        }

    @Test
    fun `fechas libres, las dos incluidas`() =
        runTest {
            val resumen =
                preparar(FakeJornadaRepository(conViaje))(
                    PeriodoExport.Fechas(LocalDate.of(2026, 11, 12), LocalDate.of(2026, 11, 13)),
                ).resumen

            assertEquals(listOf(3L, 4L), resumen.jornadas.map { it.id })
            assertEquals(null, informeViaje())
        }

    private suspend fun informeViaje() =
        preparar()(PeriodoExport.Fechas(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 1))).viaje

    @Test
    fun `la semana actual empieza el lunes`() =
        runTest {
            assertEquals(LocalDate.of(2026, 11, 2), obtener().lunesActual())
        }

    @Test
    fun `el resumen de la semana suma sus jornadas`() =
        runTest {
            val resumen = obtener()(LocalDate.of(2026, 11, 2), 1).first()
            assertEquals(600, resumen.km)
        }

    @Test
    fun `el informe lleva el nombre del conductor y la hora de generacion`() =
        runTest {
            val informe = preparar()(LocalDate.of(2026, 11, 2), 2)

            assertEquals("Conductor de prueba", informe.conductor)
            assertEquals(reloj.instant(), informe.generado)
            assertEquals(LocalDate.of(2026, 11, 15), informe.resumen.hasta)
        }
}
