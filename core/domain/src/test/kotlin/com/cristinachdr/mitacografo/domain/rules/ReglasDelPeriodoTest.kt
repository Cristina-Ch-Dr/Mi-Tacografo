package com.cristinachdr.mitacografo.domain.rules

import com.cristinachdr.mitacografo.domain.fake.FakeDescansoRepository
import com.cristinachdr.mitacografo.domain.fake.FakeJornadaRepository
import com.cristinachdr.mitacografo.domain.fake.FakeSettingsRepository
import com.cristinachdr.mitacografo.domain.model.Jornada
import com.cristinachdr.mitacografo.domain.model.completarDescansos
import com.cristinachdr.mitacografo.domain.model.resumirDias
import com.cristinachdr.mitacografo.domain.usecase.ObtenerInformeReglas
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** T25: las reglas que van en el PDF de un periodo (MT-33B). Datos inventados. */
class ReglasDelPeriodoTest {
    private val madrid = ZoneId.of("Europe/Madrid")
    private val reloj = Clock.fixed(LocalDateTime.of(2026, 11, 29, 20, 0).atZone(madrid).toInstant(), madrid)

    private fun jornada(
        id: Long,
        dia: Int,
        conduccion: Duration?,
        viaje: Long? = null,
    ) = Jornada(
        id = id,
        inicio = LocalDateTime.of(2026, 11, dia, 6, 0).atZone(madrid).toInstant(),
        zonaInicio = madrid,
        kmInicio = 0,
        fin = LocalDateTime.of(2026, 11, dia, 18, 0).atZone(madrid).toInstant(),
        zonaFin = madrid,
        kmFin = 600,
        conduccionTacografo = conduccion,
        viajeId = viaje,
    )

    /** Semana del 9: martes 10 h 30 (se pasa), miércoles sin conducción apuntada. Semana del 16: jueves 8 h. */
    private val jornadas =
        listOf(
            jornada(1, 9, Duration.ofHours(8)),
            jornada(2, 10, Duration.ofMinutes(630), viaje = 7),
            jornada(3, 11, null, viaje = 7),
            jornada(4, 19, Duration.ofHours(8)),
        )

    private suspend fun reglas(
        desde: LocalDate,
        hasta: LocalDate,
        viajeId: Long? = null,
    ): ReglasPeriodo {
        val repo = FakeJornadaRepository(jornadas)
        val descansos = FakeDescansoRepository()
        val informe = ObtenerInformeReglas(repo, descansos, FakeSettingsRepository(), reloj)().first()
        val resumen = resumirDias(jornadas, completarDescansos(jornadas, emptyList()), desde, hasta, viajeId = viajeId)
        return reglasDelPeriodo(informe, resumen)
    }

    @Test
    fun `las semanas que toca el periodo, de la mas antigua a la mas nueva`() =
        runTest {
            // Del miércoles 11 al jueves 19: toca la semana del 9 y la del 16, enteras.
            val periodo = reglas(LocalDate.of(2026, 11, 11), LocalDate.of(2026, 11, 19))

            assertEquals(
                listOf(LocalDate.of(2026, 11, 9), LocalDate.of(2026, 11, 16)),
                periodo.semanas.map { it.lunes },
            )
            val semana = periodo.semanas.first()
            assertTrue(semana.resultados.any { it.regla == ReglaId.CONDUCCION_SEMANAL })
            // Las reglas de jornada solo cuentan las jornadas del periodo: la del 11, no las del 9 y el 10.
            val diaria = semana.porJornada.single { it.regla == ReglaId.CONDUCCION_DIARIA }
            assertEquals(0, diaria.cumplen)
            assertEquals(emptyList<LocalDate>(), diaria.excedidas)
            assertEquals(1, diaria.noVerificadas)
            assertEquals(MotivoNoVerificado.SIN_CONDUCCION_TACOGRAFO, diaria.motivo)
        }

    @Test
    fun `en un viaje, la jornada que se pasa sale con su dia`() =
        runTest {
            val periodo = reglas(LocalDate.of(2026, 11, 10), LocalDate.of(2026, 11, 11), viajeId = 7)

            val diaria =
                periodo.semanas
                    .single()
                    .porJornada
                    .single { it.regla == ReglaId.CONDUCCION_DIARIA }
            assertEquals(listOf(LocalDate.of(2026, 11, 10)), diaria.excedidas)
            assertEquals(1, diaria.noVerificadas)
            // Ordenadas como en el reglamento: conducción diaria, pausa, descanso diario.
            assertEquals(
                periodo.semanas
                    .single()
                    .porJornada
                    .map { it.regla.ordinal }
                    .sorted(),
                periodo.semanas
                    .single()
                    .porJornada
                    .map { it.regla.ordinal },
            )
        }

    @Test
    fun `sin semanas con jornadas no hay reglas`() =
        runTest {
            val periodo = reglas(LocalDate.of(2026, 11, 23), LocalDate.of(2026, 11, 29))

            assertTrue(periodo.semanas.isEmpty())
            assertTrue(periodo.deudas.isEmpty())
        }
}
