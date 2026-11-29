package com.cristinachdr.mitacografo.domain.rules

import com.cristinachdr.mitacografo.domain.model.ResumenPeriodo
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/**
 * Una regla de las que se miran jornada a jornada (conducción diaria, pausa, descanso diario), sumada para la
 * semana del PDF: cuántas jornadas cumplen, cuáles se pasan y cuántas no se pueden comprobar.
 */
data class ReglaEnJornadas(
    val regla: ReglaId,
    val cumplen: Int,
    /** El día de cada jornada que se pasa, para decir cuál. */
    val excedidas: List<LocalDate>,
    val noVerificadas: Int,
    /** El motivo de la primera que no se puede comprobar (suele ser el mismo para todas). */
    val motivo: MotivoNoVerificado? = null,
)

/** Las reglas de una semana del periodo, para el PDF (MT-33B). */
data class ReglasSemanaInforme(
    val lunes: LocalDate,
    val conduccion: Intervalo,
    /** Las reglas de la semana (56 h, 90 h, ampliaciones, semanales…). */
    val resultados: List<Resultado>,
    /** Las de cada jornada, sumadas. Solo las jornadas del periodo (en un viaje, las suyas). */
    val porJornada: List<ReglaEnJornadas>,
)

/** Lo que va en la parte de reglas del PDF: las semanas que toca el periodo y sus deudas. */
data class ReglasPeriodo(
    val semanas: List<ReglasSemanaInforme>,
    val deudas: List<Deuda>,
)

/**
 * Saca del informe del motor lo que toca al periodo del [resumen] (espec. T25):
 * - las semanas legales que se solapan con él, de la más antigua a la más nueva (las reglas de semana son de la
 *   semana entera, aunque el periodo empiece a mitad);
 * - de cada una, las reglas de jornada sumadas, contando solo las jornadas del periodo;
 * - las deudas de los semanales reducidos de esas semanas.
 */
fun reglasDelPeriodo(
    informe: InformeReglas,
    resumen: ResumenPeriodo,
): ReglasPeriodo {
    val primerLunes = resumen.desde.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val ultimoLunes = resumen.hasta.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val ids = resumen.jornadas.map { it.id }.toSet()
    val semanas =
        informe.semanas
            .filter { !it.lunes.isBefore(primerLunes) && !it.lunes.isAfter(ultimoLunes) }
            .sortedBy { it.lunes }
            .map { semana ->
                val jornadas = semana.jornadas.filter { it.jornada.id in ids }
                ReglasSemanaInforme(
                    lunes = semana.lunes,
                    conduccion = semana.conduccion,
                    resultados = semana.resultados,
                    porJornada = sumarPorRegla(jornadas),
                )
            }
    val lunes = semanas.map { it.lunes }.toSet()
    return ReglasPeriodo(semanas, informe.deudas.filter { it.semana in lunes })
}

private fun sumarPorRegla(jornadas: List<InformeJornada>): List<ReglaEnJornadas> =
    jornadas
        .flatMap { j -> j.resultados.map { j to it } }
        .groupBy { (_, resultado) -> resultado.regla }
        .map { (regla, lista) ->
            ReglaEnJornadas(
                regla = regla,
                cumplen = lista.count { it.second is Resultado.Cumple },
                excedidas =
                    lista
                        .filter { it.second is Resultado.Excedido }
                        .map { (j, _) ->
                            j.jornada.inicio
                                .atZone(j.jornada.zonaInicio)
                                .toLocalDate()
                        },
                noVerificadas = lista.count { it.second is Resultado.NoVerificado },
                motivo = lista.firstNotNullOfOrNull { (it.second as? Resultado.NoVerificado)?.motivo },
            )
        }.sortedBy { it.regla.ordinal }
