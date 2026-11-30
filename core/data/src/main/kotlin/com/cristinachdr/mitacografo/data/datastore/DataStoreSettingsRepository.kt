package com.cristinachdr.mitacografo.data.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.cristinachdr.mitacografo.domain.model.ANTELACION_DESPERTADOR_MAXIMA
import com.cristinachdr.mitacografo.domain.model.ANTELACION_DESPERTADOR_POR_DEFECTO
import com.cristinachdr.mitacografo.domain.model.AjusteSemanas
import com.cristinachdr.mitacografo.domain.model.Ajustes
import com.cristinachdr.mitacografo.domain.model.AvisoConfig
import com.cristinachdr.mitacografo.domain.model.ConfigSalario
import com.cristinachdr.mitacografo.domain.model.Continente
import com.cristinachdr.mitacografo.domain.model.EstadoCopias
import com.cristinachdr.mitacografo.domain.model.ModoCobro
import com.cristinachdr.mitacografo.domain.model.SalidasManuales
import com.cristinachdr.mitacografo.domain.port.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.math.BigDecimal
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

/**
 * Adaptador de salida: guarda los [Ajustes] con DataStore (un archivo clave-valor).
 *
 * Si falta un valor o está estropeado, se usa el de por defecto: los ajustes nunca
 * deben impedir que la app arranque.
 */
