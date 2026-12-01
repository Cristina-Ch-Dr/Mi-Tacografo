package com.cristinachdr.mitacografo.domain.model

import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

/** Km de un día del periodo (0 si no se trabajó). */
data class KmDia(
    val dia: LocalDate,
    val km: Int,
)

/**
 * Resumen de una semana legal (lunes a domingo), una bisemana o cualquier periodo de días (un mes, un viaje, unas
 * fechas: MT-33): lo que se suma en la libreta.
 *
 * Solo cuenta lo que **empieza** dentro del periodo. No dice si se cumplen las reglas:
 * eso lo añadirá el motor del reglamento (E4) encima de este resumen.
 *
 * @param jornadas y [descansos] en orden cronológico.
 */
data class ResumenPeriodo(
    val desde: LocalDate,
    val semanas: Int,
    val jornadas: List<Jornada>,
    val descansos: List<DescansoClasificado>,
    val kmPorDia: List<KmDia>,
    /** Cada semana por separado (en una bisemana, dos). En un periodo que no empieza en lunes, recortadas. */
    val porSemana: List<ResumenPeriodo> = emptyList(),
    /** El último día (incluido). */
    val hasta: LocalDate = desde.plusWeeks(semanas.toLong()).minusDays(1),
) {
    val numJornadas: Int get() = jornadas.size

    /** Km de las jornadas terminadas. */
    val km: Int get() = jornadas.sumOf { it.kmRecorridos ?: 0 }

    /** Tiempo entre inicio y fin de las jornadas terminadas. */
    val tiempoJornadas: Duration get() = jornadas.mapNotNull { it.duracion }.fold(Duration.ZERO, Duration::plus)

    /** Conducción según el tacógrafo (solo la apuntada). */
    val conduccion: Duration get() = jornadas.mapNotNull { it.conduccionTacografo }.fold(Duration.ZERO, Duration::plus)

    /** `false` si a alguna jornada terminada le falta la conducción: entonces [conduccion] se queda corta. */
    val conduccionCompleta: Boolean get() = jornadas.filterNot { it.abierta }.all { it.conduccionTacografo != null }

    /** Tiempo de descanso diario y semanal (apuntado o calculado entre jornadas); las pausas no cuentan. */
    val tiempoDescanso: Duration
        get() =
            descansos
                .filter { it.descanso.tipo == TipoDescanso.DESCANSO }
                .mapNotNull { it.descanso.duracion }
                .fold(Duration.ZERO, Duration::plus)

    /** Lo que falta hasta 45 h en los semanales reducidos del periodo (habrá que compensarlo). */
    val deudaSemanal: Duration get() = descansos.map { it.deuda }.fold(Duration.ZERO, Duration::plus)

    fun cuantos(clase: ClaseDescanso): Int = descansos.count { it.clase == clase }
}

/**
 * Construye el resumen de [semanas] semanas desde el lunes [desde].
 *
 * Los descansos se clasifican con **todos** los que hay (un fraccionado depende del anterior)
 * y después se quedan los del periodo. El día de cada registro se mira en [zonaReferencia]
 * (la de Ajustes) o, si no hay, en la zona donde empezó, como en el historial.
 */
fun resumirPeriodo(
    jornadas: List<Jornada>,
    descansos: List<Descanso>,
    desde: LocalDate,
    semanas: Int,
    zonaReferencia: ZoneId? = null,
): ResumenPeriodo {
    require(semanas >= 1) { "Al menos una semana" }
    return resumirDias(jornadas, descansos, desde, desde.plusWeeks(semanas.toLong()).minusDays(1), zonaReferencia)
}

/**
 * Resumen de los días de [desde] a [hasta] (los dos incluidos): un mes o unas fechas cualesquiera (MT-33).
 *
 * Con [viajeId] solo cuentan las jornadas de ese viaje, y los descansos que caen entre su primera y su última
 * jornada: así el PDF y el CSV de un viaje no traen lo de otros días.
 */
fun resumirDias(
    jornadas: List<Jornada>,
    descansos: List<Descanso>,
    desde: LocalDate,
    hasta: LocalDate,
    zonaReferencia: ZoneId? = null,
    viajeId: Long? = null,
): ResumenPeriodo {
    require(!hasta.isBefore(desde)) { "El periodo acaba antes de empezar" }
    val clasificados = clasificarDescansos(descansos)
    val ordenadas = jornadas.sortedBy { it.inicio }.filter { viajeId == null || it.viajeId == viajeId }
    val delViaje =
        if (viajeId == null) {
            clasificados
        } else {
            val primera = ordenadas.firstOrNull()?.inicio
            // El descanso que empieza al acabar la última jornada ya es de después del viaje. Con la última jornada
            // en curso, cuenta todo lo que empieza después de su inicio.
            val ultima = ordenadas.lastOrNull()?.let { it.fin ?: Instant.MAX }
            clasificados.filter { c ->
                primera != null && ultima != null && !c.descanso.inicio.isBefore(primera) &&
                    c.descanso.inicio.isBefore(ultima)
            }
        }
    val lunesPrimero = desde.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val lunesUltimo = hasta.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val semanas = (ChronoUnit.WEEKS.between(lunesPrimero, lunesUltimo) + 1).toInt()
    val porSemana =
        (0 until semanas).map { i ->
            val lunes = lunesPrimero.plusWeeks(i.toLong())
            val inicio = maxOf(lunes, desde)
            val fin = minOf(lunes.plusDays(DIAS_SEMANA - 1L), hasta)
            resumir(ordenadas, delViaje, inicio, fin, zonaReferencia, semanas = 1, porSemana = emptyList())
        }
    return resumir(ordenadas, delViaje, desde, hasta, zonaReferencia, semanas, porSemana)
}

private fun resumir(
    jornadas: List<Jornada>,
    clasificados: List<DescansoClasificado>,
    desde: LocalDate,
    hasta: LocalDate,
    zonaReferencia: ZoneId?,
    semanas: Int,
    porSemana: List<ResumenPeriodo>,
): ResumenPeriodo {
    fun dentro(dia: LocalDate) = !dia.isBefore(desde) && !dia.isAfter(hasta)

    val delPeriodo = jornadas.filter { dentro(it.dia(zonaReferencia)) }
    val descansos =
        clasificados.filter {
            dentro(
                it.descanso.inicio
                    .atZone(zonaReferencia ?: it.descanso.zonaInicio)
                    .toLocalDate(),
            )
        }
    val dias = ChronoUnit.DAYS.between(desde, hasta) + 1
    val kmPorDia =
        (0 until dias).map { i ->
            val dia = desde.plusDays(i)
            KmDia(dia, delPeriodo.filter { it.dia(zonaReferencia) == dia }.sumOf { it.kmRecorridos ?: 0 })
        }
    return ResumenPeriodo(desde, semanas, delPeriodo, descansos, kmPorDia, porSemana, hasta)
}

private const val DIAS_SEMANA = 7

private fun Jornada.dia(zonaReferencia: ZoneId?): LocalDate = inicio.atZone(zonaReferencia ?: zonaInicio).toLocalDate()
