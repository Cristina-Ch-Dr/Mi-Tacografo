package com.cristinachdr.mitacografo.domain.model

import java.time.Duration
import java.time.Instant
import java.time.LocalDate

/**
 * La copia automática (MT-61): en qué carpeta se guarda y cómo fue la última. Es de este móvil: no va en la copia.
 */
data class EstadoCopias(
    /** La carpeta que eligió el conductor (una dirección `content://` de Android). `null` = apagada. */
    val carpeta: String? = null,
    /** Cuándo se hizo la última copia automática. */
    val ultimaAutomatica: Instant? = null,
    /** Cuántas jornadas tenía la última copia automática: para el freno de seguridad. */
    val jornadasUltima: Int? = null,
    /** La última copia de cualquier tipo (archivo, texto o automática): para el recordatorio de 30 días. */
    val ultimaCopia: Instant? = null,
    /** La última vez no se copió porque había muchas menos jornadas que en la copia anterior. */
    val frenada: Boolean = false,
) {
    companion object {
        /** Se guardan las copias de los últimos 14 días; las más viejas se borran solas. */
        const val DIAS_GUARDADAS = 14L

        /** Sin ninguna copia en 30 días, Inicio recuerda que hay que hacer una. */
        val RECORDATORIO: Duration = Duration.ofDays(30)
    }
}

/** Una copia automática de la carpeta, para la lista de «Restaurar una copia automática». */
data class CopiaGuardada(
    val nombre: String,
    val dia: LocalDate,
    /** `null` si el archivo no se puede leer o está roto. */
    val jornadas: Int?,
)

private const val PREFIJO_AUTOMATICA = "mi-tacografo-auto-"
private const val EXTENSION = ".json"

/** «mi-tacografo-auto-2026-11-29.json»: una por día; la de hoy se va actualizando. */
fun nombreCopiaAutomatica(dia: LocalDate): String = "$PREFIJO_AUTOMATICA$dia$EXTENSION"

/** El día de una copia automática por su nombre, o `null` si el archivo no es una copia automática. */
fun diaDeCopiaAutomatica(nombre: String): LocalDate? =
    nombre
        .takeIf { it.startsWith(PREFIJO_AUTOMATICA) && it.endsWith(EXTENSION) }
        ?.removePrefix(PREFIJO_AUTOMATICA)
        ?.removeSuffix(EXTENSION)
        ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

/**
 * Freno de seguridad, como en la app del conductor: si ahora hay **menos de la mitad** de las jornadas de la última
 * copia, algo ha ido mal (se borraron datos) y no se copia, para no pisar una copia buena.
 */
fun copiaFrenada(
    jornadasAhora: Int,
    jornadasUltima: Int?,
): Boolean = jornadasUltima != null && jornadasAhora * 2 < jornadasUltima

/**
 * Hace más de 30 días de la última copia (o de la primera jornada, si nunca se ha hecho ninguna). Si la copia
 * automática funciona, la última copia es de hoy y no sale nunca.
 */
fun faltaCopia(
    copias: EstadoCopias,
    primeraJornada: Instant?,
    ahora: Instant,
): Boolean {
    val desde = copias.ultimaCopia ?: primeraJornada ?: return false
    return Duration.between(desde, ahora) >= EstadoCopias.RECORDATORIO
}
