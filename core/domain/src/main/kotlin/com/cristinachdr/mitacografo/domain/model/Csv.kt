package com.cristinachdr.mitacografo.domain.model

import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Las columnas de los CSV (MT-33). Los títulos los pone la app en el idioma del conductor: el dominio no sabe de
 * idiomas.
 */
enum class ColumnaCsv {
    FECHA,
    HORA_INICIO,
    FECHA_FIN,
    HORA_FIN,
    DURACION_H,
    KM_INICIO,
    KM_FIN,
    KM,
    CONDUCCION_H,
    LUGAR_INICIO,
    CIUDAD_INICIO,
    LUGAR_FIN,
    CIUDAD_FIN,
    VIAJE,
    OBSERVACIONES,
    TIPO,
    DEUDA_H,
    PAIS,
    NOMBRE,
    JORNADAS,
    PAISES,
}

/** Lo que la app traduce: el título de cada columna y el nombre de cada clase de descanso. */
class TextosCsv(
    val columna: (ColumnaCsv) -> String,
    val clase: (ClaseDescanso) -> String,
)

/** Los tres archivos que se comparten juntos. */
data class ArchivosCsv(
    val jornadas: String,
    val viajes: String,
    val descansos: String,
)

/**
 * Los CSV del periodo, pensados para abrirlos con Excel en España (y Ucrania):
 * - UTF-8 con BOM, para que salgan bien la «ñ», los acentos y el cirílico;
 * - separador `;` y coma decimal («9,50» h), que es lo que espera Excel con la configuración regional española;
 * - fechas «dd/MM/aaaa» y horas «HH:mm» en la zona donde se apuntó cada cosa;
 * - fin de línea `\r\n`.
 */
fun archivosCsv(
    resumen: ResumenPeriodo,
    viajes: List<Viaje>,
    textos: TextosCsv,
): ArchivosCsv {
    val nombres = viajes.associate { it.id to it.nombre }
    return ArchivosCsv(
        jornadas = csvJornadas(resumen.jornadas, nombres, textos),
        viajes = csvViajes(resumirViajes(viajes, resumen.jornadas).filter { it.numJornadas > 0 }.reversed(), textos),
        descansos = csvDescansos(resumen.descansos, textos),
    )
}

private val FECHA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
private val HORA: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

private fun csvJornadas(
    jornadas: List<Jornada>,
    viajes: Map<Long, String>,
    textos: TextosCsv,
): String {
    val columnas =
        listOf(
            ColumnaCsv.FECHA,
            ColumnaCsv.HORA_INICIO,
            ColumnaCsv.FECHA_FIN,
            ColumnaCsv.HORA_FIN,
            ColumnaCsv.DURACION_H,
            ColumnaCsv.KM_INICIO,
            ColumnaCsv.KM_FIN,
            ColumnaCsv.KM,
            ColumnaCsv.CONDUCCION_H,
            ColumnaCsv.LUGAR_INICIO,
            ColumnaCsv.CIUDAD_INICIO,
            ColumnaCsv.LUGAR_FIN,
            ColumnaCsv.CIUDAD_FIN,
            ColumnaCsv.VIAJE,
            ColumnaCsv.OBSERVACIONES,
        )
    val filas =
        jornadas.map { j ->
            listOf(
                fecha(j.inicio, j.zonaInicio),
                hora(j.inicio, j.zonaInicio),
                j.fin?.let { fecha(it, j.zonaFin ?: j.zonaInicio) }.orEmpty(),
                j.fin?.let { hora(it, j.zonaFin ?: j.zonaInicio) }.orEmpty(),
                j.duracion?.let(::horasDecimales).orEmpty(),
                j.kmInicio.toString(),
                j.kmFin?.toString().orEmpty(),
                j.kmRecorridos?.toString().orEmpty(),
                j.conduccionTacografo?.let(::horasDecimales).orEmpty(),
                lugar(j.paisInicio, j.regionInicio).orEmpty(),
                j.ciudadInicio.orEmpty(),
                lugar(j.paisFin, j.regionFin).orEmpty(),
                j.ciudadFin.orEmpty(),
                j.viajeId?.let(viajes::get).orEmpty(),
                j.observaciones.orEmpty(),
            )
        }
    return csv(listOf(columnas.map(textos.columna)) + filas)
}

