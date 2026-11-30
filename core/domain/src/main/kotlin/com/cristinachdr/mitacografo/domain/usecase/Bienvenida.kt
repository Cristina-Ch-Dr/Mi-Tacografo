package com.cristinachdr.mitacografo.domain.usecase

import com.cristinachdr.mitacografo.domain.port.JornadaRepository
import com.cristinachdr.mitacografo.domain.port.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import javax.inject.Inject

/**
 * Caso de uso: si hay que enseñar la bienvenida del primer arranque (MT-36): aviso legal, permisos y países.
 *
 * Solo en un móvil nuevo: si ya hay jornadas (quien actualiza desde una versión anterior, o tras restaurar una
 * copia), no sale aunque no se haya visto nunca.
 */
class ObtenerBienvenida
    @Inject
    constructor(
        private val settings: SettingsRepository,
        private val jornadas: JornadaRepository,
    ) {
        operator fun invoke(): Flow<Boolean> =
            combine(settings.observar(), jornadas.observarTodas()) { ajustes, todas ->
                !ajustes.bienvenidaVista && todas.isEmpty()
            }.distinctUntilChanged()
    }

/** Caso de uso: la bienvenida ya se ha visto y no vuelve a salir (MT-36). */
class TerminarBienvenida
    @Inject
    constructor(
        private val settings: SettingsRepository,
    ) {
        suspend operator fun invoke() = settings.actualizar { it.copy(bienvenidaVista = true) }
    }
