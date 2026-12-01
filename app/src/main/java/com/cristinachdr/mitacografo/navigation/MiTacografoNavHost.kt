package com.cristinachdr.mitacografo.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.cristinachdr.mitacografo.R
import com.cristinachdr.mitacografo.feature.editday.EditarJornadaScreen
import com.cristinachdr.mitacografo.feature.history.HistoryScreen
import com.cristinachdr.mitacografo.feature.home.HomeScreen
import com.cristinachdr.mitacografo.feature.report.InformeSemanaScreen
import com.cristinachdr.mitacografo.feature.rests.DescansosScreen
import com.cristinachdr.mitacografo.feature.rests.EditarDescansoScreen
import com.cristinachdr.mitacografo.feature.salary.SalarioScreen
import com.cristinachdr.mitacografo.feature.settings.SettingsScreen
import com.cristinachdr.mitacografo.feature.stats.StatsScreen
import com.cristinachdr.mitacografo.feature.trips.EditarViajeScreen
import com.cristinachdr.mitacografo.feature.trips.TripsScreen
import com.cristinachdr.mitacografo.ui.theme.AzulLogo
import com.cristinachdr.mitacografo.ui.theme.SobreAzul
import com.cristinachdr.mitacografo.ui.theme.coloresPestanas
import kotlin.reflect.KClass

/**
 * Pestañas de la barra inferior, en el orden de la app que se hizo el conductor (MT-51): lo de cada día
 * (Inicio), los viajes, lo que gana (Salario, como en su app), los descansos y lo pasado (Historial, con el
 * Resumen dentro).
 */
private enum class Pestana(
    val ruta: Any,
    val clase: KClass<*>,
    @StringRes val titulo: Int,
    val icono: ImageVector? = null,
    @DrawableRes val dibujo: Int? = null,
) {
    INICIO(RutaInicio, RutaInicio::class, R.string.nav_inicio, icono = Icons.Filled.Home),
    VIAJES(RutaViajes, RutaViajes::class, R.string.nav_viajes, icono = Icons.Filled.Place),
    SALARIO(RutaSalario, RutaSalario::class, R.string.nav_salario, dibujo = R.drawable.ic_salario),
    DESCANSO(RutaDescansos, RutaDescansos::class, R.string.nav_descanso, dibujo = R.drawable.ic_descanso),
    HISTORIAL(RutaHistorial, RutaHistorial::class, R.string.nav_historial, icono = Icons.AutoMirrored.Filled.List),
}

