package com.cristinachdr.mitacografo.domain.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** El formato de los CSV (MT-33): que Excel en español los abra bien. Datos inventados. */
class CsvTest {
    private companion object {
        val BOM = Char(0xFEFF).toString()
    }

    private val madrid = ZoneId.of("Europe/Madrid")
    private val kyiv = ZoneId.of("Europe/Kyiv")

    private fun hora(
        dia: Int,
        h: Int,
        m: Int = 0,
    ) = LocalDateTime.of(2026, 11, dia, h, m).atZone(madrid).toInstant()

    private val textos = TextosCsv(columna = { it.name.lowercase() }, clase = { it.name })

    private val viaje = Viaje(id = 7, nombre = "Murcia; Kyiv", inicio = hora(2, 5), zonaInicio = madrid)
    private val jornada =
        Jornada(
            id = 1,
            inicio = hora(2, 6, 15),
            zonaInicio = madrid,
            kmInicio = 120_000,
            paisInicio = "ES",
            regionInicio = "MU",
            ciudadInicio = "Murcia",
            fin = hora(2, 17, 45),
            zonaFin = kyiv,
            kmFin = 120_650,
            paisFin = "FR",
            ciudadFin = "Perpiñán",
            conduccionTacografo = Duration.ofMinutes(9 * 60 + 20),
            viajeId = 7,
            observaciones = "Carga \"urgente\"\nsegunda línea",
        )

    private fun resumen() =
        resumirDias(
            listOf(jornada),
            listOf(
                Descanso(
                    id = 1,
                    inicio = hora(2, 10),
                    zonaInicio = madrid,
                    fin = hora(2, 10, 45),
                    tipo = TipoDescanso.PAUSA,
                ),
            ),
            LocalDate.of(2026, 11, 2),
            LocalDate.of(2026, 11, 2),
        )

    @Test
    fun `jornadas con BOM, punto y coma, coma decimal y CRLF`() {
        val csv = archivosCsv(resumen(), listOf(viaje), textos).jornadas

        assertTrue(csv.startsWith(BOM))
        val lineas = csv.removePrefix(BOM).split("\r\n")
        assertEquals(
            "fecha;hora_inicio;fecha_fin;hora_fin;duracion_h;km_inicio;km_fin;km;conduccion_h;lugar_inicio;" +
                "ciudad_inicio;lugar_fin;ciudad_fin;viaje;observaciones",
            lineas[0],
        )
        // El fin se apunta en la zona donde terminó (Kyiv, una hora más).
        assertEquals(
            "02/11/2026;06:15;02/11/2026;18:45;11,50;120000;120650;650;9,33;ES (MU);Murcia;FR;Perpiñán;" +
                "\"Murcia; Kyiv\";\"Carga \"\"urgente\"\"\nsegunda línea\"",
            // El salto de línea de dentro de la celda es «\n» solo: no corta la fila.
            lineas[1],
        )
        assertTrue(csv.endsWith("\r\n"))
    }

    @Test
    fun `descansos y viajes`() {
        val archivos = archivosCsv(resumen(), listOf(viaje), textos)

        val descansos = archivos.descansos.removePrefix(BOM).split("\r\n")
        assertEquals("02/11/2026;10:00;02/11/2026;10:45;0,75;PAUSA;;;", descansos[1])

        val viajes = archivos.viajes.removePrefix(BOM).split("\r\n")
        assertEquals("nombre;fecha;fecha_fin;jornadas;km;conduccion_h;paises;observaciones", viajes[0])
        assertEquals("\"Murcia; Kyiv\";02/11/2026;;1;650;9,33;ES → FR;", viajes[1])
    }

    @Test
    fun `horas decimales redondeadas a la centesima`() {
        assertEquals("0,00", horasDecimales(Duration.ZERO))
        assertEquals("9,50", horasDecimales(Duration.ofMinutes(570)))
        assertEquals("0,02", horasDecimales(Duration.ofMinutes(1)))
        assertEquals("56,00", horasDecimales(Duration.ofHours(56)))
    }
}
