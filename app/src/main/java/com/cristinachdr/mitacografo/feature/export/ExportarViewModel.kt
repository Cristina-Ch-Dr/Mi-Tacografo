package com.cristinachdr.mitacografo.feature.export

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cristinachdr.mitacografo.domain.model.PeriodoExport
import com.cristinachdr.mitacografo.domain.model.Viaje
import com.cristinachdr.mitacografo.domain.usecase.PrepararInforme
import com.cristinachdr.mitacografo.platform.ArchivosInforme
import com.cristinachdr.mitacografo.platform.GeneradorCsv
import com.cristinachdr.mitacografo.platform.GeneradorPdf
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject

/** Los botones de periodo del diálogo «Exportar». */
enum class TipoPeriodo { SEMANA, BISEMANA, MES, VIAJE, FECHAS }

enum class MensajeExportar { GUARDADO, ERROR, SIN_VIAJES }

/** Archivos listos para el menú de compartir de Android: uno (PDF) o varios (los tres CSV). */
data class ParaCompartir(
    val uris: List<String>,
    val tipo: String,
)

data class ExportarUiState(
    val abierto: Boolean = false,
    val periodo: PeriodoExport? = null,
    val viajes: List<Viaje> = emptyList(),
    val hoy: LocalDate = LocalDate.MIN,
    val exportando: Boolean = false,
    val compartir: ParaCompartir? = null,
    val mensaje: MensajeExportar? = null,
) {
    val tipo: TipoPeriodo
        get() =
            when (val p = periodo) {
                is PeriodoExport.Semanas -> if (p.semanas == 1) TipoPeriodo.SEMANA else TipoPeriodo.BISEMANA
                is PeriodoExport.Mes -> TipoPeriodo.MES
                is PeriodoExport.DeViaje -> TipoPeriodo.VIAJE
                is PeriodoExport.Fechas, null -> TipoPeriodo.FECHAS
            }

    /** Los días que se ven en el diálogo. `null` para un viaje (se enseña su nombre). */
    val dias: Pair<LocalDate, LocalDate>?
        get() =
            when (val p = periodo) {
                is PeriodoExport.Semanas -> p.desde to p.desde.plusWeeks(p.semanas.toLong()).minusDays(1)
                is PeriodoExport.Mes -> p.mes.atDay(1) to p.mes.atEndOfMonth()
                is PeriodoExport.Fechas -> p.desde to p.hasta
                is PeriodoExport.DeViaje, null -> null
            }

    val viaje: Viaje? get() = (periodo as? PeriodoExport.DeViaje)?.let { p -> viajes.find { it.id == p.viajeId } }

    /** No se puede pasar del periodo de hoy. */
    val puedeAvanzar: Boolean get() = dias?.let { it.second < hoy } ?: false
}

/**
 * «Exportar» (MT-33): elegir el periodo (semana, bisemana, mes, viaje o fechas) y sacar el PDF o los CSV.
 *
 * Se abre desde Resumen (con el periodo que se ve) y desde un viaje (con ese viaje): así el PDF de un viaje se
 * manda por WhatsApp en cuatro toques («Exportar», «Compartir PDF», WhatsApp y el chat).
 */