internal class DataStoreSettingsRepository
    @Inject
    constructor(
        private val dataStore: DataStore<Preferences>,
    ) : SettingsRepository {
        override fun observar(): Flow<Ajustes> = dataStore.data.map { it.aAjustes() }

        override suspend fun actualizar(cambio: (Ajustes) -> Ajustes) {
            // `edit` es atómico: lee, aplica el cambio y escribe sin que se cuele otra escritura.
            dataStore.edit { preferencias ->
                val nuevos = cambio(preferencias.aAjustes())
                preferencias[Claves.AVISOS] = codificarAvisos(nuevos.avisos)
                preferencias.guardar(Claves.PAIS_EMPRESA, nuevos.paisEmpresa)
                preferencias.guardar(Claves.PAIS_RESIDENCIA, nuevos.paisResidencia)
                preferencias.guardar(Claves.NOMBRE_CONDUCTOR, nuevos.nombreConductor)
                preferencias.guardar(Claves.ZONA_REFERENCIA, nuevos.zonaReferencia?.id)
                preferencias.guardar(Claves.PAISES_HABITUALES, nuevos.paisesHabituales.sorted().joinToString(","))
                preferencias.guardar(Claves.CONTINENTES, nuevos.continentes.sorted().joinToString(",") { it.name })
                preferencias.guardar(Claves.ANTELACION_DESPERTADOR, nuevos.antelacionDespertador.toMinutes().toString())
                preferencias.guardar(Claves.TONO_DESPERTADOR, nuevos.tonoDespertador)
                preferencias.guardar(Claves.DESPERTADOR, nuevos.despertador?.toEpochMilli()?.toString())
                preferencias.guardar(Claves.SALARIO_DIA, nuevos.salario.diaInicio.toString())
                preferencias.guardar(Claves.SALARIO_MODO, nuevos.salario.modo.name)
                preferencias.guardar(Claves.SALARIO_NOMINA, nuevos.salario.nomina.toPlainString())
                preferencias.guardar(Claves.SALARIO_POR_KM, nuevos.salario.porKm.toPlainString())
                preferencias.guardar(Claves.SALARIO_POR_DIA, nuevos.salario.porDia.toPlainString())
                preferencias.guardar(Claves.SALIDAS_MANUALES, nuevos.salidasManuales?.let(::codificarSalidas))
                preferencias.guardar(Claves.AJUSTE_SEMANAS, nuevos.ajusteSemanas?.let(::codificarAjuste))
                preferencias.guardar(Claves.COPIA_CARPETA, nuevos.copias.carpeta)
                preferencias.guardar(
                    Claves.COPIA_AUTOMATICA,
                    nuevos.copias.ultimaAutomatica
                        ?.toEpochMilli()
                        ?.toString(),
                )
                preferencias.guardar(Claves.COPIA_JORNADAS, nuevos.copias.jornadasUltima?.toString())
                preferencias.guardar(
                    Claves.COPIA_ULTIMA,
                    nuevos.copias.ultimaCopia
                        ?.toEpochMilli()
                        ?.toString(),
                )
                preferencias.guardar(Claves.COPIA_FRENADA, if (nuevos.copias.frenada) "1" else null)
                preferencias.guardar(Claves.BIENVENIDA, if (nuevos.bienvenidaVista) "1" else null)
            }
        }

        private object Claves {
            val AVISOS = stringPreferencesKey("avisos")
            val PAIS_EMPRESA = stringPreferencesKey("pais_empresa")
            val PAIS_RESIDENCIA = stringPreferencesKey("pais_residencia")
            val NOMBRE_CONDUCTOR = stringPreferencesKey("nombre_conductor")
            val ZONA_REFERENCIA = stringPreferencesKey("zona_referencia")
            val PAISES_HABITUALES = stringPreferencesKey("paises_habituales")
            val CONTINENTES = stringPreferencesKey("continentes")
            val ANTELACION_DESPERTADOR = stringPreferencesKey("antelacion_despertador_min")
            val TONO_DESPERTADOR = stringPreferencesKey("tono_despertador")
            val DESPERTADOR = stringPreferencesKey("despertador_epoch_ms")
            val SALARIO_DIA = stringPreferencesKey("salario_dia_inicio")
            val SALARIO_MODO = stringPreferencesKey("salario_modo")
            val SALARIO_NOMINA = stringPreferencesKey("salario_nomina")
            val SALARIO_POR_KM = stringPreferencesKey("salario_por_km")
            val SALARIO_POR_DIA = stringPreferencesKey("salario_por_dia")
            val SALIDAS_MANUALES = stringPreferencesKey("salidas_manuales")
            val AJUSTE_SEMANAS = stringPreferencesKey("ajuste_semanas")
            val COPIA_CARPETA = stringPreferencesKey("copia_carpeta")
            val COPIA_AUTOMATICA = stringPreferencesKey("copia_automatica_epoch_ms")
            val COPIA_JORNADAS = stringPreferencesKey("copia_jornadas_ultima")
            val COPIA_ULTIMA = stringPreferencesKey("copia_ultima_epoch_ms")
            val COPIA_FRENADA = stringPreferencesKey("copia_frenada")
            val BIENVENIDA = stringPreferencesKey("bienvenida_vista")
        }

        private fun Preferences.aAjustes(): Ajustes =
            Ajustes(
                avisos = this[Claves.AVISOS]?.let(::decodificarAvisos) ?: AvisoConfig.POR_DEFECTO,
                paisEmpresa = this[Claves.PAIS_EMPRESA],
                paisResidencia = this[Claves.PAIS_RESIDENCIA],
                nombreConductor = this[Claves.NOMBRE_CONDUCTOR],
                zonaReferencia = this[Claves.ZONA_REFERENCIA]?.let { runCatching { ZoneId.of(it) }.getOrNull() },
                paisesHabituales = lista(this[Claves.PAISES_HABITUALES]).map { it.uppercase() }.toSet(),
                // Un continente que ya no existe (p. ej. tras cambiar el enum) se ignora.
                continentes =
                    lista(this[Claves.CONTINENTES])
                        .mapNotNull { nombre -> Continente.entries.find { it.name == nombre } }
                        .toSet(),
                antelacionDespertador =
                    this[Claves.ANTELACION_DESPERTADOR]
                        ?.toLongOrNull()
                        ?.let(Duration::ofMinutes)
                        ?.takeIf { !it.isNegative && it <= ANTELACION_DESPERTADOR_MAXIMA }
                        ?: ANTELACION_DESPERTADOR_POR_DEFECTO,
                tonoDespertador = this[Claves.TONO_DESPERTADOR],
                despertador = this[Claves.DESPERTADOR]?.toLongOrNull()?.let(Instant::ofEpochMilli),
                salario =
                    ConfigSalario(
                        diaInicio =
                            this[Claves.SALARIO_DIA]?.toIntOrNull()?.takeIf { it in ConfigSalario.DIAS_INICIO }
                                ?: ConfigSalario.DIA_INICIO_POR_DEFECTO,
                        modo = ModoCobro.entries.find { it.name == this[Claves.SALARIO_MODO] } ?: ModoCobro.DIETA,
                        nomina = importe(this[Claves.SALARIO_NOMINA]),
                        porKm = importe(this[Claves.SALARIO_POR_KM]),
                        porDia = importe(this[Claves.SALARIO_POR_DIA]),
                    ),
                salidasManuales = this[Claves.SALIDAS_MANUALES]?.let(::decodificarSalidas),
                ajusteSemanas = this[Claves.AJUSTE_SEMANAS]?.let(::decodificarAjuste),
                copias =
                    EstadoCopias(
                        carpeta = this[Claves.COPIA_CARPETA],
                        ultimaAutomatica = this[Claves.COPIA_AUTOMATICA]?.toLongOrNull()?.let(Instant::ofEpochMilli),
                        jornadasUltima = this[Claves.COPIA_JORNADAS]?.toIntOrNull()?.takeIf { it >= 0 },
                        ultimaCopia = this[Claves.COPIA_ULTIMA]?.toLongOrNull()?.let(Instant::ofEpochMilli),
                        frenada = this[Claves.COPIA_FRENADA] == "1",
                    ),
                bienvenidaVista = this[Claves.BIENVENIDA] == "1",
            )

        private fun androidx.datastore.preferences.core.MutablePreferences.guardar(
            clave: Preferences.Key<String>,
            valor: String?,
        ) {
            if (valor.isNullOrBlank()) remove(clave) else set(clave, valor.trim())
        }
    }

