package com.cristinachdr.mitacografo.platform

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import androidx.core.content.edit
import java.util.Locale

/**
 * El idioma de la app (MT-34), sin tocar el del móvil.
 *
 * - En Android 13 o más, lo guarda el propio Android («idioma por app»): sale también en Ajustes del sistema →
 *   Apps → Mi Tacógrafo → Idioma, y Android vuelve a abrir la pantalla en el idioma nuevo.
 * - En Android 8 a 12 no existe: se guarda aquí y se aplica al arrancar ([envolver]) y al cambiarlo ([cambiar]).
 *
 * `null` = igual que el móvil.
 */
object IdiomaApp {
    /** Los idiomas que tiene la app (los de `res/xml/locales_config.xml`). */
    val DISPONIBLES = listOf("es", "uk")

    private const val PREFERENCIAS = "idioma_app"
    private const val CLAVE = "idioma"

    fun elegido(context: Context): String? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val locales = context.getSystemService(LocaleManager::class.java).applicationLocales
            if (locales.isEmpty) null else locales[0].language
        } else {
            guardado(context)
        }

    /** Cambia el idioma al momento; la pantalla se vuelve a abrir en el idioma nuevo. */
    fun cambiar(
        activity: Activity,
        idioma: String?,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            activity.getSystemService(LocaleManager::class.java).applicationLocales =
                if (idioma == null) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(idioma)
        } else {
            activity.applicationContext
                .getSharedPreferences(PREFERENCIAS, Context.MODE_PRIVATE)
                .edit { if (idioma == null) remove(CLAVE) else putString(CLAVE, idioma) }
            // Los textos que se sacan del contexto de la app (notificaciones, PDF, CSV) también cambian.
            aplicarALaApp(activity.applicationContext, idioma)
            activity.recreate()
        }
    }

    /** Para `attachBaseContext` de la app y de cada pantalla: en Android 8 a 12, el idioma elegido. */
    fun envolver(base: Context): Context {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return base
        val idioma = guardado(base) ?: return base
        val configuracion =
            Configuration(
                base.resources.configuration,
            ).apply { setLocale(Locale.forLanguageTag(idioma)) }
        return base.createConfigurationContext(configuracion)
    }

    private fun guardado(context: Context): String? =
        context
            .getSharedPreferences(PREFERENCIAS, Context.MODE_PRIVATE)
            .getString(CLAVE, null)
            ?.takeIf { it in DISPONIBLES }

    /** Solo Android 8 a 12: el contexto de la app no se puede volver a crear, así que se le cambia el idioma. */
    @Suppress("DEPRECATION")
    private fun aplicarALaApp(
        app: Context,
        idioma: String?,
    ) {
        val locale = idioma?.let(Locale::forLanguageTag) ?: Resources.getSystem().configuration.locales[0]
        Locale.setDefault(locale)
        val configuracion = Configuration(app.resources.configuration).apply { setLocale(locale) }
        app.resources.updateConfiguration(configuracion, app.resources.displayMetrics)
    }
}
