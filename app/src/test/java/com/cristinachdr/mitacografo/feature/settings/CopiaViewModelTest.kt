package com.cristinachdr.mitacografo.feature.settings

import com.cristinachdr.mitacografo.MainDispatcherRule
import com.cristinachdr.mitacografo.domain.fake.FakeAlarmScheduler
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
import com.cristinachdr.mitacografo.domain.port.BackupPort
import com.cristinachdr.mitacografo.domain.usecase.ExportarCopia
import com.cristinachdr.mitacografo.domain.usecase.GestorAvisos
import com.cristinachdr.mitacografo.domain.usecase.HacerCopiaAutomatica
import com.cristinachdr.mitacografo.domain.usecase.LeerCopia
import com.cristinachdr.mitacografo.domain.usecase.ListarCopiasAutomaticas
import com.cristinachdr.mitacografo.domain.usecase.RestaurarCopia
import com.cristinachdr.mitacografo.platform.ArchivosCopia
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import java.time.Clock
import java.time.LocalDateTime
import java.time.ZoneId

class CopiaViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val madrid = ZoneId.of("Europe/Madrid")
    private val reloj = Clock.fixed(LocalDateTime.of(2026, 11, 5, 10, 0).atZone(madrid).toInstant(), madrid)

    private fun jornada(id: Long) =
        Jornada(
            id = id,
            inicio = LocalDateTime.of(2026, 11, id.toInt(), 6, 0).atZone(madrid).toInstant(),
            zonaInicio = madrid,
            kmInicio = 1_000,
            fin = LocalDateTime.of(2026, 11, id.toInt(), 17, 0).atZone(madrid).toInstant(),
            zonaFin = madrid,
            kmFin = 1_500,
        )

    /** Formato falso: el "archivo" es un número que apunta a la copia guardada en memoria. */
    private class FakeBackup : BackupPort {
        val copias = mutableListOf<CopiaSeguridad>()

        override fun codificar(copia: CopiaSeguridad): String {
            copias += copia
            return (copias.size - 1).toString()
        }

        override fun decodificar(texto: String): CopiaSeguridad =
            texto.toIntOrNull()?.let { copias.getOrNull(it) }
                ?: throw CopiaInvalidaException(ErrorCopia.NO_ES_UNA_COPIA)
    }

    /** Carpeta falsa: un mapa de "rutas" a contenido. */
    private class FakeArchivos : ArchivosCopia {
        val archivos = mutableMapOf<String, String>()

        override suspend fun escribir(
            destino: String,
            texto: String,
        ) {
            if (destino.startsWith("solo-lectura")) throw IOException("No se puede escribir")
            archivos[destino] = texto
        }

        override suspend fun leer(origen: String): String = archivos[origen] ?: throw IOException("No existe")
    }

    private val backup = FakeBackup()
    private val archivos = FakeArchivos()
    private val carpetas = FakeCarpetaCopias()

    private fun viewModel(
        repo: FakeJornadaRepository,
        settings: FakeSettingsRepository = FakeSettingsRepository(),
    ): CopiaViewModel {
        val gestor = GestorAvisos(repo, settings, FakeAlarmScheduler(), reloj)
        val descansos = FakeDescansoRepository()
        val exportar =
            ExportarCopia(repo, descansos, FakeViajeRepository(), FakeGastoRepository(), settings, backup, reloj)
        return CopiaViewModel(
            exportar,
            LeerCopia(backup),
            RestaurarCopia(repo, descansos, FakeViajeRepository(), FakeGastoRepository(), settings, gestor),
            HacerCopiaAutomatica(exportar, backup, carpetas, settings, reloj),
            ListarCopiasAutomaticas(backup, carpetas, settings),
            repo,
            settings,
            archivos,
            carpetas,
            reloj,
        )
    }

    @Test
    fun `el nombre propuesto lleva la fecha`() {
        assertEquals("mi-tacografo-2026-11-05.json", viewModel(FakeJornadaRepository()).nombreArchivo())
    }

    @Test
    fun `guardar escribe la copia en el archivo elegido`() {
        val vm = viewModel(FakeJornadaRepository(listOf(jornada(2), jornada(3))))

        vm.onGuardarEn("content://descargas/copia.json")

        assertEquals(MensajeCopia.Guardada, vm.uiState.value.mensaje)
        // Cuenta para el recordatorio de 30 días (MT-61).
        assertEquals(reloj.instant(), vm.uiState.value.automatica.ultimaCopia)
        val guardada = backup.decodificar(archivos.archivos.getValue("content://descargas/copia.json"))
        assertEquals(2, guardada.jornadas.size)
        assertFalse(vm.uiState.value.trabajando)
    }

    @Test
    fun `si no se puede escribir se dice`() {
        val vm = viewModel(FakeJornadaRepository())

        vm.onGuardarEn("solo-lectura/copia.json")

        assertEquals(MensajeCopia.NoSePudoGuardar, vm.uiState.value.mensaje)
    }

    @Test
    fun `restaurar pide confirmacion con el resumen y despues reemplaza los datos`() {
        archivos.archivos["copia"] =
            backup.codificar(
                CopiaSeguridad(reloj.instant(), listOf(jornada(2), jornada(3)), Ajustes(paisEmpresa = "ES")),
            )
        val repo = FakeJornadaRepository(listOf(jornada(4)))
        val settings = FakeSettingsRepository()
        val vm = viewModel(repo, settings)

        vm.onAbrir("copia")

        // Todavía no se ha tocado nada: solo se enseña el resumen.
        assertEquals(
            2,
            vm.uiState.value.porRestaurar
                ?.jornadas
                ?.size,
        )
        assertEquals(1, vm.uiState.value.jornadasActuales)
        assertEquals(listOf(jornada(4)), repo.guardadas)

        vm.onConfirmarRestaurar()

        assertEquals(listOf(jornada(2), jornada(3)), repo.guardadas)
        assertEquals("ES", settings.actuales.paisEmpresa)
        assertEquals(MensajeCopia.Restaurada, vm.uiState.value.mensaje)
        assertNull(vm.uiState.value.porRestaurar)
    }

    @Test
    fun `cancelar no cambia nada`() {
        archivos.archivos["copia"] = backup.codificar(CopiaSeguridad(reloj.instant(), emptyList(), Ajustes()))
        val repo = FakeJornadaRepository(listOf(jornada(4)))
        val vm = viewModel(repo)

        vm.onAbrir("copia")
        vm.onCancelarRestaurar()

        assertNull(vm.uiState.value.porRestaurar)
        assertEquals(listOf(jornada(4)), repo.guardadas)
    }

    @Test
    fun `un archivo que no es una copia se dice y no se toca nada`() {
        archivos.archivos["foto.jpg"] = "no soy una copia"
        val repo = FakeJornadaRepository(listOf(jornada(4)))
        val vm = viewModel(repo)

        vm.onAbrir("foto.jpg")
        vm.onAbrir("no-existe")

        assertEquals(MensajeCopia.NoSePudoLeer, vm.uiState.value.mensaje)
        vm.onAbrir("foto.jpg")
        assertEquals(MensajeCopia.NoValida(ErrorCopia.NO_ES_UNA_COPIA), vm.uiState.value.mensaje)
        assertNull(vm.uiState.value.porRestaurar)
        assertEquals(listOf(jornada(4)), repo.guardadas)
    }

    @Test
    fun `elegir carpeta guarda el permiso y hace la primera copia, y apagar lo suelta`() {
        val settings = FakeSettingsRepository()
        val vm = viewModel(FakeJornadaRepository(listOf(jornada(2), jornada(3))), settings)

        vm.onCarpetaElegida("content://arbol/Copias")

        assertEquals(MensajeCopia.AutomaticaHecha, vm.uiState.value.mensaje)
        assertEquals("Copias", vm.uiState.value.nombreCarpeta)
        assertTrue("content://arbol/Copias" in carpetas.conAcceso)
        assertEquals(setOf("mi-tacografo-auto-2026-11-05.json"), carpetas.archivos("content://arbol/Copias").keys)
        assertEquals(2, settings.actuales.copias.jornadasUltima)

        vm.onApagarAutomatica()

        assertNull(settings.actuales.copias.carpeta)
        assertTrue(carpetas.conAcceso.isEmpty())
    }

    @Test
    fun `restaurar una copia automatica de la lista`() {
        val carpeta = "content://arbol/Copias"
        carpetas.archivos(carpeta)["mi-tacografo-auto-2026-11-04.json"] =
            backup.codificar(CopiaSeguridad(reloj.instant(), listOf(jornada(1), jornada(2), jornada(3)), Ajustes()))
        val repo = FakeJornadaRepository(listOf(jornada(4)))
        val vm = viewModel(repo, FakeSettingsRepository(Ajustes(copias = EstadoCopias(carpeta = carpeta))))

        vm.onVerCopiasAutomaticas()
        val lista =
            vm.uiState.value.copiasGuardadas
                .orEmpty()
        assertEquals(listOf(3), lista.map { it.jornadas })

        vm.onElegirCopiaAutomatica(lista.single())
        assertNull(vm.uiState.value.copiasGuardadas)
        vm.onConfirmarRestaurar()

        assertEquals(listOf(jornada(1), jornada(2), jornada(3)), repo.guardadas)
    }

    @Test
    fun `copiar como texto y restaurar desde el texto pegado`() {
        val settings = FakeSettingsRepository()
        val vm = viewModel(FakeJornadaRepository(listOf(jornada(2))), settings)

        vm.onCopiarTexto()
        val texto = vm.uiState.value.textoParaCopiar
        vm.onTextoCopiado()

        assertEquals(MensajeCopia.TextoCopiado, vm.uiState.value.mensaje)
        assertNull(vm.uiState.value.textoParaCopiar)
        assertEquals(reloj.instant(), settings.actuales.copias.ultimaCopia)

        vm.onRestaurarTexto("  $texto\n")
        assertEquals(
            1,
            vm.uiState.value.porRestaurar
                ?.jornadas
                ?.size,
        )
        vm.onCancelarRestaurar()

        vm.onRestaurarTexto(null)
        assertEquals(MensajeCopia.NoValida(ErrorCopia.NO_ES_UNA_COPIA), vm.uiState.value.mensaje)
    }
}
