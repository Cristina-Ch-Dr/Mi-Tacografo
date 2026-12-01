package com.cristinachdr.mitacografo.domain.usecase

import com.cristinachdr.mitacografo.domain.fake.FakeCarpetaCopias
import com.cristinachdr.mitacografo.domain.fake.FakeDescansoRepository
import com.cristinachdr.mitacografo.domain.fake.FakeGastoRepository
import com.cristinachdr.mitacografo.domain.fake.FakeJornadaRepository
import com.cristinachdr.mitacografo.domain.fake.FakeSettingsRepository
import com.cristinachdr.mitacografo.domain.fake.FakeViajeRepository
import com.cristinachdr.mitacografo.domain.model.Ajustes
import com.cristinachdr.mitacografo.domain.model.CopiaInvalidaException
import com.cristinachdr.mitacografo.domain.model.CopiaSeguridad
import com.cristinachdr.mitacografo.domain.model.ErrorCopia
import com.cristinachdr.mitacografo.domain.model.EstadoCopias
import com.cristinachdr.mitacografo.domain.model.Jornada
import com.cristinachdr.mitacografo.domain.model.diaDeCopiaAutomatica
import com.cristinachdr.mitacografo.domain.model.faltaCopia
import com.cristinachdr.mitacografo.domain.model.nombreCopiaAutomatica
import com.cristinachdr.mitacografo.domain.port.BackupPort
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** Copia automática en una carpeta (MT-61). Datos inventados. */
class CopiasAutomaticasTest {
    private val madrid = ZoneId.of("Europe/Madrid")
    private val ahora: Instant = LocalDateTime.of(2026, 11, 29, 20, 0).atZone(madrid).toInstant()
    private val reloj = Clock.fixed(ahora, madrid)
    private val carpeta = "content://arbol/Copias"

    private fun jornadas(n: Int) =
        (1..n).map { i ->
            Jornada(
                id = i.toLong(),
                inicio = ahora.minus(Duration.ofDays(i.toLong())),
                zonaInicio = madrid,
                kmInicio = 0,
                fin = ahora.minus(Duration.ofDays(i.toLong())).plus(Duration.ofHours(9)),
                zonaFin = madrid,
                kmFin = 500,
            )
        }

    /** "Formato" falso: el texto es el número de jornadas. */
    private class FakeBackup : BackupPort {
        override fun codificar(copia: CopiaSeguridad): String = "jornadas=${copia.jornadas.size}"

        override fun decodificar(texto: String): CopiaSeguridad {
            val n =
                texto.removePrefix("jornadas=").toIntOrNull()
                    ?: throw CopiaInvalidaException(ErrorCopia.NO_ES_UNA_COPIA)
            return CopiaSeguridad(
                creada = Instant.EPOCH,
                jornadas =
                    List(n) {
                        Jornada(id = it + 1L, inicio = Instant.EPOCH, zonaInicio = ZoneId.of("UTC"), kmInicio = 0)
                    },
                ajustes = Ajustes(),
            )
        }
    }

    private val carpetas = FakeCarpetaCopias()
    private val backup = FakeBackup()

    private fun hacer(
        repo: FakeJornadaRepository,
        settings: FakeSettingsRepository,
    ) = HacerCopiaAutomatica(
        ExportarCopia(
            repo,
            FakeDescansoRepository(),
            FakeViajeRepository(),
            FakeGastoRepository(),
            settings,
            backup,
            reloj,
        ),
        backup,
        carpetas,
        settings,
        reloj,
    )

    private fun conCarpeta(jornadasUltima: Int? = null) =
        FakeSettingsRepository(Ajustes(copias = EstadoCopias(carpeta = carpeta, jornadasUltima = jornadasUltima)))

    @Test
    fun `guarda la de hoy, borra las de hace mas de 14 dias y apunta cuando`() =
        runTest {
            val archivos = carpetas.archivos(carpeta)
            archivos[nombreCopiaAutomatica(LocalDate.of(2026, 11, 16))] = "jornadas=1" // hace 13 días: se queda
            archivos[nombreCopiaAutomatica(LocalDate.of(2026, 11, 15))] = "jornadas=1" // hace 14 días: se borra
            archivos["otra-cosa.json"] = "x" // no es una copia automática: no se toca
            val settings = conCarpeta()

            val resultado = hacer(FakeJornadaRepository(jornadas(3)), settings)()

            assertEquals(ResultadoCopiaAutomatica.HECHA, resultado)
            assertEquals("jornadas=3", archivos["mi-tacografo-auto-2026-11-29.json"])
            assertEquals(
                setOf("mi-tacografo-auto-2026-11-29.json", "mi-tacografo-auto-2026-11-16.json", "otra-cosa.json"),
                archivos.keys,
            )
            val copias = settings.actuales.copias
            assertEquals(ahora, copias.ultimaAutomatica)
            assertEquals(ahora, copias.ultimaCopia)
            assertEquals(3, copias.jornadasUltima)
        }

