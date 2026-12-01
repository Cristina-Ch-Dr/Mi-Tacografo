package com.cristinachdr.mitacografo.domain.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.math.BigDecimal

/** Lo que el dominio pone de su parte en MT-63 (comodidad en toda la app). */
class ComodidadTest {
    @Test
    fun `los paises rapidos son los recientes y luego los habituales, sin repetir y como mucho 6`() {
        val preferencias =
            PreferenciasPaises(
                recientes = listOf("FR", "ES", "FR"),
                habituales = setOf("ES", "PT", "DE", "IT", "BE", "NL"),
            )

        assertEquals(listOf("FR", "ES", "BE", "DE", "IT", "NL"), preferencias.rapidos)
        assertEquals(emptyList<String>(), PreferenciasPaises().rapidos)
    }

    @Test
    fun `el salario esta configurado en cuanto hay nomina o alguna tarifa`() {
        assertFalse(ConfigSalario().configurado)
        assertTrue(ConfigSalario(porKm = BigDecimal("0.045")).configurado)
        assertTrue(ConfigSalario(nomina = BigDecimal("1200")).configurado)
    }
}
