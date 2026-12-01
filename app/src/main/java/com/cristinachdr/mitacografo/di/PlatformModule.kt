package com.cristinachdr.mitacografo.di

import com.cristinachdr.mitacografo.domain.port.AlarmScheduler
import com.cristinachdr.mitacografo.domain.port.CarpetaCopias
import com.cristinachdr.mitacografo.domain.port.Despertador
import com.cristinachdr.mitacografo.platform.AndroidAlarmScheduler
import com.cristinachdr.mitacografo.platform.ArchivosCopia
import com.cristinachdr.mitacografo.platform.ArchivosCopiaAndroid
import com.cristinachdr.mitacografo.platform.ArchivosInforme
import com.cristinachdr.mitacografo.platform.ArchivosInformeAndroid
import com.cristinachdr.mitacografo.platform.CarpetaCopiasAndroid
import com.cristinachdr.mitacografo.platform.CsvInformeAndroid
import com.cristinachdr.mitacografo.platform.DespertadorAndroid
import com.cristinachdr.mitacografo.platform.GeneradorCsv
import com.cristinachdr.mitacografo.platform.GeneradorPdf
import com.cristinachdr.mitacografo.platform.PdfInformeAndroid
import com.cristinachdr.mitacografo.platform.ProbadorAvisos
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Puertos del dominio que necesitan Android y por eso se implementan en `app`. */
@Module
@InstallIn(SingletonComponent::class)
abstract class PlatformModule {
    @Binds
    @Singleton
    abstract fun bindAlarmScheduler(impl: AndroidAlarmScheduler): AlarmScheduler

    @Binds
    abstract fun bindProbadorAvisos(impl: AndroidAlarmScheduler): ProbadorAvisos

    @Binds
    abstract fun bindArchivosCopia(impl: ArchivosCopiaAndroid): ArchivosCopia

    @Binds
    abstract fun bindArchivosInforme(impl: ArchivosInformeAndroid): ArchivosInforme

    @Binds
    abstract fun bindGeneradorPdf(impl: PdfInformeAndroid): GeneradorPdf

    @Binds
    abstract fun bindDespertador(impl: DespertadorAndroid): Despertador

    @Binds
    abstract fun bindCarpetaCopias(impl: CarpetaCopiasAndroid): CarpetaCopias

    @Binds
    abstract fun bindGeneradorCsv(impl: CsvInformeAndroid): GeneradorCsv
}
