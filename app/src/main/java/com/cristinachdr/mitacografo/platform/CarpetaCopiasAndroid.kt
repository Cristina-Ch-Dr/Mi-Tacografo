package com.cristinachdr.mitacografo.platform

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.core.net.toUri
import com.cristinachdr.mitacografo.domain.port.CarpetaCopias
import com.cristinachdr.mitacografo.domain.usecase.HacerCopiaAutomatica
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * La carpeta de la copia automática con el «Storage Access Framework» de Android: el conductor la elige una vez
 * (Documentos, Descargas o una de Drive) y la app no necesita permisos de almacenamiento ni de internet.
 */
class CarpetaCopiasAndroid
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val archivos: ArchivosCopia,
    ) : CarpetaCopias {
        private val resolver get() = context.contentResolver

        override fun conservarAcceso(carpeta: String) {
            resolver.takePersistableUriPermission(carpeta.toUri(), PERMISOS)
        }

        override fun soltarAcceso(carpeta: String) {
            // Si ya no lo tenía (se borró la carpeta), no pasa nada.
            runCatching { resolver.releasePersistableUriPermission(carpeta.toUri(), PERMISOS) }
        }

        /** «primary:Documents/Copias» → «Documents/Copias». */
        override fun nombre(carpeta: String): String {
            val id = runCatching { DocumentsContract.getTreeDocumentId(carpeta.toUri()) }.getOrNull() ?: return carpeta
            return id.substringAfter(':').ifBlank { id }
        }

        override suspend fun listar(carpeta: String): List<String> = hijos(carpeta).keys.toList()

        override suspend fun escribir(
            carpeta: String,
            nombre: String,
            texto: String,
        ) {
            val destino = hijos(carpeta)[nombre]?.let { documento(carpeta, it) } ?: crear(carpeta, nombre)
            seguro { archivos.escribir(destino.toString(), texto) }
        }

        override suspend fun leer(
            carpeta: String,
            nombre: String,
        ): String {
            val id = hijos(carpeta)[nombre] ?: throw IOException("No existe $nombre")
            return seguro { archivos.leer(documento(carpeta, id).toString()) }
        }

        override suspend fun borrar(
            carpeta: String,
            nombre: String,
        ) {
            val id = hijos(carpeta)[nombre] ?: return
            withContext(Dispatchers.IO) {
                seguro { DocumentsContract.deleteDocument(resolver, documento(carpeta, id)) }
            }
        }

        /** Los archivos de la carpeta: nombre → id del documento. */
        private suspend fun hijos(carpeta: String): Map<String, String> =
            withContext(Dispatchers.IO) {
                seguro {
                    val arbol = carpeta.toUri()
                    val uri =
                        DocumentsContract.buildChildDocumentsUriUsingTree(
                            arbol,
                            DocumentsContract.getTreeDocumentId(arbol),
                        )
                    val columnas =
                        arrayOf(
                            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                        )
                    val cursor = resolver.query(uri, columnas, null, null, null) ?: throw IOException("Sin carpeta")
                    cursor.use {
                        buildMap {
                            while (it.moveToNext()) {
                                val nombre = it.getString(1) ?: continue
                                put(nombre, it.getString(0))
                            }
                        }
                    }
                }
            }

        private fun documento(
            carpeta: String,
            id: String,
        ): Uri = DocumentsContract.buildDocumentUriUsingTree(carpeta.toUri(), id)

        private suspend fun crear(
            carpeta: String,
            nombre: String,
        ): Uri =
            withContext(Dispatchers.IO) {
                seguro {
                    val arbol = carpeta.toUri()
                    val padre =
                        DocumentsContract.buildDocumentUriUsingTree(
                            arbol,
                            DocumentsContract.getTreeDocumentId(arbol),
                        )
                    DocumentsContract.createDocument(resolver, padre, "application/json", nombre)
                        ?: throw IOException("No se pudo crear $nombre")
                }
            }

        private companion object {
            const val PERMISOS = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        }
    }

/**
 * Si el conductor borra la carpeta o Android retira el permiso, salta un `SecurityException` o un
 * `IllegalArgumentException`: aquí se convierten en [IOException], que es lo que espera el dominio.
 */
private inline fun <T> seguro(accion: () -> T): T =
    try {
        accion()
    } catch (e: SecurityException) {
        throw IOException(e)
    } catch (e: IllegalArgumentException) {
        throw IOException(e)
    } catch (e: IllegalStateException) {
        throw IOException(e)
    }

/**
 * La copia automática se hace al salir de la app (MT-61): así la de hoy siempre lleva lo último que se apuntó.
 * Va en su propio ámbito para que termine aunque se cierre la pantalla.
 */
@Singleton
class CopiaAlSalir
    @Inject
    constructor(
        private val hacerCopia: HacerCopiaAutomatica,
    ) {
        private val ambito = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        fun lanzar() {
            ambito.launch { hacerCopia() }
        }
    }