    @Test
    fun `freno con menos de la mitad de jornadas que la ultima copia, salvo si se fuerza`() =
        runTest {
            val settings = conCarpeta(jornadasUltima = 10)
            val repo = FakeJornadaRepository(jornadas(4))

            assertEquals(ResultadoCopiaAutomatica.FRENADA, hacer(repo, settings)())
            assertTrue(settings.actuales.copias.frenada)
            assertTrue(carpetas.archivos(carpeta).isEmpty())

            assertEquals(ResultadoCopiaAutomatica.HECHA, hacer(repo, settings)(forzar = true))
            assertFalse(settings.actuales.copias.frenada)
            assertEquals(4, settings.actuales.copias.jornadasUltima)
        }

    @Test
    fun `la mitad justa no frena`() =
        runTest {
            val resultado = hacer(FakeJornadaRepository(jornadas(5)), conCarpeta(jornadasUltima = 10))()

            assertEquals(ResultadoCopiaAutomatica.HECHA, resultado)
        }

    @Test
    fun `sin carpeta, sin jornadas o sin poder escribir no se apunta nada`() =
        runTest {
            val sinCarpeta = FakeSettingsRepository()
            assertEquals(ResultadoCopiaAutomatica.APAGADA, hacer(FakeJornadaRepository(jornadas(2)), sinCarpeta)())

            val vacia = conCarpeta()
            assertEquals(ResultadoCopiaAutomatica.SIN_JORNADAS, hacer(FakeJornadaRepository(), vacia)())

            carpetas.fallar = true
            val rota = conCarpeta()
            assertEquals(ResultadoCopiaAutomatica.NO_SE_PUDO, hacer(FakeJornadaRepository(jornadas(2)), rota)())
            assertNull(rota.actuales.copias.ultimaAutomatica)
        }

    @Test
    fun `lista las copias de la mas nueva a la mas vieja con sus jornadas`() =
        runTest {
            val archivos = carpetas.archivos(carpeta)
            archivos[nombreCopiaAutomatica(LocalDate.of(2026, 11, 27))] = "jornadas=7"
            archivos[nombreCopiaAutomatica(LocalDate.of(2026, 11, 28))] = "roto"
            archivos["notas.txt"] = "hola"

            val lista = ListarCopiasAutomaticas(backup, carpetas, conCarpeta())()

            assertEquals(listOf(LocalDate.of(2026, 11, 28), LocalDate.of(2026, 11, 27)), lista.map { it.dia })
            assertEquals(listOf(null, 7), lista.map { it.jornadas })
        }

    @Test
    fun `restaurar no cambia la carpeta y mide el freno desde lo restaurado`() =
        runTest {
            val settings =
                FakeSettingsRepository(
                    Ajustes(copias = EstadoCopias(carpeta = carpeta, jornadasUltima = 50, frenada = true)),
                )
            val repo = FakeJornadaRepository()
            val gestor =
                GestorAvisos(
                    repo,
                    settings,
                    com.cristinachdr.mitacografo.domain.fake
                        .FakeAlarmScheduler(),
                    reloj,
                )
            val copia = CopiaSeguridad(creada = ahora, jornadas = jornadas(3), ajustes = Ajustes())

            RestaurarCopia(
                repo,
                FakeDescansoRepository(),
                FakeViajeRepository(),
                FakeGastoRepository(),
                settings,
                gestor,
            )(copia)

            assertEquals(EstadoCopias(carpeta = carpeta, jornadasUltima = 3), settings.actuales.copias)
        }

    @Test
    fun `nombres y recordatorio de 30 dias`() {
        assertEquals(LocalDate.of(2026, 11, 29), diaDeCopiaAutomatica("mi-tacografo-auto-2026-11-29.json"))
        assertNull(diaDeCopiaAutomatica("mi-tacografo-2026-11-29.json"))
        assertNull(diaDeCopiaAutomatica("mi-tacografo-auto-ayer.json"))

        val hace = { dias: Long -> ahora.minus(Duration.ofDays(dias)) }
        assertFalse(faltaCopia(EstadoCopias(), primeraJornada = null, ahora = ahora))
        assertFalse(faltaCopia(EstadoCopias(), primeraJornada = hace(29), ahora = ahora))
        assertTrue(faltaCopia(EstadoCopias(), primeraJornada = hace(30), ahora = ahora))
        assertFalse(faltaCopia(EstadoCopias(ultimaCopia = hace(2)), primeraJornada = hace(90), ahora = ahora))
        assertTrue(faltaCopia(EstadoCopias(ultimaCopia = hace(31)), primeraJornada = hace(90), ahora = ahora))
    }
}
