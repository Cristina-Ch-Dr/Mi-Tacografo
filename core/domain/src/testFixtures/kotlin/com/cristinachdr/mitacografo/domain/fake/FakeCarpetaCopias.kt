package com.cristinachdr.mitacografo.domain.fake

import com.cristinachdr.mitacografo.domain.port.CarpetaCopias
import java.io.IOException

/** Carpetas en memoria para los tests: carpeta → (nombre → contenido). */
class FakeCarpetaCopias : CarpetaCopias {
    val carpetas = mutableMapOf<String, MutableMap<String, String>>()

    /** Carpetas con permiso conservado. */
    val conAcceso = mutableSetOf<String>()

    /** Si es `true`, escribir falla (como si se hubiera borrado la carpeta). */
    var fallar = false

    fun archivos(carpeta: String): MutableMap<String, String> = carpetas.getOrPut(carpeta) { mutableMapOf() }

    override fun conservarAcceso(carpeta: String) {
        conAcceso += carpeta
    }

    override fun soltarAcceso(carpeta: String) {
        conAcceso -= carpeta
    }

    override fun nombre(carpeta: String): String = carpeta.substringAfterLast('/')

    override suspend fun listar(carpeta: String): List<String> {
        if (fallar) throw IOException("Sin carpeta")
        return archivos(carpeta).keys.toList()
    }

    override suspend fun escribir(
        carpeta: String,
        nombre: String,
        texto: String,
    ) {
        if (fallar) throw IOException("Sin carpeta")
        archivos(carpeta)[nombre] = texto
    }

    override suspend fun leer(
        carpeta: String,
        nombre: String,
    ): String = archivos(carpeta)[nombre] ?: throw IOException("No existe")

    override suspend fun borrar(
        carpeta: String,
        nombre: String,
    ) {
        archivos(carpeta).remove(nombre)
    }
}