/** Avisos como texto: "750:1,780:1,870:0,900:1" (minutos desde el inicio : activo). */
internal fun codificarAvisos(avisos: List<AvisoConfig>): String =
    avisos.joinToString(",") { "${it.desdeInicio.toMinutes()}:${if (it.activo) 1 else 0}" }

/** Lo contrario de [codificarAvisos]. Si el texto está estropeado devuelve `null` (→ por defecto). */
internal fun decodificarAvisos(texto: String): List<AvisoConfig>? =
    runCatching {
        texto.split(",").filter { it.isNotBlank() }.map { parte ->
            val (minutos, activo) = parte.split(":")
            AvisoConfig(Duration.ofMinutes(minutos.trim().toLong()), activo.trim() == "1")
        }
    }.getOrNull()

/** "DE,FR" → [DE, FR]. `null` o vacío → lista vacía. */
private fun lista(texto: String?): List<String> =
    texto
        .orEmpty()
        .split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() }

/** Un importe guardado como texto ("0.045"). Si falta o está estropeado, cero. */
private fun importe(texto: String?): BigDecimal =
    texto?.toBigDecimalOrNull()?.takeIf { it.signum() >= 0 } ?: BigDecimal.ZERO

/** «fin|540:salida,660:salida» (fin y salidas en ms; descanso en minutos). */
internal fun codificarSalidas(manuales: SalidasManuales): String =
    manuales.fin.toEpochMilli().toString() + "|" +
        manuales.salidas.entries.joinToString(
            ",",
        ) { (descanso, salida) -> "${descanso.toMinutes()}:${salida.toEpochMilli()}" }

/** Lo contrario de [codificarSalidas]. Si está estropeado, `null` (se usan las calculadas). */
internal fun decodificarSalidas(texto: String): SalidasManuales? =
    runCatching {
        val (fin, salidas) = texto.split("|")
        SalidasManuales(
            fin = Instant.ofEpochMilli(fin.toLong()),
            salidas =
                salidas.split(",").filter { it.isNotBlank() }.associate { parte ->
                    val (minutos, salida) = parte.split(":")
                    Duration.ofMinutes(minutos.toLong()) to Instant.ofEpochMilli(salida.toLong())
                },
        )
    }.getOrNull()

/** «2026-11-02|1620|3000|2|3»: semana, minutos de esa semana y de la anterior, ampliaciones y reducidos. */
internal fun codificarAjuste(ajuste: AjusteSemanas): String =
    listOf(
        ajuste.semana,
        ajuste.conduccionSemana.toMinutes(),
        ajuste.conduccionSemanaAnterior.toMinutes(),
        ajuste.ampliaciones,
        ajuste.reducidos,
    ).joinToString("|")

/** Lo contrario de [codificarAjuste]. Si está estropeado, `null` (como si no se hubiera rellenado). */
internal fun decodificarAjuste(texto: String): AjusteSemanas? =
    runCatching {
        val (semana, esta, anterior, ampliaciones, reducidos) = texto.split("|")
        AjusteSemanas(
            semana = LocalDate.parse(semana),
            conduccionSemana = Duration.ofMinutes(esta.toLong()),
            conduccionSemanaAnterior = Duration.ofMinutes(anterior.toLong()),
            ampliaciones = ampliaciones.toInt(),
            reducidos = reducidos.toInt(),
        )
    }.getOrNull()
