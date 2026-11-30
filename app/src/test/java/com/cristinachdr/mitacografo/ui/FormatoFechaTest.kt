package com.cristinachdr.mitacografo.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.util.Locale

/** Las fechas de este año, sin el año (MT-63): "2 nov" y no "2 nov 2026". */
class FormatoFechaTest {
    private val espanol = FormatoFecha(Locale.forLanguageTag("es"), anoActual = 2026)
    private val ucraniano = FormatoFecha(Locale.forLanguageTag("uk"), anoActual = 2026)

    @Test
    fun `de este ano sin el ano y de otro con el ano`() {
        val estaSemana = LocalDate.of(2026, 11, 2).format(espanol)
        val haceUnAno = LocalDate.of(2025, 11, 2).format(espanol)

        assertFalse(estaSemana, estaSemana.contains("2026"))
        assertTrue(estaSemana, estaSemana.startsWith("2 nov"))
        assertTrue(haceUnAno, haceUnAno.contains("2025"))
        assertEquals(false, LocalDate.of(2026, 11, 2).format(ucraniano).contains("2026"))
    }
}
