package com.cristinachdr.mitacografo.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.cristinachdr.mitacografo.data.di.AlmacenamientoModule
import com.cristinachdr.mitacografo.data.room.AppDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import java.time.Clock
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import javax.inject.Singleton

/**
 * En los tests de la interfaz (MT-38) los datos van a una base de datos en memoria y a un archivo de ajustes aparte:
 * el emulador puede tener datos de verdad y no se tocan.
 */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [AlmacenamientoModule::class])
object AlmacenamientoDePrueba {
    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
    ): AppDatabase = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()

    @Provides
    @Singleton
    fun provideDataStore(
        @ApplicationContext context: Context,
    ): DataStore<Preferences> {
        val archivo = context.preferencesDataStoreFile("ajustes-prueba-${System.nanoTime()}")
        archivo.deleteOnExit()
        return PreferenceDataStoreFactory.create { archivo }
    }
}

/** Un reloj que el test adelanta a mano: así se puede terminar una jornada 9 h después sin esperar. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [TimeModule::class])
object RelojDePruebaModule {
    @Provides
    @Singleton
    fun provideClock(): Clock = RelojDePrueba
}

object RelojDePrueba : Clock() {
    private val zona: ZoneId = ZoneId.systemDefault()

    /**
     * Empieza 10 h antes de la hora real (las jornadas no pueden ser futuras), en un minuto exacto y sin que una
     * jornada de 9 h cruce la medianoche del domingo (entonces pide la conducción de antes de medianoche).
     */
    @Volatile
    var ahora: Instant = inicioSeguro()

    private fun inicioSeguro(): Instant {
        val candidato = Instant.now().minus(Duration.ofHours(10)).truncatedTo(ChronoUnit.MINUTES)
        val inicio = candidato.atZone(zona)
        val proximoLunes = inicio.toLocalDate().with(TemporalAdjusters.next(DayOfWeek.MONDAY)).atStartOfDay(zona)
        return if (inicio.plusHours(9).isBefore(proximoLunes)) candidato else candidato.minus(Duration.ofDays(1))
    }

    override fun getZone(): ZoneId = zona

    override fun withZone(zone: ZoneId): Clock = fixed(ahora, zone)

    override fun instant(): Instant = ahora
}
