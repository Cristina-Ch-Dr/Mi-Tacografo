package com.cristinachdr.mitacografo.feature.stats

import com.cristinachdr.mitacografo.MainDispatcherRule
import com.cristinachdr.mitacografo.domain.fake.FakeDescansoRepository
import com.cristinachdr.mitacografo.domain.fake.FakeJornadaRepository
import com.cristinachdr.mitacografo.domain.fake.FakeSettingsRepository
import com.cristinachdr.mitacografo.domain.model.Jornada
import com.cristinachdr.mitacografo.domain.usecase.ObtenerResumen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class ResumenViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val madrid = ZoneId.of("Europe/Madrid")

    /** "Ahora": jueves 12/11/2026. La semana actual empieza el lunes 9. */
    private val reloj = Clock.fixed(LocalDateTime.of(2026, 11, 12, 20, 0).atZone(madrid).toInstant(), madrid)
    private val lunes = LocalDate.of(2026, 11, 9)

    private fun jornada(
        id: Long,
        dia: Int,
        km: Int,
    ) = Jornada(
        id = id,
        inicio = LocalDateTime.of(2026, 11, dia, 6, 0).atZone(madrid).toInstant(),
        zonaInicio = madrid,
        kmInicio = 0,
        fin = LocalDateTime.of(2026, 11, dia, 17, 0).atZone(madrid).toInstant(),
        zonaFin = madrid,
        kmFin = km,
    )

    private fun viewModel(): ResumenViewModel {
        val jornadas = FakeJornadaRepository(listOf(jornada(1, 3, 400), jornada(2, 10, 500)))
        val settings = FakeSettingsRepository()
        val obtener = ObtenerResumen(jornadas, FakeDescansoRepository(), settings, reloj)
        return ResumenViewModel(obtener)
    }

    @Test
    fun `empieza en la semana de hoy y no deja pasar al futuro`() {
        val estado = viewModel().uiState.value

        assertEquals(Periodo(lunes, 1), estado.periodo)
        assertEquals(500, estado.resumen?.km)
        assertFalse(estado.puedeAvanzar)
    }

    @Test
    fun `con dos semanas se ve esta y la anterior`() {
        val vm = viewModel()
        vm.onSemanas(2)

        assertEquals(Periodo(lunes.minusWeeks(1), 2), vm.uiState.value.periodo)
        assertEquals(
            900,
            vm.uiState.value.resumen
                ?.km,
        )
    }

    @Test
    fun `ir a la semana anterior y volver`() {
        val vm = viewModel()
        vm.onAnterior()
        assertEquals(
            400,
            vm.uiState.value.resumen
                ?.km,
        )
        assertTrue(vm.uiState.value.puedeAvanzar)

        vm.onSiguiente()
        assertEquals(
            lunes,
            vm.uiState.value.periodo
                ?.desde,
        )
    }
}
