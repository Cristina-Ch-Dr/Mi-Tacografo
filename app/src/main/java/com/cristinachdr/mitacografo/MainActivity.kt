package com.cristinachdr.mitacografo

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cristinachdr.mitacografo.feature.welcome.BienvenidaScreen
import com.cristinachdr.mitacografo.feature.welcome.BienvenidaViewModel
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

    private val bienvenida: BienvenidaViewModel by viewModels()

    /** En Android 8 a 12, el idioma elegido en Ajustes (MT-34). */
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(IdiomaApp.envolver(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Pantalla de carga con el icono y el nombre (tema Theme.MiTacografo.Arranque).
        // La pantalla de carga sigue hasta saber si hay que enseñar la bienvenida (MT-36), para que no parpadee.
        installSplashScreen().setKeepOnScreenCondition { bienvenida.mostrar.value == null }
        super.onCreate(savedInstanceState)
        // Obligatorio en Android 15+; lo activamos desde el principio (espec. §3.1).
        // Iconos de la barra de estado siempre blancos: van sobre la barra superior azul del logo.
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        setContent {
            MiTacografoTheme {
                val mostrar by bienvenida.mostrar.collectAsStateWithLifecycle()
                when (mostrar) {
                    true -> BienvenidaScreen(bienvenida)
                    false -> MiTacografoNavHost()
                    null -> Unit
                }
            }
        }
    }

    /** Al salir de la app (o apagar la pantalla), la copia automática de hoy (MT-61), si está encendida. */
    override fun onStop() {
        super.onStop()
        copiaAlSalir.lanzar()
    }
}
