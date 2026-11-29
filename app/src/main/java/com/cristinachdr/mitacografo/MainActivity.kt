package com.cristinachdr.mitacografo

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.cristinachdr.mitacografo.navigation.MiTacografoNavHost
import com.cristinachdr.mitacografo.platform.CopiaAlSalir
import com.cristinachdr.mitacografo.platform.IdiomaApp
import com.cristinachdr.mitacografo.ui.theme.MiTacografoTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var copiaAlSalir: CopiaAlSalir

    /** En Android 8 a 12, el idioma elegido en Ajustes (MT-34). */
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(IdiomaApp.envolver(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Pantalla de carga con el icono y el nombre (tema Theme.MiTacografo.Arranque).
        installSplashScreen()
        super.onCreate(savedInstanceState)
        // Obligatorio en Android 15+; lo activamos desde el principio (espec. §3.1).
        // Iconos de la barra de estado siempre blancos: van sobre la barra superior azul del logo.
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        setContent {
            MiTacografoTheme {
                MiTacografoNavHost()
            }
        }
    }

    /** Al salir de la app (o apagar la pantalla), la copia automática de hoy (MT-61), si está encendida. */
    override fun onStop() {
        super.onStop()
        copiaAlSalir.lanzar()
    }
}
