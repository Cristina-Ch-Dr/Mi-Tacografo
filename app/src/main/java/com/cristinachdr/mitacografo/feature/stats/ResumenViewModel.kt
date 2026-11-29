package com.cristinachdr.mitacografo.feature.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cristinachdr.mitacografo.domain.model.ResumenPeriodo
import com.cristinachdr.mitacografo.domain.usecase.ObtenerResumen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

/** Qué periodo se ve: una semana o dos seguidas (la bisemana de los límites de 90 h). */
data class Periodo(
    /** Lunes de la primera semana. */
    val desde: LocalDate,
    val semanas: Int,
)

data class ResumenUiState(
    val periodo: Periodo? = null,
    /** Lunes de la semana de hoy: no se puede ir más allá. */
    val lunesActual: LocalDate? = null,
    val resumen: ResumenPeriodo? = null,
) {
    val puedeAvanzar: Boolean
        get() {
            val periodo = periodo ?: return false
            val actual = lunesActual ?: return false
            return periodo.desde.plusWeeks(periodo.semanas.toLong() - 1) < actual
        }
}

/**
 * Pantalla Resumen (MT-32): la semana o la bisemana con sus totales. «Exportar» (PDF y CSV) es el diálogo de MT-33.
 *
 * La bisemana son la semana elegida y la anterior: las que cuentan juntas para las 90 h de conducción.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ResumenViewModel
    @Inject
    constructor(
        private val obtenerResumen: ObtenerResumen,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(ResumenUiState())
        val uiState: StateFlow<ResumenUiState> = _uiState.asStateFlow()

        private val periodo = MutableStateFlow<Periodo?>(null)

        init {
            viewModelScope.launch {
                val lunes = obtenerResumen.lunesActual()
                _uiState.update { it.copy(lunesActual = lunes) }
                periodo.value = Periodo(lunes, 1)
            }
            viewModelScope.launch {
                periodo
                    .filterNotNull()
                    .flatMapLatest { p ->
                        _uiState.update { it.copy(periodo = p) }
                        obtenerResumen(p.desde, p.semanas)
                    }.collect { resumen -> _uiState.update { it.copy(resumen = resumen) } }
            }
        }

        /** Cambia entre una semana y dos. Con dos, la última sigue siendo la que se estaba viendo. */
        fun onSemanas(semanas: Int) =
            periodo.update { p ->
                if (p == null || p.semanas == semanas) return@update p
                val ultima = p.desde.plusWeeks(p.semanas.toLong() - 1)
                Periodo(ultima.minusWeeks(semanas.toLong() - 1), semanas)
            }

        fun onAnterior() = periodo.update { it?.copy(desde = it.desde.minusWeeks(1)) }

        fun onSiguiente() {
            if (_uiState.value.puedeAvanzar) periodo.update { it?.copy(desde = it.desde.plusWeeks(1)) }
        }
    }