/** El icono de la pestaña: uno de Material o, para Descanso, la cama de la app. */
@Composable
private fun Pestana.pintor(): Painter = dibujo?.let { painterResource(it) } ?: rememberVectorPainter(icono!!)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MiTacografoNavHost(modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    val entradaActual by navController.currentBackStackEntryAsState()
    val destinoActual = entradaActual?.destination

    val pestanaActual =
        Pestana.entries.firstOrNull { pestana ->
            destinoActual?.hierarchy?.any { it.hasRoute(pestana.clase) } == true
        }
    // Las pantallas que no son pestañas (Ajustes, formularios…) tienen flecha atrás y no muestran la barra inferior.
    val pantallaSecundaria = destinoActual != null && pestanaActual == null
    val tituloSecundaria =
        when {
            destinoActual?.hasRoute(RutaJornada::class) == true -> {
                val nueva = entradaActual?.toRoute<RutaJornada>()?.id == 0L
                if (nueva) R.string.editar_titulo_nueva else R.string.editar_titulo
            }

            destinoActual?.hasRoute(RutaResumen::class) == true -> {
                R.string.nav_resumen
            }

            destinoActual?.hasRoute(RutaViaje::class) == true -> {
                val nuevo = entradaActual?.toRoute<RutaViaje>()?.id == 0L
                if (nuevo) R.string.viaje_titulo_nuevo else R.string.viaje_titulo
            }

            destinoActual?.hasRoute(RutaInforme::class) == true -> {
                R.string.informe_titulo
            }

            destinoActual?.hasRoute(RutaDescanso::class) == true -> {
                val nuevo = entradaActual?.toRoute<RutaDescanso>()?.id == 0L
                if (nuevo) R.string.descanso_titulo_nuevo else R.string.descanso_titulo
            }

            else -> {
                R.string.nav_ajustes
            }
        }

    fun irA(pestana: Pestana) {
        navController.navigate(pestana.ruta) {
            // Comportamiento estándar de pestañas: no apilar pantallas y conservar el estado de cada una.
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    // En horizontal (pantalla baja) las pestañas van a un lado: abajo se comían casi media pantalla (MT-38).
    val apaisado = LocalConfiguration.current.screenHeightDp < ALTO_MINIMO_BARRA_ABAJO
    val conPestanas = !pantallaSecundaria

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(
                            pestanaActual?.titulo ?: if (pantallaSecundaria) tituloSecundaria else R.string.app_name,
                        ),
                    )
                },
                navigationIcon = {
                    if (pantallaSecundaria) {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.accion_volver),
                            )
                        }
                    } else {
                        LogoApp(Modifier.padding(start = 12.dp, end = 4.dp))
                    }
                },
                actions = {
                    if (!pantallaSecundaria) {
                        IconButton(onClick = { navController.navigate(RutaAjustes) { launchSingleTop = true } }) {
                            Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.nav_ajustes))
                        }
                    }
                },
                // Azul del fondo del icono en los dos temas: el logo de la izquierda se funde con la barra.
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = AzulLogo,
                        titleContentColor = SobreAzul,
                        navigationIconContentColor = SobreAzul,
                        actionIconContentColor = SobreAzul,
                    ),
            )
        },
        bottomBar = {
            if (conPestanas && !apaisado) {
                NavigationBar {
                    Pestana.entries.forEach { pestana ->
                        NavigationBarItem(
                            selected = pestana == pestanaActual,
                            onClick = { irA(pestana) },
                            icon = { Icon(pestana.pintor(), contentDescription = null) },
                            // Con cinco pestañas, en ucraniano «Відпочинок» no cabe: la letra se encoge un poco
                            // en vez de partirse en dos líneas.
                            label = {
                                Text(
                                    stringResource(pestana.titulo),
                                    maxLines = 1,
                                    softWrap = false,
                                    autoSize =
                                        TextAutoSize.StepBased(
                                            minFontSize = 9.sp,
                                            maxFontSize = MaterialTheme.typography.labelMedium.fontSize,
                                        ),
                                )
                            },
                            colors =
                                NavigationBarItemDefaults.colors(
                                    selectedIconColor = coloresPestanas().iconoActiva,
                                    selectedTextColor = coloresPestanas().textoActiva,
                                    indicatorColor = coloresPestanas().activa,
                                ),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Row(Modifier.padding(innerPadding).consumeWindowInsets(innerPadding)) {
            if (conPestanas && apaisado) BarraLateral(pestanaActual, ::irA)
            // En una tablet o en horizontal el contenido no se estira de lado a lado: líneas cortas, centrado.
            Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
                Pantallas(navController, Modifier.widthIn(max = ANCHO_MAXIMO).fillMaxSize())
            }
        }
    }
}

/** Las pestañas en un lado, para la pantalla en horizontal. */
@Composable
private fun BarraLateral(
    actual: Pestana?,
    onPestana: (Pestana) -> Unit,
) {
    NavigationRail {
        Pestana.entries.forEach { pestana ->
            NavigationRailItem(
                selected = pestana == actual,
                onClick = { onPestana(pestana) },
                icon = { Icon(pestana.pintor(), contentDescription = null) },
                label = { Text(stringResource(pestana.titulo), maxLines = 1) },
                colors =
                    NavigationRailItemDefaults.colors(
                        selectedIconColor = coloresPestanas().iconoActiva,
                        selectedTextColor = coloresPestanas().textoActiva,
                        indicatorColor = coloresPestanas().activa,
                    ),
            )
        }
    }
}

private const val ALTO_MINIMO_BARRA_ABAJO = 480
private val ANCHO_MAXIMO = 720.dp

@Composable
private fun Pantallas(
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = RutaInicio,
        // Lo que ya ocupa la barra de abajo no se vuelve a sumar al hueco del teclado (imePadding, MT-63).
        modifier = modifier,
    ) {
        composable<RutaInicio> {
            HomeScreen(
                onAjustes = { navController.navigate(RutaAjustes) { launchSingleTop = true } },
                onAnadirJornada = { navController.navigate(RutaJornada()) },
                onInforme = { navController.navigate(RutaInforme(it.toString())) },
            )
        }
        composable<RutaHistorial> {
            HistoryScreen(
                onJornada = { navController.navigate(RutaJornada(it)) },
                onSemana = { navController.navigate(RutaInforme(it.toString())) },
                onResumen = { navController.navigate(RutaResumen) { launchSingleTop = true } },
            )
        }
        composable<RutaInforme> { InformeSemanaScreen() }
        composable<RutaViajes> {
            TripsScreen(
                onViaje = { navController.navigate(RutaViaje(it)) },
                onNuevo = { navController.navigate(RutaViaje()) },
            )
        }
        composable<RutaViaje> {
            EditarViajeScreen(
                onJornada = { navController.navigate(RutaJornada(it)) },
                onCerrar = { navController.popBackStack() },
            )
        }
        composable<RutaResumen> { StatsScreen() }
        composable<RutaSalario> { SalarioScreen() }
        composable<RutaAjustes> { SettingsScreen(onAnadirDescanso = { navController.navigate(RutaDescanso()) }) }
        composable<RutaJornada> { EditarJornadaScreen(onTerminado = { navController.popBackStack() }) }
        composable<RutaDescansos> {
            DescansosScreen(
                onDescanso = { navController.navigate(RutaDescanso(it)) },
                onNuevo = { navController.navigate(RutaDescanso()) },
            )
        }
        composable<RutaDescanso> { EditarDescansoScreen(onCerrar = { navController.popBackStack() }) }
    }
}

/**
 * El icono de la app, cuadrado con las esquinas un poco redondeadas, a la izquierda del título.
 *
 * Se usa la capa de primer plano del icono (el icono adaptable de `mipmap` no se puede pintar
 * en Compose). El dibujo ocupa el centro de esa capa, así que se amplía y se recorta.
 * Es decorativo: el título de al lado ya dice dónde se está.
 */
@Composable
private fun LogoApp(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.ic_launcher_foreground),
        contentDescription = null,
        modifier =
            modifier
                .size(36.dp)
                .clip(RoundedCornerShape(8.dp))
                .graphicsLayer {
                    scaleX = 1.45f
                    scaleY = 1.45f
                },
    )
}
