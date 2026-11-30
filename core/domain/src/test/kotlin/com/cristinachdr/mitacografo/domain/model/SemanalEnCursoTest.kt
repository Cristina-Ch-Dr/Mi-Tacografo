package com.cristinachdr.mitacografo.domain.model

import com.cristinachdr.mitacografo.domain.fake.FakeDescansoRepository
import com.cristinachdr.mitacografo.domain.fake.FakeJornadaRepository
import com.cristinachdr.mitacografo.domain.fake.FakeSettingsRepository
import com.cristinachdr.mitacografo.domain.rules.ReglaId
import com.cristinachdr.mitacografo.domain.usecase.ObtenerInformeReglas
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/** El descanso que lleva ahora mismo, en casa, ya cuenta como semanal (MT-62). Datos inventados. */
class SemanalEnCursoTest {
    private val madrid = ZoneId.of("Europe/Madrid")

    private fun hora(
        dia: Int,
        h: Int,
    ): Instant = LocalDateTime.of(2026, 11, dia, h, 0).atZone(madrid).toInstant()

    private fun jornada(
        id: Long,
        dia: Int,
        fin: Instant? = hora(dia, 16),
    ) = Jornada(
        id = id,
        inicio = hora(dia, 6),
        zonaInicio = madrid,
        kmInicio = 0,
        fin = fin,
        zonaFin = fin?.let { madrid },
        kmFin = fin?.let { 500 },
        conduccionTacografo = fin?.let { Duration.ofHours(8) },
        paisFin = "ES",
    )

    @Test
    fun `desde 24 h sin jornada es un semanal que acaba ahora`() {
        val jornadas = listOf(jornada(1, 2), jornada(2, 3))

        assertNull(descansoSemanalEnCurso(jornadas, emptyList(), hora(4, 15)))
        val enCurso = descansoSemanalEnCurso(jornadas, emptyList(), hora(4, 17))
        assertNotNull(enCurso)
        assertEquals(hora(3, 16), enCurso!!.inicio)
        assertEquals(hora(4, 17), enCurso.fin)
        assertEquals("ES", enCurso.pais)
    }

    @Test
    fun `con jornada en curso o con un descanso apuntado no`() {
        assertNull(descansoSemanalEnCurso(listOf(jornada(1, 2), jornada(2, 3, fin = null)), emptyList(), hora(5, 6)))
        val apuntado =
            Descanso(id = 7, inicio = hora(3, 16), zonaInicio = madrid, fin = null, tipo = TipoDescanso.DESCANSO)
        assertNull(descansoSemanalEnCurso(listOf(jornada(1, 2)), listOf(apuntado), hora(5, 6)))
    }

    @Test
    fun `el informe cuenta el semanal en curso y no se inventa su deuda`() =
        runTest {
            // Trabaja del lunes 2 al viernes 6 y descansa desde el viernes a las 16:00. Sábado 7 a las 22:00: 30 h (sería reducido).
            val jornadas = (2..6).map { jornada(it.toLong(), it) }
            val repo = FakeJornadaRepository(jornadas)
            val reloj = Clock.fixed(hora(7, 22), madrid)

            val informe =
                ObtenerInformeReglas(
                    repo,
                    FakeDescansoRepository(),
                    FakeSettingsRepository(),
                    reloj,
                )().first()

            val semana = informe.semanas.single { it.lunes == LocalDateTime.of(2026, 11, 2, 0, 0).toLocalDate() }
            val reducidos = semana.resultados.single { it.regla == ReglaId.REDUCIDOS_ENTRE_SEMANALES }
            assertEquals(0, reducidos.detalle.cuenta)
            assertTrue(informe.deudas.isEmpty())
        }
}
