package com.cristinachdr.mitacografo.feature.welcome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cristinachdr.mitacografo.domain.model.PreferenciasPaises
import com.cristinachdr.mitacografo.domain.port.SettingsRepository
import com.cristinachdr.mitacografo.domain.usecase.CambiarAjustes
import com.cristinachdr.mitacografo.domain.usecase.ObtenerBienvenida
import com.cristinachdr.mitacografo.domain.usecase.TerminarBienvenida
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Los países que se eligen en la bienvenida. */
data class PaisesBienvenida(
    val empresa: String = "",
    val residencia: String = "",
    val preferencias: PreferenciasPaises = PreferenciasPaises(),
)

/**
 * El primer arranque (MT-36). [mostrar] es `null` mientras se lee (la pantalla de carga sigue), `true` en un
 * móvil nuevo y `false` en cuanto se termina o si ya hay datos.
 */
@HiltViewModel
class BienvenidaViewModel
    @Inject
    constructor(
        obtenerBienvenida: ObtenerBienvenida,
        settings: SettingsRepository,
        private val cambiarAjustes: CambiarAjustes,
        private val terminarBienvenida: TerminarBienvenida,
    ) : ViewModel() {
        val mostrar: StateFlow<Boolean?> =
            obtenerBienvenida().stateIn(viewModelScope, SharingStarted.Eagerly, null)

        val paises: StateFlow<PaisesBienvenida> =
            settings
                .observar()
                .map { PaisesBienvenida(it.paisEmpresa.orEmpty(), it.paisResidencia.orEmpty()) }
                .stateIn(viewModelScope, SharingStarted.Eagerly, PaisesBienvenida())

        fun onPaisEmpresa(codigo: String) {
            viewModelScope.launch { cambiarAjustes { it.copy(paisEmpresa = codigo.ifBlank { null }) } }
        }

        fun onPaisResidencia(codigo: String) {
            viewModelScope.launch { cambiarAjustes { it.copy(paisResidencia = codigo.ifBlank { null }) } }
        }

        fun onTerminar() {
            viewModelScope.launch { terminarBienvenida() }
        }
    }
