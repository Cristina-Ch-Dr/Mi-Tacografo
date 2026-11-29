package com.cristinachdr.mitacografo.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cristinachdr.mitacografo.domain.model.CopiaGuardada
import com.cristinachdr.mitacografo.domain.model.CopiaSeguridad
import com.cristinachdr.mitacografo.domain.model.ErrorCopia
import com.cristinachdr.mitacografo.domain.model.EstadoCopias
import com.cristinachdr.mitacografo.domain.port.CarpetaCopias
import com.cristinachdr.mitacografo.domain.port.JornadaRepository
import com.cristinachdr.mitacografo.domain.port.SettingsRepository
import com.cristinachdr.mitacografo.domain.usecase.ExportarCopia
import com.cristinachdr.mitacografo.domain.usecase.HacerCopiaAutomatica
import com.cristinachdr.mitacografo.domain.usecase.LeerCopia
import com.cristinachdr.mitacografo.domain.usecase.ListarCopiasAutomaticas
import com.cristinachdr.mitacografo.domain.usecase.RestaurarCopia
import com.cristinachdr.mitacografo.domain.usecase.ResultadoCopiaAutomatica
import com.cristinachdr.mitacografo.domain.usecase.ResultadoLectura
import com.cristinachdr.mitacografo.platform.ArchivosCopia
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

/** Lo que se le dice al conductor después de guardar o restaurar. */
sealed interface MensajeCopia {
    data object Guardada : MensajeCopia

    data object Restaurada : MensajeCopia

    data object NoSePudoGuardar : MensajeCopia

    data object NoSePudoLeer : MensajeCopia

    data class NoValida(
        val error: ErrorCopia,
    ) : MensajeCopia

    /** La copia automática se hizo al pulsar «Copiar ahora» (MT-61). */
    data object AutomaticaHecha : MensajeCopia

    /** No se pudo escribir en la carpeta: hay que elegirla otra vez. */
    data object CarpetaSinAcceso : MensajeCopia

    /** Aún no hay jornadas que copiar. */
    data object NadaQueCopiar : MensajeCopia

    /** La carpeta no tiene ninguna copia automática todavía. */
    data object SinCopiasAutomaticas : MensajeCopia

    /** «Copiar como texto»: ya está en el portapapeles, para pegarla en Telegram, notas o correo. */
    data object TextoCopiado : MensajeCopia
}

data class CopiaUiState(
    val trabajando: Boolean = false,
    /** Copia leída que espera a que el conductor confirme («¿Restaurar esta copia?»). */
    val porRestaurar: CopiaSeguridad? = null,
    /** Jornadas que hay ahora en el móvil y que se borrarán al restaurar. */
    val jornadasActuales: Int = 0,
    val mensaje: MensajeCopia? = null,
    /** La copia automática (MT-61). */
    val automatica: EstadoCopias = EstadoCopias(),
    /** El nombre de la carpeta para enseñarlo: «Documents/Copias». */
    val nombreCarpeta: String? = null,
    /** Lista de copias automáticas para elegir cuál restaurar. `null` = el diálogo está cerrado. */
    val copiasGuardadas: List<CopiaGuardada>? = null,
    /** El texto de la copia, listo para ponerlo en el portapapeles. */
    val textoParaCopiar: String? = null,
)

/**
 * Copia de seguridad en Ajustes: guardar todo en un archivo, como texto o cada día en una carpeta, y restaurarlo.
 *
 * Restaurar va en dos pasos: primero se lee el archivo y se enseña el resumen; solo si el
 * conductor confirma se reemplazan los datos. Así un archivo equivocado no borra nada.
 */