@HiltViewModel
class ExportarViewModel
    @Inject
    constructor(
        private val prepararInforme: PrepararInforme,
        private val generadorPdf: GeneradorPdf,
        private val generadorCsv: GeneradorCsv,
        private val archivos: ArchivosInforme,
        private val clock: Clock,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(ExportarUiState())
        val uiState: StateFlow<ExportarUiState> = _uiState.asStateFlow()

        fun onAbrir(periodo: PeriodoExport) {
            _uiState.update {
                it.copy(abierto = true, periodo = periodo, hoy = LocalDate.now(clock), mensaje = null)
            }
            viewModelScope.launch {
                val viajes = prepararInforme.viajes().sortedByDescending { it.inicio }
                _uiState.update { it.copy(viajes = viajes) }
            }
        }

        fun onCerrar() = _uiState.update { it.copy(abierto = false, mensaje = null) }

        /** Cambiar de tipo de periodo sin perder dónde estaba: se queda con el último día que se veía. */
        fun onTipo(tipo: TipoPeriodo) {
            val estado = _uiState.value
            if (tipo == estado.tipo) return
            val ultimo = estado.dias?.second?.let { minOf(it, estado.hoy) } ?: estado.hoy
            val lunes = ultimo.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val nuevo =
                when (tipo) {
                    TipoPeriodo.SEMANA -> {
                        PeriodoExport.Semanas(lunes, 1)
                    }

                    TipoPeriodo.BISEMANA -> {
                        PeriodoExport.Semanas(lunes.minusWeeks(1), 2)
                    }

                    TipoPeriodo.MES -> {
                        PeriodoExport.Mes(YearMonth.from(ultimo))
                    }

                    TipoPeriodo.FECHAS -> {
                        val (desde, hasta) = estado.dias ?: (ultimo.minusDays(DIAS_FECHAS_POR_DEFECTO) to ultimo)
                        PeriodoExport.Fechas(desde, hasta)
                    }

                    TipoPeriodo.VIAJE -> {
                        val viaje = estado.viajes.firstOrNull()
                        if (viaje == null) {
                            _uiState.update { it.copy(mensaje = MensajeExportar.SIN_VIAJES) }
                            return
                        }
                        PeriodoExport.DeViaje(viaje.id)
                    }
                }
            _uiState.update { it.copy(periodo = nuevo, mensaje = null) }
        }

        fun onAnterior() = mover(-1)

        fun onSiguiente() {
            if (_uiState.value.puedeAvanzar) mover(1)
        }

        private fun mover(paso: Long) =
            _uiState.update {
                val nuevo =
                    when (val p = it.periodo) {
                        is PeriodoExport.Semanas -> p.copy(desde = p.desde.plusWeeks(paso))
                        is PeriodoExport.Mes -> p.copy(mes = p.mes.plusMonths(paso))
                        else -> p
                    }
                it.copy(periodo = nuevo, mensaje = null)
            }

        fun onViaje(id: Long) = _uiState.update { it.copy(periodo = PeriodoExport.DeViaje(id), mensaje = null) }

        /** Fechas libres: si el «desde» pasa del «hasta», el otro se mueve con él. */
        fun onDesde(dia: LocalDate) =
            _uiState.update {
                val hasta = (it.periodo as? PeriodoExport.Fechas)?.hasta ?: dia
                it.copy(periodo = PeriodoExport.Fechas(dia, maxOf(dia, hasta)), mensaje = null)
            }

        fun onHasta(dia: LocalDate) =
            _uiState.update {
                val desde = (it.periodo as? PeriodoExport.Fechas)?.desde ?: dia
                it.copy(periodo = PeriodoExport.Fechas(minOf(desde, dia), dia), mensaje = null)
            }

        /** «mi-tacografo-2026-11-02_2026-11-08» o «mi-tacografo-murcia-kyiv». */
        fun nombreArchivo(extension: String): String {
            val estado = _uiState.value
            val parte =
                estado.viaje
                    ?.nombre
                    ?.let(::paraNombreDeArchivo)
                    ?.ifEmpty { null }
                    ?: estado.dias?.let { (desde, hasta) -> "${desde}_$hasta" }
            return listOfNotNull("mi-tacografo", parte).joinToString("-") + ".$extension"
        }

        fun onCompartirPdf() =
            exportar { periodo ->
                val pdf = generadorPdf.generar(prepararInforme(periodo))
                val uri = archivos.paraCompartirVarios(mapOf(nombreArchivo("pdf") to pdf)).single()
                _uiState.update { it.copy(compartir = ParaCompartir(listOf(uri), TIPO_PDF)) }
                null
            }

        fun onGuardarPdf(destino: String) =
            exportar { periodo ->
                archivos.guardar(destino, generadorPdf.generar(prepararInforme(periodo)))
                MensajeExportar.GUARDADO
            }

        /** Los tres CSV a la vez (jornadas, viajes y descansos). */
        fun onCompartirCsv() =
            exportar { periodo ->
                val csv = generadorCsv.generar(prepararInforme(periodo), prepararInforme.viajes())
                val sufijo = nombreArchivo("csv").removePrefix("mi-tacografo")
                val uris =
                    archivos.paraCompartirVarios(
                        mapOf(
                            "jornadas$sufijo" to csv.jornadas.toByteArray(Charsets.UTF_8),
                            "viajes$sufijo" to csv.viajes.toByteArray(Charsets.UTF_8),
                            "descansos$sufijo" to csv.descansos.toByteArray(Charsets.UTF_8),
                        ),
                    )
                _uiState.update { it.copy(compartir = ParaCompartir(uris, TIPO_CSV)) }
                null
            }

        fun onCompartido() = _uiState.update { it.copy(compartir = null) }

        private fun exportar(accion: suspend (PeriodoExport) -> MensajeExportar?) {
            val periodo = _uiState.value.periodo ?: return
            if (_uiState.value.exportando) return
            _uiState.update { it.copy(exportando = true, mensaje = null) }
            viewModelScope.launch {
                val mensaje =
                    try {
                        accion(periodo)
                    } catch (_: IOException) {
                        MensajeExportar.ERROR
                    } catch (_: IllegalStateException) {
                        // PdfDocument o FileProvider mal configurados: mejor un mensaje que cerrar la app.
                        MensajeExportar.ERROR
                    }
                _uiState.update { it.copy(exportando = false, mensaje = mensaje) }
            }
        }

        private companion object {
            const val TIPO_PDF = "application/pdf"
            const val TIPO_CSV = "text/csv"
            const val DIAS_FECHAS_POR_DEFECTO = 6L
        }
    }

/** «Murcia – Kyiv (2)» → «murcia-kyiv-2»: sin espacios ni signos raros, que algunas apps no los aceptan. */
internal fun paraNombreDeArchivo(nombre: String): String =
    java.text.Normalizer
        .normalize(nombre.lowercase(), java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .replace(Regex("[^\\p{L}\\p{N}]+"), "-")
        .trim('-')
        .take(MAX_NOMBRE)

private const val MAX_NOMBRE = 40
