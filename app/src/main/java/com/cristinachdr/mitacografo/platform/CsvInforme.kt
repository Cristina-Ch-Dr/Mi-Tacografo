package com.cristinachdr.mitacografo.platform

import android.content.Context
import com.cristinachdr.mitacografo.R
import com.cristinachdr.mitacografo.domain.model.ArchivosCsv
import com.cristinachdr.mitacografo.domain.model.ColumnaCsv
import com.cristinachdr.mitacografo.domain.model.TextosCsv
import com.cristinachdr.mitacografo.domain.model.Viaje
import com.cristinachdr.mitacografo.domain.model.archivosCsv
import com.cristinachdr.mitacografo.domain.usecase.Informe
import com.cristinachdr.mitacografo.ui.nombre
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** Los CSV del informe (MT-33), con los títulos de las columnas en el idioma de la app. */
interface GeneradorCsv {
    fun generar(
        informe: Informe,
        viajes: List<Viaje>,
    ): ArchivosCsv
}

class CsvInformeAndroid
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : GeneradorCsv {
        override fun generar(
            informe: Informe,
            viajes: List<Viaje>,
        ): ArchivosCsv {
            val textos =
                TextosCsv(
                    columna = { context.getString(titulo(it)) },
                    // El nombre de la clase sin la deuda (la deuda va en su columna).
                    clase = { context.getString(it.nombre, "").substringBefore(" ·").trim() },
                )
            // En el CSV de viajes solo salen los que tienen jornadas en el periodo (en el de un viaje, ese).
            return archivosCsv(informe.resumen, viajes, textos)
        }

        private fun titulo(columna: ColumnaCsv): Int =
            when (columna) {
                ColumnaCsv.FECHA -> R.string.csv_fecha
                ColumnaCsv.HORA_INICIO -> R.string.csv_hora_inicio
                ColumnaCsv.FECHA_FIN -> R.string.csv_fecha_fin
                ColumnaCsv.HORA_FIN -> R.string.csv_hora_fin
                ColumnaCsv.DURACION_H -> R.string.csv_duracion_h
                ColumnaCsv.KM_INICIO -> R.string.csv_km_inicio
                ColumnaCsv.KM_FIN -> R.string.csv_km_fin
                ColumnaCsv.KM -> R.string.csv_km
                ColumnaCsv.CONDUCCION_H -> R.string.csv_conduccion_h
                ColumnaCsv.LUGAR_INICIO -> R.string.csv_lugar_inicio
                ColumnaCsv.CIUDAD_INICIO -> R.string.csv_ciudad_inicio
                ColumnaCsv.LUGAR_FIN -> R.string.csv_lugar_fin
                ColumnaCsv.CIUDAD_FIN -> R.string.csv_ciudad_fin
                ColumnaCsv.VIAJE -> R.string.csv_viaje
                ColumnaCsv.OBSERVACIONES -> R.string.csv_observaciones
                ColumnaCsv.TIPO -> R.string.csv_tipo
                ColumnaCsv.DEUDA_H -> R.string.csv_deuda_h
                ColumnaCsv.PAIS -> R.string.csv_pais
                ColumnaCsv.NOMBRE -> R.string.csv_nombre
                ColumnaCsv.JORNADAS -> R.string.csv_jornadas
                ColumnaCsv.PAISES -> R.string.csv_paises
            }
    }
