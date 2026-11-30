package com.cristinachdr.mitacografo.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import com.cristinachdr.mitacografo.R
import java.text.NumberFormat
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.ChronoField
import java.time.temporal.TemporalAccessor
import java.util.Locale

// Formatos de fechas, horas, duraciones y km que se repiten en varias pantallas.
// Usan el idioma en el que se ve la app (español: "245.310 km"; ucraniano: "245 310 км"),
// no el del móvil: si el móvil está en inglés, la app sale en español y las fechas también.

/** "HH:mm" (24 h, como el tacógrafo). */
val FormatoHora: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

/** El idioma en el que se ve la app (sale de `strings.xml`, así que cambia con el idioma de la app). */
@Composable
fun idiomaApp(): Locale {
    val codigo = stringResource(R.string.idioma_app)
    return remember(codigo) { Locale.forLanguageTag(codigo) }
}

/** Día de la semana abreviado: "lun", "пн". */
@Composable
fun formatoDiaSemana(): DateTimeFormatter {
    val idioma = idiomaApp()
    return remember(idioma) { DateTimeFormatter.ofPattern("EEE", idioma) }
}

/**
 * Fecha corta: "2 nov" si es de este año y "2 nov 2025" si no (MT-63). Antes salía siempre el año, y en ucraniano
 * ("2 лист. 2026 р.") alargaba mucho las líneas. Se usa igual que un `DateTimeFormatter`: `fecha.format(formatoFecha())`.
 */
@Composable
fun formatoFecha(): FormatoFecha {
    val idioma = idiomaApp()
    return remember(idioma) { FormatoFecha(idioma, LocalDate.now().year) }
}

/** Fecha corta con el año siempre, para lo que se guarda (el nombre propuesto de un viaje). */
@Composable
fun formatoFechaConAno(): DateTimeFormatter {
    val idioma = idiomaApp()
    return remember(idioma) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(idioma) }
}

/** Ver [formatoFecha]. */
class FormatoFecha(
    idioma: Locale,
    private val anoActual: Int,
) {
    private val conAno = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(idioma)
    private val sinAno = DateTimeFormatter.ofPattern("d MMM", idioma)

    fun format(fecha: TemporalAccessor): String {
        val deEsteAno = fecha.isSupported(ChronoField.YEAR) && fecha.get(ChronoField.YEAR) == anoActual
        return (if (deEsteAno) sinAno else conAno).format(fecha)
    }
}

fun LocalDate.format(formato: FormatoFecha): String = formato.format(this)

fun LocalDateTime.format(formato: FormatoFecha): String = formato.format(this)

fun ZonedDateTime.format(formato: FormatoFecha): String = formato.format(this)

/** "8 h 05 min". No usa `toMinutesPart()` porque no existe en Android 8 (API 26). */
@Composable
fun textoDuracion(duracion: Duration): String {
    val minutos = duracion.toMinutes().coerceAtLeast(0)
    return stringResource(R.string.formato_duracion, minutos / 60, minutos % 60)
}

/** Km con separador de miles: "245.310". */
@Composable
fun textoKm(km: Int): String {
    val idioma = idiomaApp()
    val formato = remember(idioma) { NumberFormat.getIntegerInstance(idioma) }
    return formato.format(km)
}
