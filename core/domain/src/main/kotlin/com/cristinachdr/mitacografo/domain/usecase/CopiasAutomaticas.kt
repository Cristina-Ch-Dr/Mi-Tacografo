package com.cristinachdr.mitacografo.domain.usecase

import com.cristinachdr.mitacografo.domain.model.CopiaGuardada
import com.cristinachdr.mitacografo.domain.model.CopiaInvalidaException
import com.cristinachdr.mitacografo.domain.model.EstadoCopias
import com.cristinachdr.mitacografo.domain.model.copiaFrenada
import com.cristinachdr.mitacografo.domain.model.diaDeCopiaAutomatica
import com.cristinachdr.mitacografo.domain.model.nombreCopiaAutomatica
import com.cristinachdr.mitacografo.domain.port.BackupPort
import com.cristinachdr.mitacografo.domain.port.CarpetaCopias
import com.cristinachdr.mitacografo.domain.port.SettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

enum class ResultadoCopiaAutomatica {
    HECHA,

    /** No hay carpeta elegida. */
    APAGADA,

    /** Aún no hay ninguna jornada: no se copia nada. */
    SIN_JORNADAS,

    /** Freno de seguridad: muchas menos jornadas que en la última copia. */
    FRENADA,

    /** No se pudo escribir (se borró la carpeta, se quitó el permiso…). */
    NO_SE_PUDO,
}

/**
 * Caso de uso: la copia automática de hoy en la carpeta elegida (MT-61).
 *
 * Hay una por día: si ya se hizo hoy, se sobrescribe con lo último. Después se borran las de hace más de 14 días.
 * Si ahora hay menos de la mitad de jornadas que en la última copia, no se copia ([copiaFrenada]) salvo que el
 * conductor lo pida con [forzar].
 */
class HacerCopiaAutomatica
    @Inject
    constructor(
        private val exportar: ExportarCopia,
        private val backup: BackupPort,
        private val carpetas: CarpetaCopias,
        private val settings: SettingsRepository,
        private val clock: Clock,
    ) {
        suspend operator fun invoke(forzar: Boolean = false): ResultadoCopiaAutomatica =
            // Al salir de la app y desde Ajustes a la vez: que no se escriba el mismo archivo dos veces a la vez.
            cerrojo.withLock { copiar(forzar) }

        private suspend fun copiar(forzar: Boolean): ResultadoCopiaAutomatica {
            val estado = settings.observar().first().copias
            val carpeta = estado.carpeta ?: return ResultadoCopiaAutomatica.APAGADA
            val copia = exportar.preparar()
            val jornadas = copia.jornadas.size
            if (jornadas == 0) return ResultadoCopiaAutomatica.SIN_JORNADAS
            if (!forzar && copiaFrenada(jornadas, estado.jornadasUltima)) {
                settings.actualizar { it.copy(copias = it.copias.copy(frenada = true)) }
                return ResultadoCopiaAutomatica.FRENADA
            }
            val hoy = LocalDate.now(clock)
            try {
                carpetas.escribir(carpeta, nombreCopiaAutomatica(hoy), backup.codificar(copia))
            } catch (_: IOException) {
                return ResultadoCopiaAutomatica.NO_SE_PUDO
            }
            borrarViejas(carpeta, hoy)
            val ahora = clock.instant()
            settings.actualizar {
                it.copy(
                    copias =
                        it.copias.copy(
                            ultimaAutomatica = ahora,
                            jornadasUltima = jornadas,
                            ultimaCopia = ahora,
                            frenada = false,
                        ),
                )
            }
            return ResultadoCopiaAutomatica.HECHA
        }

        /** Las de hoy y los 13 días de antes se quedan; las demás se borran. Si falla, ya se hará la próxima vez. */
        private suspend fun borrarViejas(
            carpeta: String,
            hoy: LocalDate,
        ) {
            val primerDia = hoy.minusDays(EstadoCopias.DIAS_GUARDADAS - 1)
            try {
                carpetas
                    .listar(carpeta)
                    .filter { nombre -> diaDeCopiaAutomatica(nombre)?.isBefore(primerDia) == true }
                    .forEach { carpetas.borrar(carpeta, it) }
            } catch (_: IOException) {
                // Sin borrar no se pierde nada: solo ocupan sitio.
            }
        }

        private companion object {
            val cerrojo = Mutex()
        }
    }

/** Caso de uso: las copias automáticas de la carpeta, de la más nueva a la más vieja, con cuántas jornadas tiene cada una. */
class ListarCopiasAutomaticas
    @Inject
    constructor(
        private val backup: BackupPort,
        private val carpetas: CarpetaCopias,
        private val settings: SettingsRepository,
    ) {
        suspend operator fun invoke(): List<CopiaGuardada> {
            val carpeta =
                settings
                    .observar()
                    .first()
                    .copias.carpeta ?: return emptyList()
            val nombres =
                try {
                    carpetas.listar(carpeta)
                } catch (_: IOException) {
                    return emptyList()
                }
            return nombres
                .mapNotNull { nombre ->
                    val dia = diaDeCopiaAutomatica(nombre) ?: return@mapNotNull null
                    CopiaGuardada(nombre, dia, jornadas(carpeta, nombre))
                }.sortedByDescending { it.dia }
        }

        private suspend fun jornadas(
            carpeta: String,
            nombre: String,
        ): Int? =
            try {
                backup.decodificar(carpetas.leer(carpeta, nombre)).jornadas.size
            } catch (_: IOException) {
                null
            } catch (_: CopiaInvalidaException) {
                null
            }
    }