private fun csvDescansos(
    descansos: List<DescansoClasificado>,
    textos: TextosCsv,
): String {
    val columnas =
        listOf(
            ColumnaCsv.FECHA,
            ColumnaCsv.HORA_INICIO,
            ColumnaCsv.FECHA_FIN,
            ColumnaCsv.HORA_FIN,
            ColumnaCsv.DURACION_H,
            ColumnaCsv.TIPO,
            ColumnaCsv.DEUDA_H,
            ColumnaCsv.PAIS,
            ColumnaCsv.OBSERVACIONES,
        )
    val filas =
        descansos.map { c ->
            val d = c.descanso
            listOf(
                fecha(d.inicio, d.zonaInicio),
                hora(d.inicio, d.zonaInicio),
                d.fin?.let { fecha(it, d.zonaFin ?: d.zonaInicio) }.orEmpty(),
                d.fin?.let { hora(it, d.zonaFin ?: d.zonaInicio) }.orEmpty(),
                d.duracion?.let(::horasDecimales).orEmpty(),
                textos.clase(c.clase),
                c.deuda
                    .takeIf { !it.isZero }
                    ?.let(::horasDecimales)
                    .orEmpty(),
                lugar(d.pais, d.region).orEmpty(),
                d.observaciones.orEmpty(),
            )
        }
    return csv(listOf(columnas.map(textos.columna)) + filas)
}

private fun csvViajes(
    viajes: List<ResumenViaje>,
    textos: TextosCsv,
): String {
    val columnas =
        listOf(
            ColumnaCsv.NOMBRE,
            ColumnaCsv.FECHA,
            ColumnaCsv.FECHA_FIN,
            ColumnaCsv.JORNADAS,
            ColumnaCsv.KM,
            ColumnaCsv.CONDUCCION_H,
            ColumnaCsv.PAISES,
            ColumnaCsv.OBSERVACIONES,
        )
    val filas =
        viajes.map { r ->
            val v = r.viaje
            listOf(
                v.nombre,
                fecha(v.inicio, v.zonaInicio),
                v.fin?.let { fecha(it, v.zonaFin ?: v.zonaInicio) }.orEmpty(),
                r.numJornadas.toString(),
                r.km.toString(),
                horasDecimales(r.conduccion),
                r.paises.joinToString(" → "),
                v.observaciones.orEmpty(),
            )
        }
    return csv(listOf(columnas.map(textos.columna)) + filas)
}

private fun fecha(
    instante: Instant,
    zona: ZoneId,
): String = instante.atZone(zona).format(FECHA)

private fun hora(
    instante: Instant,
    zona: ZoneId,
): String = instante.atZone(zona).format(HORA)

/** 9 h 30 → «9,50»: Excel lo suma como número (con la coma decimal española). */
fun horasDecimales(d: Duration): String {
    val centesimas = (d.toMinutes().coerceAtLeast(0) * 100 + 30) / 60
    return "${centesimas / 100},${(centesimas % 100).toString().padStart(2, '0')}"
}

/** Las filas en CSV: con BOM, `;` y `\r\n`. Una celda con `;`, comillas o saltos de línea va entre comillas. */
fun csv(filas: List<List<String>>): String =
    BOM + filas.joinToString("") { fila -> fila.joinToString(";", transform = ::celda) + "\r\n" }

/** Marca UTF-8 al principio: así Excel sabe que es UTF-8. Escrita como número para que no se pierda al formatear. */
private val BOM = Char(0xFEFF).toString()

private fun celda(texto: String): String =
    if (texto.any { it == ';' || it == '"' || it == '\n' || it == '\r' }) {
        "\"" + texto.replace("\"", "\"\"") + "\""
    } else {
        texto
    }
