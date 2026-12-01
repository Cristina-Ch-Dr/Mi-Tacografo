package com.cristinachdr.mitacografo.domain.model

import java.time.Duration
import java.time.Instant

/**
 * El tiempo entre dos jornadas es descanso (MT-46): el conductor no tiene que apuntarlo.
 *
 * Por cada hueco entre el fin de una jornada y el inicio de la siguiente en el que no hay ningún descanso
 * apuntado, añade uno calculado (id negativo, ver [Descanso.calculado]). Si el conductor apuntó algún
 * descanso en ese hueco, manda lo apuntado. Las pausas no cuentan: son de dentro de la jornada.
 *
 * El país del descanso calculado es donde acabó la jornada anterior (o, si no se apuntó, donde empezó la
 * siguiente): lo necesita la regla de los semanales reducidos fuera de casa.
 *
 * Antes de la primera jornada no se sabe nada, y después de la última aún no hay descanso terminado
 * (lo que lleva descansando lo da [descansoActual]).
 *
 * @return los descansos apuntados más los calculados, en orden cronológico.
 */
fun completarDescansos(
    jornadas: List<Jornada>,
    descansos: List<Descanso>,
): List<Descanso> {
    val apuntados = descansos.filter { it.tipo == TipoDescanso.DESCANSO }
    val calculados =
        jornadas
            .sortedBy { it.inicio }
            .zipWithNext()
            .mapIndexedNotNull { i, (anterior, siguiente) ->
                val desde = anterior.fin ?: return@mapIndexedNotNull null
                val hasta = siguiente.inicio
                if (hasta <= desde) return@mapIndexedNotNull null
                val hayApuntado = apuntados.any { it.inicio < hasta && (it.fin ?: hasta) > desde }
                if (hayApuntado) return@mapIndexedNotNull null
                Descanso(
                    id = -(i + 1).toLong(),
                    inicio = desde,
                    zonaInicio = anterior.zonaFin ?: anterior.zonaInicio,
                    fin = hasta,
                    zonaFin = siguiente.zonaInicio,
                    tipo = TipoDescanso.DESCANSO,
                    pais = anterior.paisFin ?: siguiente.paisInicio,
                    region = if (anterior.paisFin != null) anterior.regionFin else siguiente.regionInicio,
                )
            }
    return (descansos + calculados).sortedBy { it.inicio }
}

/** `true` si no lo apuntó el conductor: lo calculó la app con el hueco entre dos jornadas. */
val Descanso.calculado: Boolean get() = id < 0

/** Lo que descansó entre la jornada anterior y una jornada: el total y el descanso más largo, con su clase. */
data class DescansoPrevio(
    val total: Duration,
    val principal: DescansoClasificado,
)

/**
 * Lo que descansó antes de cada jornada (por id): los descansos, apuntados o calculados, entre el fin de la
 * jornada anterior y su inicio. Sin entrada para la primera (no se sabe qué hubo antes) ni si no hay ninguno.
 *
 * @param clasificados los descansos ya completados con [completarDescansos] y clasificados.
 */
fun descansoAntesDeCadaJornada(
    jornadas: List<Jornada>,
    clasificados: List<DescansoClasificado>,
): Map<Long, DescansoPrevio> =
    jornadas
        .sortedBy { it.inicio }
        .zipWithNext()
        .mapNotNull { (anterior, siguiente) ->
            val desde = anterior.fin ?: return@mapNotNull null
            val delHueco =
                clasificados.filter {
                    it.descanso.tipo == TipoDescanso.DESCANSO &&
                        it.descanso.fin != null &&
                        it.descanso.inicio >= desde &&
                        it.descanso.fin <= siguiente.inicio
                }
            val principal = delHueco.maxByOrNull { it.descanso.duracion!! } ?: return@mapNotNull null
            val total = delHueco.mapNotNull { it.descanso.duracion }.fold(Duration.ZERO, Duration::plus)
            siguiente.id to DescansoPrevio(total, principal)
        }.toMap()

/** Desde cuándo descansa, si no hay jornada en curso: el fin de la última. `null` si sigue trabajando o no hay ninguna. */
fun descansoActual(jornadas: List<Jornada>): Instant? = jornadas.maxByOrNull { it.inicio }?.fin

/** El id del descanso que lleva ahora mismo (ver [descansoSemanalEnCurso]). */
const val ID_DESCANSO_EN_CURSO = Long.MIN_VALUE

/** Lo mínimo de un semanal (reducido): desde aquí, lo que lleva descansando ya es un semanal. */
private val SEMANAL_MINIMO: Duration = Duration.ofHours(24)

/**
 * El descanso que lleva ahora mismo, si ya es un semanal (MT-62): sin jornada en curso, desde el fin de la última
 * hasta [ahora], si pasa de 24 h y no hay otro descanso apuntado en ese hueco.
 *
 * Sin esto, mientras descansa en casa la app no veía ningún semanal (el descanso aún no ha terminado) y decía que el
 * plazo del semanal ya había pasado. Se cuenta como si acabara [ahora]: en cuanto empiece la jornada siguiente,
 * será el descanso calculado entre las dos.
 */
fun descansoSemanalEnCurso(
    jornadas: List<Jornada>,
    descansos: List<Descanso>,
    ahora: Instant,
): Descanso? {
    if (jornadas.any { it.abierta }) return null
    val ultima = jornadas.filter { it.fin != null }.maxByOrNull { it.inicio } ?: return null
    val desde = ultima.fin ?: return null
    if (Duration.between(desde, ahora) < SEMANAL_MINIMO) return null
    val hayApuntado = descansos.any { it.tipo == TipoDescanso.DESCANSO && (it.fin ?: ahora) > desde }
    if (hayApuntado) return null
    val zona = ultima.zonaFin ?: ultima.zonaInicio
    return Descanso(
        id = ID_DESCANSO_EN_CURSO,
        inicio = desde,
        zonaInicio = zona,
        fin = ahora,
        zonaFin = zona,
        tipo = TipoDescanso.DESCANSO,
        pais = ultima.paisFin,
        region = ultima.regionFin,
    )
}

/** [descansos] más el semanal que lleva ahora mismo, si lo es (ver [descansoSemanalEnCurso]). */
fun conSemanalEnCurso(
    jornadas: List<Jornada>,
    descansos: List<Descanso>,
    ahora: Instant,
): List<Descanso> =
    descansoSemanalEnCurso(jornadas, descansos, ahora)
        ?.let { (descansos + it).sortedBy { d -> d.inicio } }
        ?: descansos
