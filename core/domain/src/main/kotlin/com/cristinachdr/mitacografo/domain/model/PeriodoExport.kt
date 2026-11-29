package com.cristinachdr.mitacografo.domain.model

import java.time.LocalDate
import java.time.YearMonth

/** Lo que se exporta a PDF o CSV (MT-33): el mismo periodo para los dos. */
sealed interface PeriodoExport {
    /** Una semana o una bisemana desde el lunes [desde]. */
    data class Semanas(
        val desde: LocalDate,
        val semanas: Int,
    ) : PeriodoExport

    data class Mes(
        val mes: YearMonth,
    ) : PeriodoExport

    /** Unas fechas cualesquiera, las dos incluidas. */
    data class Fechas(
        val desde: LocalDate,
        val hasta: LocalDate,
    ) : PeriodoExport

    /** Las jornadas de un viaje y los descansos entre ellas. */
    data class DeViaje(
        val viajeId: Long,
    ) : PeriodoExport
}
