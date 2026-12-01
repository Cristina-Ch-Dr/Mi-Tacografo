package com.cristinachdr.mitacografo.domain.model

import java.time.Duration
import java.time.Instant
import java.time.ZoneId

/**
 * Preferencias del conductor.
 *
 * El idioma no está aquí: es del móvil y lo gestiona Android con el idioma por app (MT-34, `IdiomaApp`), que se
 * cambia en Ajustes → «Idioma de la app» (y en Android 13+ también en Ajustes del sistema → Apps → Mi Tacógrafo).
 */
data class Ajustes(
    val avisos: List<AvisoConfig> = AvisoConfig.POR_DEFECTO,
    /** País de la empresa (ISO alfa-2). Lo necesitan las reglas de transporte internacional. */
    val paisEmpresa: String? = null,
    /** País de residencia del conductor (ISO alfa-2). */
    val paisResidencia: String? = null,
    /** Nombre que aparece en la cabecera del PDF. */
    val nombreConductor: String? = null,
    /** Zona que marca el lunes 00:00 de la semana legal. `null` = la del móvil. */
    val zonaReferencia: ZoneId? = null,
    /** Países donde suele cargar y descargar: salen primero en el selector. Vacío = ninguno elegido. */
    val paisesHabituales: Set<String> = emptySet(),
    /** Continentes por los que suele trabajar: sus países salen primero. Vacío = todos. */
    val continentes: Set<Continente> = emptySet(),
    /** Cuánto antes de la hora de salida suena el despertador (MT-57). */
    val antelacionDespertador: Duration = ANTELACION_DESPERTADOR_POR_DEFECTO,
    /** Tono del despertador (una dirección `content://` de Android). `null` = el de alarma del móvil. Es de este móvil. */
    val tonoDespertador: String? = null,
    /** A qué hora está puesto el despertador; `null` = no hay. Es de este móvil. */
    val despertador: Instant? = null,
    /** Lo que cobra, para la pantalla Salario (MT-58). */
    val salario: ConfigSalario = ConfigSalario(),
    /** Horas de salida cambiadas a mano en «Cuándo salir» (MT-60). Son de este móvil y de una jornada. */
    val salidasManuales: SalidasManuales? = null,
    /** Lo que ya llevaba antes de empezar a usar la app (MT-59). `null` = no se ha rellenado. */
    val ajusteSemanas: AjusteSemanas? = null,
    /** La copia automática (MT-61). Es de este móvil: no va en la copia. */
    val copias: EstadoCopias = EstadoCopias(),
    /** Ya ha pasado por la bienvenida del primer arranque (MT-36). Es de este móvil: no va en la copia. */
    val bienvenidaVista: Boolean = false,
)

/**
 * Un aviso que salta cuando ha pasado [desdeInicio] desde que empezó la jornada.
 *
 * Es un recordatorio personal, no un aviso de incumplimiento.
 */
data class AvisoConfig(
    val desdeInicio: Duration,
    val activo: Boolean = true,
) {
    companion object {
        /** Lo antes que puede sonar un aviso: antes de 1 h de jornada no tiene sentido. */
        val MINIMO: Duration = Duration.ofHours(1)

        /** Lo más tarde: una jornada no puede pasar de 24 h. */
        val MAXIMO: Duration = Duration.ofHours(24)

        /** Avisos que caben como mucho (el sistema de alarmas reserva un hueco para cada uno). */
        const val MAX_AVISOS = 8

        /**
         * 12:30 y 13:00 (descanso diario normal) y 14:30 y 15:00 (descanso reducido).
         *
         * Salen de restar el descanso al día: 24 h − 11 h = 13 h y 24 h − 9 h = 15 h.
         * Los de 12 h 30 y 14 h 30 avisan media hora antes.
         */
        val POR_DEFECTO: List<AvisoConfig> =
            listOf(
                AvisoConfig(Duration.ofHours(12).plusMinutes(30)),
                AvisoConfig(Duration.ofHours(13)),
                AvisoConfig(Duration.ofHours(14).plusMinutes(30)),
                AvisoConfig(Duration.ofHours(15)),
            )
    }
}
