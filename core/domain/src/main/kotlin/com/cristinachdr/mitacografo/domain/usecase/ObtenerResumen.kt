package com.cristinachdr.mitacografo.domain.usecase

import com.cristinachdr.mitacografo.domain.model.Jornada
import com.cristinachdr.mitacografo.domain.model.PeriodoExport
import com.cristinachdr.mitacografo.domain.model.ResumenPeriodo
import com.cristinachdr.mitacografo.domain.model.Viaje
import com.cristinachdr.mitacografo.domain.model.completarDescansos
import com.cristinachdr.mitacografo.domain.model.resumirDias
import com.cristinachdr.mitacografo.domain.model.resumirPeriodo
import com.cristinachdr.mitacografo.domain.port.DescansoRepository
import com.cristinachdr.mitacografo.domain.port.JornadaRepository
import com.cristinachdr.mitacografo.domain.port.SettingsRepository
import com.cristinachdr.mitacografo.domain.port.ViajeRepository
import com.cristinachdr.mitacografo.domain.rules.ReglasPeriodo
import com.cristinachdr.mitacografo.domain.rules.reglasDelPeriodo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject

/** Caso de uso: el resumen de una semana o bisemana. Se actualiza solo al guardar jornadas o descansos. */
class ObtenerResumen
    @Inject
    constructor(
        private val jornadas: JornadaRepository,
        private val descansos: DescansoRepository,
        private val settings: SettingsRepository,
        private val clock: Clock,
    ) {
        operator fun invoke(
            desde: LocalDate,
            semanas: Int,
        ): Flow<ResumenPeriodo> =
            combine(jornadas.observarTodas(), descansos.observarTodos(), settings.observar()) { j, d, ajustes ->
                resumirPeriodo(j, completarDescansos(j, d), desde, semanas, ajustes.zonaReferencia)
            }

        /** El lunes de la semana de hoy (en la zona de referencia, o la del móvil). */
        suspend fun lunesActual(): LocalDate {
            val zona = settings.observar().first().zonaReferencia ?: clock.zone
            return LocalDate.now(clock.withZone(zona)).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        }
    }

/**
 * Lo que va en el PDF: el resumen del periodo, el nombre del conductor (opcional, de Ajustes)
 * y cuándo se generó. El dominio no sabe de idiomas ni de PDF: eso lo hace el adaptador de la app.
 */
data class Informe(
    val resumen: ResumenPeriodo,
    val conductor: String?,
    val generado: Instant,
    /** Zona en la que se muestra la fecha de generación. */
    val zona: ZoneId,
    /** El nombre del viaje, si es el informe de un viaje (MT-33). */
    val viaje: String? = null,
    /** Las reglas de las semanas del periodo y sus deudas (MT-33B). `null` = el PDF va sin reglas. */
    val reglas: ReglasPeriodo? = null,
)

/**
 * Caso de uso: preparar lo que se exporta de un periodo (MT-33): el informe para el PDF y los CSV.
 *
 * El periodo de un viaje va del día de su primera jornada al de la última; si aún no tiene jornadas, de su salida
 * a su vuelta (o hoy, si sigue en curso).
 */
class PrepararInforme
    @Inject
    constructor(
        private val jornadas: JornadaRepository,
        private val descansos: DescansoRepository,
        private val viajes: ViajeRepository,
        private val settings: SettingsRepository,
        private val obtenerInformeReglas: ObtenerInformeReglas,
        private val clock: Clock,
    ) {
        /** El informe de [semanas] semanas desde el lunes [desde] (lo que se ve en Resumen). */
        suspend operator fun invoke(
            desde: LocalDate,
            semanas: Int,
        ): Informe = invoke(PeriodoExport.Semanas(desde, semanas))

        suspend operator fun invoke(periodo: PeriodoExport): Informe {
            val ajustes = settings.observar().first()
            val zona = ajustes.zonaReferencia
            val todas = jornadas.observarTodas().first()
            val todosDescansos = completarDescansos(todas, descansos.obtenerTodos())
            val resumen =
                when (periodo) {
                    is PeriodoExport.Semanas -> {
                        resumirPeriodo(todas, todosDescansos, periodo.desde, periodo.semanas, zona)
                    }

                    is PeriodoExport.Mes -> {
                        resumirDias(todas, todosDescansos, periodo.mes.atDay(1), periodo.mes.atEndOfMonth(), zona)
                    }

                    is PeriodoExport.Fechas -> {
                        resumirDias(todas, todosDescansos, periodo.desde, periodo.hasta, zona)
                    }

                    is PeriodoExport.DeViaje -> {
                        val (desde, hasta) = diasDelViaje(periodo.viajeId, todas, zona)
                        resumirDias(todas, todosDescansos, desde, hasta, zona, periodo.viajeId)
                    }
                }
            return Informe(
                resumen = resumen,
                conductor = ajustes.nombreConductor,
                generado = clock.instant(),
                zona = clock.zone,
                viaje = (periodo as? PeriodoExport.DeViaje)?.let { viaje(it.viajeId)?.nombre },
                reglas = reglasDelPeriodo(obtenerInformeReglas().first(), resumen),
            )
        }

        /** Los viajes, para el CSV de viajes y para elegir uno en «Exportar». */
        suspend fun viajes(): List<Viaje> = viajes.obtenerTodos()

        private suspend fun viaje(id: Long): Viaje? = viajes.obtenerTodos().find { it.id == id }

        private suspend fun diasDelViaje(
            id: Long,
            todas: List<Jornada>,
            zona: ZoneId?,
        ): Pair<LocalDate, LocalDate> {
            val suyas = todas.filter { it.viajeId == id }
            if (suyas.isNotEmpty()) {
                val dias = suyas.map { it.inicio.atZone(zona ?: it.zonaInicio).toLocalDate() }
                return dias.min() to dias.max()
            }
            val hoy = LocalDate.now(clock)
            val viaje = viaje(id) ?: return hoy to hoy
            val salida = viaje.inicio.atZone(viaje.zonaInicio).toLocalDate()
            val vuelta = viaje.fin?.atZone(viaje.zonaFin ?: viaje.zonaInicio)?.toLocalDate() ?: hoy
            return salida to maxOf(salida, vuelta)
        }
    }
