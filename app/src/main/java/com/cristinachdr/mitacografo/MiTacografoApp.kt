package com.cristinachdr.mitacografo

import android.app.Application
import android.content.Context
import com.cristinachdr.mitacografo.platform.IdiomaApp
import com.cristinachdr.mitacografo.platform.Notificaciones
import dagger.hilt.android.HiltAndroidApp

/**
 * Punto de entrada de la aplicación. `@HiltAndroidApp` genera el contenedor
 * de dependencias (equivalente al ApplicationContext de Spring).
 */
@HiltAndroidApp
class MiTacografoApp : Application() {
    /** En Android 8 a 12, el idioma elegido en Ajustes (MT-34); desde Android 13 lo hace el sistema. */
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(IdiomaApp.envolver(base))
    }

    override fun onCreate() {
        super.onCreate()
        Notificaciones.crearCanal(this)
    }
}
