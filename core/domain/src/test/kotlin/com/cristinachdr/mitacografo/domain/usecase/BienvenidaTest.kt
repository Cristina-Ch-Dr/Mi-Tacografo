package com.cristinachdr.mitacografo.domain.usecase

import com.cristinachdr.mitacografo.domain.fake.FakeJornadaRepository
import com.cristinachdr.mitacografo.domain.fake.FakeSettingsRepository
import com.cristinachdr.mitacografo.domain.model.Jornada
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.ZoneId

/** La bienvenida del primer arranque (MT-36). Datos inventados. */
class BienvenidaTest {
    private val jornada =
        Jornada(
            id = 1,
            inicio = Instant.parse("2026-11-02T05:00:00Z"),
            zonaInicio = ZoneId.of("Europe/Madrid"),
            kmInicio = 0,
        )

    @Test
    fun `sale en un movil nuevo y no vuelve a salir al terminarla`() =
        runTest {
            val settings = FakeSettingsRepository()
            val obtener = ObtenerBienvenida(settings, FakeJornadaRepository())

            assertTrue(obtener().first())
            TerminarBienvenida(settings)()
            assertFalse(obtener().first())
        }

    @Test
    fun `quien ya tiene jornadas no la ve aunque nunca la haya visto`() =
        runTest {
            val obtener = ObtenerBienvenida(FakeSettingsRepository(), FakeJornadaRepository(listOf(jornada)))

            assertFalse(obtener().first())
        }
}