@HiltViewModel
class CopiaViewModel
    @Inject
    constructor(
        private val exportarCopia: ExportarCopia,
        private val leerCopia: LeerCopia,
        private val restaurarCopia: RestaurarCopia,
        private val hacerCopiaAutomatica: HacerCopiaAutomatica,
        private val listarCopias: ListarCopiasAutomaticas,
        private val repository: JornadaRepository,
        private val settings: SettingsRepository,
        private val archivos: ArchivosCopia,
        private val carpetas: CarpetaCopias,
        private val clock: Clock,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(CopiaUiState())
        val uiState: StateFlow<CopiaUiState> = _uiState.asStateFlow()

        init {
            viewModelScope.launch {
                settings.observar().collect { ajustes ->
                    val copias = ajustes.copias
                    _uiState.update {
                        it.copy(automatica = copias, nombreCarpeta = copias.carpeta?.let(carpetas::nombre))
                    }
                }
            }
        }

        /** Nombre que se propone al guardar, con la fecha: "mi-tacografo-2026-11-05.json". */
        fun nombreArchivo(): String = "mi-tacografo-${LocalDate.now(clock)}.json"

        /** Se llama con el archivo que eligió el conductor en la pantalla de Android. */
        fun onGuardarEn(destino: String) =
            trabajar {
                val mensaje =
                    try {
                        archivos.escribir(destino, exportarCopia())
                        apuntarCopiaHecha()
                        MensajeCopia.Guardada
                    } catch (_: IOException) {
                        MensajeCopia.NoSePudoGuardar
                    }
                _uiState.update { it.copy(mensaje = mensaje) }
            }

        fun onAbrir(origen: String) =
            trabajar {
                val texto =
                    try {
                        archivos.leer(origen)
                    } catch (_: IOException) {
                        _uiState.update { it.copy(mensaje = MensajeCopia.NoSePudoLeer) }
                        return@trabajar
                    }
                prepararRestaurar(texto)
            }

        /** La carpeta que eligió para la copia automática: se guarda el permiso y se hace la primera copia. */
        fun onCarpetaElegida(carpeta: String) =
            trabajar {
                val anterior = _uiState.value.automatica.carpeta
                try {
                    carpetas.conservarAcceso(carpeta)
                } catch (_: SecurityException) {
                    _uiState.update { it.copy(mensaje = MensajeCopia.CarpetaSinAcceso) }
                    return@trabajar
                }
                if (anterior != null && anterior != carpeta) carpetas.soltarAcceso(anterior)
                settings.actualizar { it.copy(copias = it.copias.copy(carpeta = carpeta, frenada = false)) }
                copiarAhora(forzar = false)
            }

        fun onApagarAutomatica() =
            trabajar {
                _uiState.value.automatica.carpeta
                    ?.let(carpetas::soltarAcceso)
                settings.actualizar { it.copy(copias = it.copias.copy(carpeta = null, frenada = false)) }
            }

        /** «Copiar ahora»; con [forzar], también si el freno de seguridad la había parado («Copiar igualmente»). */
        fun onCopiarAhora(forzar: Boolean = false) = trabajar { copiarAhora(forzar) }

        fun onVerCopiasAutomaticas() =
            trabajar {
                val lista = listarCopias()
                _uiState.update {
                    if (lista.isEmpty()) {
                        it.copy(mensaje = MensajeCopia.SinCopiasAutomaticas)
                    } else {
                        it.copy(copiasGuardadas = lista)
                    }
                }
            }

        fun onCerrarCopiasAutomaticas() = _uiState.update { it.copy(copiasGuardadas = null) }

        fun onElegirCopiaAutomatica(copia: CopiaGuardada) {
            val carpeta = _uiState.value.automatica.carpeta ?: return
            _uiState.update { it.copy(copiasGuardadas = null) }
            trabajar {
                val texto =
                    try {
                        carpetas.leer(carpeta, copia.nombre)
                    } catch (_: IOException) {
                        _uiState.update { it.copy(mensaje = MensajeCopia.NoSePudoLeer) }
                        return@trabajar
                    }
                prepararRestaurar(texto)
            }
        }

        /** «Copiar como texto»: se prepara el texto y la pantalla lo pone en el portapapeles. */
        fun onCopiarTexto() =
            trabajar {
                val texto = exportarCopia()
                _uiState.update { it.copy(textoParaCopiar = texto) }
            }

        /** La pantalla ya lo puso en el portapapeles. */
        fun onTextoCopiado() {
            _uiState.update { it.copy(textoParaCopiar = null, mensaje = MensajeCopia.TextoCopiado) }
            viewModelScope.launch { apuntarCopiaHecha() }
        }

        /** «Restaurar desde texto»: lo que había en el portapapeles (puede no haber nada o ser otra cosa). */
        fun onRestaurarTexto(texto: String?) =
            trabajar {
                if (texto.isNullOrBlank()) {
                    _uiState.update { it.copy(mensaje = MensajeCopia.NoValida(ErrorCopia.NO_ES_UNA_COPIA)) }
                } else {
                    prepararRestaurar(texto.trim())
                }
            }

        fun onConfirmarRestaurar() {
            val copia = _uiState.value.porRestaurar ?: return
            _uiState.update { it.copy(porRestaurar = null) }
            trabajar {
                restaurarCopia(copia)
                _uiState.update { it.copy(mensaje = MensajeCopia.Restaurada) }
            }
        }

        fun onCancelarRestaurar() = _uiState.update { it.copy(porRestaurar = null) }

        private suspend fun prepararRestaurar(texto: String) {
            when (val resultado = leerCopia(texto)) {
                is ResultadoLectura.Ok -> {
                    val actuales = repository.observarTodas().first().size
                    _uiState.update {
                        it.copy(porRestaurar = resultado.copia, jornadasActuales = actuales, mensaje = null)
                    }
                }

                is ResultadoLectura.Invalida -> {
                    _uiState.update { it.copy(mensaje = MensajeCopia.NoValida(resultado.error)) }
                }
            }
        }

        private suspend fun copiarAhora(forzar: Boolean) {
            val mensaje =
                when (hacerCopiaAutomatica(forzar)) {
                    ResultadoCopiaAutomatica.HECHA -> MensajeCopia.AutomaticaHecha

                    ResultadoCopiaAutomatica.SIN_JORNADAS -> MensajeCopia.NadaQueCopiar

                    ResultadoCopiaAutomatica.NO_SE_PUDO -> MensajeCopia.CarpetaSinAcceso

                    // El aviso del freno sale aparte, con «Copiar igualmente».
                    ResultadoCopiaAutomatica.FRENADA, ResultadoCopiaAutomatica.APAGADA -> null
                }
            _uiState.update { it.copy(mensaje = mensaje) }
        }

        private suspend fun apuntarCopiaHecha() {
            val ahora = clock.instant()
            settings.actualizar { it.copy(copias = it.copias.copy(ultimaCopia = ahora)) }
        }

        private fun trabajar(accion: suspend () -> Unit) {
            if (_uiState.value.trabajando) return
            _uiState.update { it.copy(trabajando = true, mensaje = null) }
            viewModelScope.launch {
                try {
                    accion()
                } finally {
                    _uiState.update { it.copy(trabajando = false) }
                }
            }
        }
    }
