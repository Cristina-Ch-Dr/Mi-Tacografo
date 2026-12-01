# Mi Tacógrafo — Planificación Kanban

> Las tarjetas están **en orden de ejecución**: se coge siempre la primera de «Por hacer» cuyas dependencias estén hechas.
> Cada tarjeta = 1 rama `feature/MT-xx-…` = 1 PR = 1 commit en `develop` (squash). Referencias técnicas en [ESPECIFICACION.md](ESPECIFICACION.md).
> Desde MT-09 cada tarjeta es una **funcionalidad completa** (dominio + datos + pantalla + tests), no una capa suelta. Las tarjetas absorbidas conservan su número entre paréntesis para no perder la trazabilidad.
> Se puede pasar tal cual a **GitHub Projects** (1 tarjeta = 1 issue, etiqueta = épica, milestone = hito).

## Tablero

| 📥 Backlog | 📋 Por hacer | 🔨 En curso | 👀 Revisión | ✅ Hecho |
|---|---|---|---|---|
| E5 – E9 | MT-39 | — | — | MT-01 … MT-18, MT-20, MT-22, MT-24, MT-27 … MT-30, MT-32, MT-33, MT-33B, MT-34 (falta la revisión del ucraniano por el conductor), MT-36, MT-38 (falta el APK en un móvil limpio), MT-40 (falta el CV y LinkedIn), MT-41 … MT-63 (MT-50 dentro de MT-53) · **v0.5.0 publicada** |

**Límite WIP:** 1 tarjeta en curso y 1 en revisión.
**Definición de Hecho (DoD):** compila · tests en verde · ktlint y Android Lint sin errores · textos en `strings.xml` (ES y UK) · probado en el móvil o el emulador · PR fusionado en `develop`.

## Hitos

| Hito | Contenido | Estimación acumulada | Resultado |
|---|---|---|---|
| **v0.1 — Adiós libreta** | E0 + E1 | ~16–24 h | El conductor ya registra jornadas, km y avisos en su móvil. |
| **v0.2 — Viajes y descansos** | E2 + E3 | ~26–38 h | Viajes, descansos registrados y clasificados. |
| **v0.3 — Reglamento** | E4 | ~42–58 h | Motor 561/2006 (nacional e internacional) con «No verificado» y tests. |
| **v1.0 — Completa** | E5 + E6 + E7 | ~56–80 h | Estadísticas, CSV y PDF, ucraniano revisado, pulido tras el uso real. |

Leyenda de tamaño: **S** ≤ 1 h · **M** 1–3 h · **L** 3–5 h · **XL** > 5 h.

**Tamaño máximo de una tarjeta:** lo que se pueda revisar con calma en un PR (unos 15–20 archivos). Si una crece más, se divide.

---

## E0 · Preparación (Sprint 0)

### MT-01 · Entorno y decisiones previas · S
- [x] Instalar Android Studio (estable) y crear un emulador.
- [ ] Activar las opciones de desarrollador y la depuración USB en el móvil del conductor, y anotar su versión de Android (→ D-5).
- [ ] Crear 3 emuladores: **API 26** (mínima), **API 33** (como el móvil del conductor) y la última estable (espec. §3.1).
  - Hechos API 36 y **API 33** (el APK de la v0.1.0 probado ahí). Falta el de API 26.
- [x] Decidir el `applicationId` (D-6): `com.cristinachdr.mitacografo`. (D-7 está resuelto: transporte internacional y nacional.)

### MT-02 · Repositorio y Gitflow · S
- [x] Repo público en GitHub con `main` y `develop`.
- [ ] Rama por defecto `develop` (ahora es `main`) y protección de ramas: PR + CI obligatoria.
- [x] `.gitignore` de Android, licencia (MIT) y README básico.
- [x] Añadir `docs/ESPECIFICACION.md` y `docs/KANBAN.md`.
- [ ] Crear las issues y el Project (opcional: el tablero vive en este archivo).
- **Criterio:** se puede abrir un PR contra `develop`.

### MT-03 · Esqueleto multimódulo · M · deps: MT-02
- [x] Proyecto «Empty Compose Activity», Kotlin DSL y `libs.versions.toml`.
- [x] Módulos `:app`, `:core:domain` (plugin `kotlin("jvm")`) y `:core:data` (Android library).
- [x] Dependencias: app → domain y data; data → domain.
- [x] `minSdk = 26` y `targetSdk`/`compileSdk` en la última versión estable.
- [x] `enableEdgeToEdge()` desde el principio (obligatorio en Android 15+).
- **Criterio:** `./gradlew build` en verde y la app muestra «Hola» en el móvil del conductor **y** en el emulador más reciente.

### MT-04 · Hilt + tema + navegación base · M · deps: MT-03
- [x] Hilt (`@HiltAndroidApp`, `@AndroidEntryPoint`).
- [x] Tema Material 3 claro y oscuro, tipografía grande y componente `BigButton`.
- [x] NavHost con barra inferior (Inicio · Historial · Viajes · Resumen) y pantallas vacías.
- **Criterio:** se navega entre 4 pantallas vacías.

### MT-05 · Calidad y CI · M · deps: MT-03
- [x] ktlint (estilo oficial + reglas de Compose) configurado; `.editorconfig`. ~~detekt~~ descartado (incompatible con JDK 25; ver espec. §3).
- [x] JUnit 5 en `:core:domain` con un test de ejemplo (hecho en MT-03).
- [x] `.github/workflows/ci.yml`: `ktlintCheck`, tests, `lintDebug` y `assembleDebug`.
- **Criterio:** el PR muestra el check verde.

### MT-06 · Firma y release · M · deps: MT-05
- [x] Generar el keystore y **guardarlo en 2 sitios seguros fuera del repo**.
- [x] `release.yml` con tag `v*` → APK firmado en la Release (PR #5). La firma se lee de variables de entorno o de `keystore.properties` (ignorado por git).
  - Probado en local con una clave de prueba: el APK release (R8) arranca, guarda jornadas y hace y restaura la copia JSON.
- [x] Secrets en GitHub: `MT_KEYSTORE_BASE64`, `MT_KEYSTORE_PASSWORD`, `MT_KEY_ALIAS` y `MT_KEY_PASSWORD`.
- [x] Tag `v0.1.0` en `main` → el workflow publica la Release con el APK firmado (5 nov 2026).
  - Antes hubo que fusionar `main` en `develop` con `-s ours` (PR #15): la PR #6 se había fusionado directamente en `main`.
  - El APK es el de la Release, firmado con el keystore de verdad, y está probado en API 33: arranca, pide notificaciones y el aviso de 12 h 30 salta a su hora con la app en segundo plano.
- **Criterio:** el APK firmado se instala desde la Release.

---

## E1 · MVP: jornada y avisos → **v0.1**

### MT-07 · Modelo de dominio Jornada + puertos · M · deps: MT-03
- [x] `Jornada`, `Clock`, `JornadaRepository`, `SettingsRepository` y `AlarmScheduler` (interfaces).
  - Como `Clock` se usa `java.time.Clock` (JDK puro, `Clock.fixed` en los tests): no hace falta una interfaz propia.
- [x] Tests de `kmRecorridos` y de duración con cambio de hora y zonas distintas (T18, T19).
- [x] `calcularAvisos`: horas de los avisos a partir del inicio, sin los desactivados ni los ya pasados.

### MT-08 · Room: base de datos y Jornada · M · deps: MT-07
- [x] `AppDatabase` v1, `JornadaEntity`, `JornadaDao` (Flow), conversores `Instant`/`ZoneId` y mappers.
  - La entidad solo usa tipos simples (epoch ms, nombre de zona, minutos) y la conversión está en `JornadaMapper.kt`, sin `TypeConverter`.
  - `viaje_id` todavía sin clave ajena: se añade con la tabla `viaje` (MT-18).
- [x] `exportSchema = true` (carpeta `core/data/schemas/` en git).
- [x] Test del DAO in-memory (Robolectric, sin emulador) y `RoomJornadaRepository` conectado con Hilt.

### MT-09 · Flujo completo de la jornada · XL · deps: MT-08 · (antes MT-09, MT-10, MT-11 y MT-12)
**Casos de uso**
- [x] `IniciarJornada`, `FinalizarJornada`, `EditarJornada`, `ObtenerJornadaActual` y `ObtenerUltimoKm`.
  - `ObtenerUltimoKm` es `ProponerDatosInicio`: propone km, país y ciudad donde terminó la jornada anterior.
- [x] Validaciones: una sola jornada abierta, `fin > inicio`, `kmFin ≥ kmInicio`, conducción ≤ duración. Tests con un repositorio falso en memoria.
  - Además: hora no futura (5 min de margen) y no empezar antes del fin de la jornada anterior. `validarJornada` es pura y la UI la usa en vivo.
  - `FakeJornadaRepository` en los *test fixtures* de `:core:domain`, compartido con los tests de `:app` (sin MockK).

**Iniciar jornada**
- [x] Hora (por defecto, ahora; selector de fecha y hora), km (por defecto, el último), país, ciudad y observaciones.
- [x] ViewModel con `UiState` y validación en vivo.

**Inicio (jornada actual)**
- [x] Sin jornada: botón «Iniciar jornada».
- [x] Con jornada: tiempo transcurrido (se refresca cada minuto), km de inicio, próximo aviso y botón «Finalizar».
  - El próximo aviso usa los avisos por defecto hasta que existan los Ajustes (MT-13).

**Finalizar jornada**
- [x] Hora fin, km final, conducción del tacógrafo (entrada hh:mm cómoda) y km recorridos en vivo.
- **Criterio:** iniciar una jornada en **≤ 2 toques** con los valores por defecto, y finalizarla.

### MT-13 · Ajustes y avisos · XL · deps: MT-09 · (antes MT-13, MT-14 y MT-15)
**Ajustes**
- [x] `SettingsRepository` con DataStore: avisos activos y sus offsets, **país de la empresa y de residencia** (necesarios para las reglas internacionales), nombre para el PDF y zona de referencia.
  - La zona de referencia se guarda, pero aún no tiene campo en la pantalla (por defecto, la del móvil). Se añadirá con el motor de reglas (MT-24).
- [x] Pantalla Ajustes con interruptores de avisos y botón «Probar aviso» (llega en 1 minuto).

**Avisos**
- [x] ~~Tabla `alarma_programada`~~ **descartada**: los avisos se recalculan siempre desde la jornada abierta y los ajustes (`GestorAvisos` + `calcularAvisos`). Menos código, sin migración y sin datos que se puedan desincronizar.
- [x] `AndroidAlarmScheduler` (exacta con respaldo `setWindow`), `AlarmReceiver` y canal de notificación.
- [x] Al iniciar, programar. Al finalizar, **cancelar todo**. Al editar el inicio, reprogramar. Al cambiar los avisos en Ajustes, reprogramar.
- [x] Pedir `POST_NOTIFICATIONS` (solo en 13+) y guiar al usuario para conceder `SCHEDULE_EXACT_ALARM` (12+, denegado por defecto en 14+).
- [x] Aviso de optimización de batería (Xiaomi, Samsung, Huawei…).
- [x] `BootReceiver` reprograma las alarmas futuras de la jornada abierta tras reiniciar, actualizar la app o conceder las alarmas exactas.
- [x] El reloj sigue la zona horaria actual del móvil (antes se quedaba con la del arranque de la app).
- **Criterio:** probado con offsets de 1–2 min en modo debug, con el móvil bloqueado y tras reiniciar, **en la API mínima y en la última**.

### MT-16 · Historial básico · M · deps: MT-09
- [x] Lista de jornadas agrupadas por semana (lunes a domingo) con fecha, km y conducción.
  - Total de km y conducción por semana; si a alguna jornada le falta la conducción, lo dice («falta apuntar alguna»).
  - La semana se cuenta por el día en que **empieza** la jornada, en la zona de referencia de Ajustes o, si no hay, en la del inicio.
- [x] Detalle y edición, y borrado con confirmación.
  - Se puede corregir todo (horas, km, países, conducción, observaciones) con la misma validación en vivo. Una jornada en curso solo deja cambiar el inicio.
  - Nueva regla al editar: la jornada no puede **solaparse** con otra (`SOLAPA_CON_OTRA_JORNADA`).
  - Borrar quita también los avisos de esa jornada si estaba en curso.
- [x] Fechas y números en el idioma **de la app** (antes salían en el del móvil: «Wed · Nov 4» con la app en español).

### MT-17 · Copia de seguridad y restauración JSON · L · deps: MT-16
- [x] `BackupPort` + implementación con kotlinx.serialization (`version`, más `app: "mi-tacografo"` para reconocer el archivo).
  - JSON legible: fechas ISO-8601 y zonas por nombre. Clases DTO aparte del dominio. Campos desconocidos se ignoran.
  - Errores claros: «no es una copia», «es de una versión más nueva», «está dañada».
- [x] Exportar (CreateDocument) / importar (OpenDocument → resumen → confirmar → transacción → reprogramar alarmas).
  - En Ajustes → «Copia de seguridad». Nombre propuesto: `mi-tacografo-AAAA-MM-DD.json`.
  - El resumen dice cuántas jornadas trae y cuántas se borrarán. Un archivo de más de 20 MB no se lee.
- [x] Auto Backup (`dataExtractionRules` y `fullBackupContent`): base de datos y DataStore, en la nube y al pasar de móvil.
- [x] Test: exportar → importar = datos idénticos (JSON real y casos de uso), una copia v1 escrita a mano se sigue leyendo, y si la transacción de Room falla no se pierde nada.

### MT-41 · Selector de país con autocompletado · M · deps: MT-09 · *(propuesta de Cristina)*
- [x] Desplegable con búsqueda en lugar de escribir el código: se puede buscar «Alem…» o «DE» y se guarda «DE».
  - También busca por una palabra del medio («Unido»), en inglés («Germany») y con los códigos de carretera «UK» y «EL».
  - «Hecho» en el teclado elige el primer resultado. Si se sale sin elegir, se queda el país que había. Opción «Sin país» para borrarlo.
- [x] Lista de países ISO de `java.util.Locale`, con el nombre en el idioma **de la app** (español o ucraniano; si el móvil está en inglés, la app y los países salen en español) sin mantener ninguna lista a mano. Los últimos usados (`ObtenerPaisesRecientes`) y los europeos, arriba.
- [x] Usarlo en Iniciar jornada, Finalizar jornada y Ajustes (país de la empresa y de residencia).
- [x] Test: buscar por nombre, por código y sin tildes («Espana» → ES), y nombres en ucraniano.

### MT-42 · Avisos configurables · M · deps: MT-13 · *(propuesta de Cristina)*
- [x] Cambiar la hora de cada aviso (p. ej. 12 h 30 → 12 h 00) y añadir o quitar avisos propios, además de los 4 de por defecto.
  - Se toca la hora para abrir un diálogo con horas y minutos; desde ahí también se borra. La lista se mantiene ordenada.
  - Como mucho 8 avisos (un hueco de alarma por aviso). Si se borran todos, no vuelven solos los de por defecto.
- [x] Botón «Restaurar los avisos por defecto» (solo sale si se ha cambiado algo).
- [x] Explicar en la pantalla de dónde salen los 4 de por defecto (24 h − 11 h de descanso = 13 h; 24 h − 9 h = 15 h).
- [x] Validaciones en el dominio (`errorAviso`): entre 1 h y 24 h, sin repetir, máximo 8. Con una jornada en curso, los avisos se reprograman al momento.

### MT-43 · Países habituales en Ajustes · M · deps: MT-41 · *(propuesta de Cristina)*
- [x] En Ajustes, elegir **continentes** (Europa, Asia, África, América, Oceanía) y **países habituales** (donde suele cargar y descargar). Por defecto, ninguno: salen todos igual.
- [x] Los elegidos salen arriba en el selector, después de los recientes. Los demás **no se esconden**: la búsqueda los sigue encontrando debajo, en «Otros países». Escribir el código exacto («US») lo pone arriba igualmente.
- [x] ~~Continentes con `android.icu.util.Region`~~: no está en la API pública de Android. Tabla de la ONU (M49) en `Continentes.kt`, con un test que comprueba que todos los países ISO tienen continente (menos la Antártida). Turquía y Chipre cuentan como Europa.
- [x] Guardar en DataStore (`paises_habituales`, `continentes`) y test de la búsqueda con y sin filtro.
- [x] El test de DataStore usa `OkioStorage`: el almacenamiento de Android falla en Windows al sobrescribir el archivo (en el móvil y en el CI funciona igual).

> 🏁 **Release v0.1.0** ✅ (5 nov 2026) → probada en un emulador **API 33** (primer arranque, permisos, un aviso). Instalar en el móvil del conductor y **usar en paralelo con la libreta 1–2 semanas** mientras se desarrolla E2.

### MT-44 · Colores del logo en toda la app · M · *(propuesta de Cristina)*
- [x] Colores exactos del icono (media de los píxeles del PNG): azul del fondo `#234886`, naranja de la onda `#D27204` y claro de la esfera `#E6F0FD`.
- [x] **Barra superior en el azul del logo** en los dos temas, con la barra de estado detrás e iconos blancos: el logo de la esquina se funde con ella.
- [x] **Naranja = avisos:** «Próximo aviso» va en una etiqueta naranja con campana, en dos líneas (hora y tiempo de jornada). Como texto sobre blanco, el naranja se oscurece a `#9A5200`.
- [x] Tarjeta de jornada en curso blanca con borde azul (opción B de 4 bocetos). Azules claros y barra de pestañas elegidos por Cristina con un probador de colores:
  - Claro: contenedores `#BCD2F5`, barra de pestañas `#D7E6FE`, pestaña activa `#A6C5F7` con texto `#1C3F7D`.
  - Oscuro: borde, horas y botón `#95B1DF` (texto `#052048`), pestaña activa en el azul del logo con el icono `#E6F0FD` y la palabra en `#E5F1FF`.
  - Los colores de la barra de pestañas van aparte (`coloresPestanas()`), para no cambiar nada más.
- [x] Contraste comprobado (WCAG AA, 4,5:1): todos los textos pasan, la mayoría de 7:1. Los colores de estado (✅ ⚠️ ❔) no cambian.
- [x] Probado en el emulador API 33 en claro y oscuro: Inicio, Historial y Ajustes.

### MT-45 · Sonido propio de los avisos · M · deps: MT-13 · *(propuesta de Cristina)*
- [x] Que al oír el aviso se sepa que es de Mi Tacógrafo y no un mensaje cualquiera.
- [x] Sonido propio en `res/raw/aviso_jornada.wav` (1,35 s, tres notas que suben). Es una **síntesis propia**, sin grabaciones de nadie ni licencias: se regenera con `herramientas/generar_sonido_aviso.py`. Vibración larga-corta-larga.
- [x] Canal nuevo `avisos_jornada_v2` con ese sonido y esa vibración, y se borra el antiguo. Probado actualizando desde la versión de `develop`: el canal viejo queda borrado y el nuevo, creado.
  - `res/raw/keep.xml`: el sonido se usa por su nombre, así que se protege para que R8 no lo quite en la release.
  - Respeta el modo silencio y «No molestar» (es una notificación, no una alarma).
- [x] En Ajustes: «Sonido actual: …», «Escuchar el sonido» (con el volumen de notificaciones) y «Cambiar sonido o vibración», que abre la pantalla de Android del canal. «Probar aviso» ya existía (llega en 1 minuto).
  - El sonido se lee del canal cada vez que se vuelve a la pantalla: si el conductor elige otro tono en Android, la app lo muestra y reproduce ese (fallo que vio Cristina al probarlo).
- [ ] Probar en el móvil del conductor con el móvil en vibración y con «No molestar».

### MT-46 · Descanso entre jornadas, calculado solo · M · deps: MT-30 · *(petición del conductor)*
- [x] El conductor tiene que tener en cuenta a la vez lo que conduce y lo que descansa. El tiempo entre el fin de una jornada y el inicio de la siguiente **cuenta como descanso** sin apuntarlo (`completarDescansos`): descansos calculados, con id negativo y el país donde acabó la jornada anterior. Si apuntó un descanso en ese hueco, manda lo apuntado; las pausas no cuentan.
- [x] Lo usan las reglas (`ContextoReglas.descansoEntreJornadas`) y el Resumen. Sin jornada en curso, desde el fin de la última también está descansando: su descanso diario ya no sale ❔ «hueco sin descanso apuntado».
- [x] **Historial:** cada jornada dice cuánto descansó antes y qué fue («Descanso antes: 12 h 36 min · Diario normal»). **Inicio:** «Descansando desde sáb 19:24 · 100 h 38 min». **Resumen y PDF:** total de descanso entre jornadas.
- [x] **Iniciar jornada:** el interruptor «¿Descansaste desde…?» pasa a ser solo informativo («Descanso desde…: 13 h»), porque ya no hace falta apuntarlo.
- [x] Textos en español y ucraniano. Corregido el aviso del Resumen, que aún decía que las reglas «llegarán con el motor».
- [x] Probado en el emulador API 33 con la copia anonimizada.

### MT-47 · Añadir jornadas pasadas a mano · M · deps: MT-46 · *(petición del conductor)*
- [x] Desde el Historial, botón «Añadir jornada»: inicio y fin, km, países, ciudades, conducción del tacógrafo y observaciones. Para lo que el tacógrafo registró pero la app no, y para pasar la libreta atrasada. Es la misma pantalla que «Corregir jornada» (`RutaJornada(0)`), sin «Borrar».
- [x] Propone de 06:00 a 16:00 el último día antes de hoy sin jornada: al pasar la libreta hacia atrás, cada vez propone el día que falta. Los km en blanco, para copiarlos del tacógrafo.
- [x] `AnadirJornada`: tiene que estar terminada, las mismas validaciones que al corregir y sin solaparse con otras jornadas. Entra en el viaje de esas fechas, si hay. No programa avisos.
- [x] Al añadirla, el descanso entre jornadas (MT-46), las reglas y el Resumen la cuentan solos.
- [x] Textos en español y ucraniano. Probado en el emulador API 33 con la libreta: propone el día que falta, avisa si se solapa y la jornada del día siguiente pasa a tener su «Descanso antes».

### MT-48 · Historial por semanas, con flechas · S · deps: MT-46 · *(propuesta de Cristina)*
- [x] Para ver las semanas del mes pasado no hay que bajar mucho: arriba, «‹ Del 9 nov al 15 nov ›» como en el Resumen, y se ve una semana cada vez (empieza en la más reciente).
- [x] Las flechas saltan a la semana más cercana **con jornadas** (las vacaciones no dejan pantallas vacías) y se desactivan en la primera y la última.
- [x] Probado en el emulador API 33 con la libreta.

### MT-51 · Navegación como la app del conductor · L · *(petición del conductor)*
> Le costaba moverse por la app y se hizo con una IA otra (una página web dentro de una app) que entiende mejor. Se copia su organización, no sus colores ni su código. La carpeta `App de ejemplo/` está en el `.gitignore`: lleva la clave de firma de esa app.

**Parte 1 · Pestañas**
- [x] Abajo, como en su app: **Inicio · Viajes · Descanso · Historial**. Descanso pasa a ser pestaña (se quita el icono de la cama de arriba) y Resumen deja de serlo.
- [x] **Descanso:** por semanas, los descansos entre una jornada y la siguiente (calculados, «Entre jornadas») junto a lo apuntado a mano. Para él, «descanso» es el de entre jornadas, no la pausa de 45 min. `ObtenerDescansos` ahora completa con los calculados (test nuevo).
- [x] **Historial:** arriba, el total de km y conducción y el botón «Resumen y PDF», que abre el Resumen de antes con flecha atrás.
- [x] Textos en español y ucraniano. Probado en el emulador API 33 con una copia de prueba inventada (solo horas y km).

**Parte 2 · Inicio**
- [x] **Avisos arriba**, en naranja o en rojo y siempre con texto (`AvisoInicio`, con tests): más de 13 h y más de 15 h desde el inicio de la jornada, y el semanal si queda menos de un día o ya pasó el plazo (no, si ya lleva 24 h descansando).
- [x] **Iniciar y finalizar en Inicio**, sin pasar a otra pantalla: los mismos formularios, campos y validaciones (se quitan `RutaIniciarJornada` y `RutaFinalizarJornada`). Un formulario nuevo para cada jornada, y la hora se queda en la de ahora mientras no la cambie.
- [x] **«Lo que te queda»**, con barras: conducción de la semana (56 h) y de dos semanas (90 h) con lo que resta, días de más de 9 h (2), diarios reducidos (3), **cuándo tiene que empezar el semanal** (`plazoSiguienteSemanal`: fin del último + 144 h, con tests) y lo que queda por compensar.
  - Cuenta lo apuntado. Con la jornada en curso la app aún no sabe lo conducido hoy: contar lo máximo le decía «Pasado» sin serlo, así que lo dice en una nota.
- [x] La fecha de arriba, en el idioma de la app (salía en el del móvil).
- [x] Textos en español y ucraniano. Probado en el emulador API 33: avisos, contadores, finalizar e iniciar desde Inicio.
- [ ] Km de hoy y del viaje en Inicio (en su app están; aquí el viaje sale con su nombre). Se deja para cuando lo pida.

### MT-49 · Texto claro en «Descanso semanal» del informe · S · deps: MT-30 · *(visto al probar la v0.3.0)*
- [x] Con dos semanales reducidos seguidos en casa, el informe decía «2 (hacen falta al menos 2)» y «Excedido»: parecía un error. Ahora: «Semanales: 2 (hacen falta 2) · normales: 0 (hace falta al menos 1)», y en «Reducidos fuera de casa» lo mismo con 4 y 2 (antes solo contaba los normales). `Detalle.normales` y `minimoNormales`.
- [x] Si los dos reducidos no fueron fuera de casa, lo dice en rojo (`Detalle.reducidosEnCasa`).
- [x] Textos en español y ucraniano, y tests (T17 y T17b comprueban el detalle). Probado en el emulador API 33 con dos reducidos seguidos en España.

### MT-50 · Conducción antes de medianoche del domingo → **se hace dentro de MT-53** (E8)

### MT-18 · Viajes · L · (antes MT-18 y MT-19)
- [x] `Viaje` (nombre, inicio y fin con zona, observaciones), puerto `ViajeRepository`, entidad, DAO y adaptador de Room.
- [x] **Primera migración de verdad, 1 → 2** (`AutoMigration`): tabla `viaje` y clave ajena `jornada.viaje_id` con `ON DELETE SET NULL` (borrar un viaje no borra sus jornadas). Room rehace la tabla `jornada` copiando todas las filas.
  - `MigracionesTest` (Robolectric + `MigrationTestHelper`): crea una base de datos de la v0.1 con jornadas y un descanso, la migra, la valida contra `2.json` y comprueba que no se pierde nada.
  - Probado también en el emulador: con 9 jornadas y 17 descansos en la versión anterior, se instala la nueva encima y está todo.
- [x] km del viaje = suma de sus jornadas, más conducción y países por los que pasa (tests).
- [x] Pestaña **Viajes**: «Iniciar viaje» (con un nombre propuesto, «Viaje del 9 nov 2026»), el viaje en curso con sus km y «Finalizar viaje» (pide confirmación), y los anteriores. Detalle con sus jornadas (se abren para corregirlas), y corregir nombre, fechas u observaciones, o borrarlo.
- [x] Al iniciar una jornada con un viaje en curso, se asigna sola. Si se inicia un viaje con una jornada ya empezada, también entra. En Inicio sale «Viaje: …».
- [x] Copia de seguridad con los viajes (`viajes`; las copias antiguas se siguen leyendo). Restaurar comprueba que ninguna jornada apunte a un viaje que no está en la copia.
- [ ] Km por viaje en Resumen y PDF de un viaje (MT-33B).

> 🏁 **Release v0.2.0** ✅ (9 nov 2026): viajes, descansos, resumen con PDF, sonido de los avisos y colores del logo. Probada actualizando en un emulador API 33 desde la v0.1.0 de la Release (las dos firmadas con la misma clave), con jornadas, descansos y una jornada en curso: la base de datos pasa de la versión 1 a la 2 sin perder nada y los avisos siguen programados.

---

## E3 · Descansos → **v0.2**

### MT-20 · Descansos: datos y clasificador (TDD) · L · (antes MT-20 y MT-21)
- [x] `Descanso` (pausa o descanso, país; `fin` `null` = en curso), puerto `DescansoRepository`, DAO, mapper y adaptador de Room.
  - **Sin migración:** la tabla `descanso` ya estaba en la versión 1 de la base de datos; añadir el DAO no cambia el esquema (`1.json` igual).
- [x] Validación (`validarDescanso`): fin posterior al inicio, nada en el futuro, sin solapes entre descansos y solo uno en curso. Con una jornada sí puede solaparse (espec. §5.2).
- [x] Clasificador (`clasificarDescansos`): pausa, en curso, no cuenta, 1.ª parte de fraccionado, fraccionado 3 + 9 completo, diario reducido y normal, semanal reducido (con su deuda hasta 45 h) y normal.
  - Fraccionado: la 2.ª parte (≥ 9 h) tiene que terminar dentro de las 24 h desde el último diario; las pausas de en medio no cuentan. ⚠️ Revisar con la guía oficial antes de E4.
- [x] Tests T7–T10 y T12, más límites (9 h, 24 h, 45 h), casos de uso, Room (Robolectric) y ViewModels.
- [x] Casos de uso: guardar, borrar, iniciar y terminar pausa, lista clasificada y propuesta de descanso al iniciar.
- [x] **Copia de seguridad** con los descansos (campo `descansos`): las copias antiguas se siguen leyendo (lista vacía) y las versiones anteriores de la app lo ignoran, así que no sube `VERSION_FORMATO`.

### MT-22 · Pantalla Descansos · M · deps: MT-20 · (antes MT-22 y MT-23)
- [x] **Pausas y descansos** (icono de cama arriba, junto a Ajustes): lista con chip de clase, alta con «Añadir» y edición o borrado al tocar uno. Uno nuevo se propone desde el fin de la última jornada hasta ahora, en su país de fin.
- [x] **Inicio:** botón «Iniciar pausa» / «Terminar pausa» con la jornada en curso y «En pausa desde las 19:17 · 12 min» en la tarjeta. Al finalizar la jornada, la pausa abierta termina a la misma hora (o se borra si empezó después).
- [x] **«¿Descansaste desde vie 19:18?»** al iniciar jornada, si no hay descanso apuntado desde la anterior. Interruptor apagado por defecto: solo se crea si el conductor lo activa.
- [x] Textos en español y ucraniano. Probado en el emulador API 33, en claro y oscuro.
- [ ] Pendiente de decidir con el conductor: avisos durante la pausa (p. ej. a los 45 min) y si el ucraniano de los textos nuevos se entiende bien.

---

## E4 · Motor del Reglamento 561/2006 → **v0.3**

> **TDD estricto:** primero los tests de la tabla §13 de la especificación y luego la regla. Antes de cada tarjeta, **releer el artículo** en EUR-Lex.

### MT-24 · Núcleo del motor, conducción y pausas · XL · (antes MT-24, MT-25 y MT-26)
- [x] Art. 4, 6 y 7 releídos en EUR-Lex (consolidado a 22/05/2024) antes de escribir las reglas: coinciden con la espec. §7.2 y §7.3.
- [x] `Resultado` (Cumple, Excedido, NoVerificado), `MotivoNoVerificado`, `Intervalo [min, max]` con la comparación de §8.2, y `MotorReglas` con reglas independientes (`ReglaJornada`, `ReglaSemana`). Paquete `domain/rules`.
- [x] `repartirPorSemanas`: semana de lunes 00:00 en la zona de referencia (o la de cada jornada). Una jornada que cruza el domingo reparte su conducción con un intervalo (T20); sin conducción apuntada, entre 0 y lo que duró; en curso, entre 0 y lo que lleva.
  - La asignación de semanales (D-2) se hará con las reglas de descanso semanal (MT-28).
- [x] R-COND-1/2/3/4. Tests T1–T6 y T21. La semana anterior a la primera apuntada cuenta como [0, 56 h] para las 90 h (`DATOS_INSUFICIENTES_PERIODO`).
- [x] R-PAUSA: ≤ 4 h 30 → Cumple; si no → No verificado (`SIN_TRAMOS_CONDUCCION`). Test T22.
- [x] Caso de uso `ObtenerInformeReglas` (se recalcula al corregir una jornada, T24). Aún sin pantalla: los chips llegan en MT-30.

### MT-27 · Reglas de descanso diario · L · deps: MT-24, MT-20
- [x] Art. 8.1–8.5 releídos (EUR-Lex bloqueaba la descarga: texto de legislation.gov.uk a 20/08/2020, ya con el Paquete de Movilidad; estos apartados no cambiaron).
- [x] R-DD-1 (8.2), por jornada: después del descanso que la precede, otro descanso con ≥ 9 h dentro de las 24 h. Fraccionado 3 + 9 completo = cumple. Sin el descanso previo apuntado, o con un hueco sin nada apuntado de ≥ 9 h en el plazo → No verificado (`DESCANSO_NO_REGISTRADO`, T23). Mientras no han pasado las 24 h, sin resultado.
- [x] R-DD-3 (8.4), por semana: reducidos desde el último semanal apuntado. > 3 → Excedido (T11). Sin semanal apuntado antes → `DATOS_INSUFICIENTES_PERIODO`; con jornadas seguidas sin descanso apuntado entre medias → `DESCANSO_NO_REGISTRADO`.
- [x] 11 tests nuevos; los de conducción siguen igual.

### MT-28 · Reglas de descanso semanal (nacional e internacional) · XL · deps: MT-27
- [x] Art. 8.6 y 8.9 releídos (legislation.gov.uk a 20/08/2020, con el Reglamento (UE) 2020/1054).
- [x] D-2 (`asignarSemanales`): cada semanal cuenta en la semana en que empieza, salvo que ya tenga uno; entonces en la siguiente. ⚠️ Validar con la guía de la Comisión.
- [x] R-DS-1 (patrón bisemanal): 2 normales o 1 normal + 1 reducido en dos semanas seguidas. Dos reducidos seguidos: solo si los dos son fuera de casa. Sin semanal apuntado y con un hueco de ≥ 24 h sin nada → `DESCANSO_NO_REGISTRADO`; semana anterior a los primeros datos → `DATOS_INSUFICIENTES_PERIODO`.
- [x] R-DS-2 (6 × 24 h): el semanal empieza como muy tarde 144 h después de acabar el anterior (T15). Con un hueco de ≥ 24 h sin nada entre medias → No verificado.
- [x] R-DS-3: 2 reducidos seguidos solo si **ambos** son fuera del país de la empresa y del de residencia, y en las 4 semanas desde el primero hay ≥ 4 semanales y ≥ 2 normales. Si no, se aplica el patrón nacional (espec. §7.7).
- [x] Motivos `SIN_PAIS_DESCANSO` y `PAISES_NO_CONFIGURADOS` (los países van en `ContextoReglas`), y **aviso en Inicio** con «Ir a Ajustes» si faltan los países.
  - **Países del conductor** (confirmado el 13 nov 2026): vive en España y trabaja para una empresa española. En su móvil, Ajustes → país de la empresa y de residencia: **España** los dos. Así, dos semanales reducidos seguidos solo valen si los dos se toman fuera de España.
- [x] Tests T15, T16, T17, T17b, T17c y T17d, más D-2 y casos límite (13 en total).

### MT-29 · Compensaciones · XL · deps: MT-28
- [x] Art. 8.6 ter y 8.7 releídos: compensación equivalente, **en bloque**, antes del final de la 3ª semana siguiente, unida a un descanso de ≥ 9 h.
- [x] `calcularDeudas`: deuda = 45 h − duración de cada reducido, fecha límite = lunes de 4 semanas después a las 00:00. Lo que un descanso tiene de más paga deudas enteras, de la más antigua a la más nueva (FIFO), si acaba antes del plazo. Estados `PENDIENTE`, `COMPENSADA`, `VENCIDA` y `NO_VERIFICADO` (hueco sin apuntar de ≥ deuda + 9 h). Van en `InformeReglas.deudas`.
- [x] R-DS-4 en la semana del reducido (sin resultado mientras está pendiente) y R-DS-5: tras 2 reducidos seguidos, las dos deudas pagadas antes de acabar el siguiente semanal (vale la unida a ese mismo semanal).
- [x] **D-3 resuelta:** cuenta como compensación lo que pasa de 45 h en un semanal normal y lo que pasa de 11 h en un diario. Limitación: un descanso de 24 h a < 45 h se toma siempre como semanal reducido (no se puede distinguir de diario + compensación con lo que se apunta).
- [x] Tests T13, T14, T17e, D-3, FIFO, «en bloque» y estados (9). T24 ya estaba (MT-24).

### MT-30 · Semanas reales y estados en la UI · L · deps: MT-29 · (antes MT-30 y MT-31)
- [x] 1–17 de octubre de la libreta, **anonimizados** (solo horas, conducción y km, con el cuentakilómetros desplazado; sin lugares ni países) en `LibretaAnonimizada.kt`, y `LibretaRealTest` comparando con lo que él sumó a mano: S 29 h 16 exacta, S 43 h 08 y BS 72 h 24 dentro del intervalo del motor, ampliadas los días 3, 7 y 12, deudas de 21 h y 6 h 40. Va en Kotlin y no en JSON: el dominio no tiene librería de JSON y así es más fácil de leer.
- [x] **Lo que enseñaron los datos reales:** la libreta empieza un jueves y el motor daba la primera semana como completa. Su BS de 90 h 01 salía «Cumple». Ahora lo de antes del primer dato es desconocido (`ContextoReglas.datosDesde`): sale «No verificado» en vez de un «Cumple» falso. Lo mismo con las ampliadas de esa semana. Y el motivo que se enseña es el de más horas de incertidumbre.
- [x] Chips de estado en el Historial (cada jornada y cada semana, con «Ver el informe») y «Esta semana» en Inicio: conducción X / 56 h, días de más de 9 h X / 2, diarios reducidos X / 3 y lo que queda por compensar con su fecha.
  - Iconos con color y texto al lado (no emojis: el ❔ apenas se veía) y descripción para TalkBack.
  - La pausa no cuenta para el chip resumen: sin tramos casi siempre es ❔ (D-4) y taparía lo demás. Se ve en el informe.
- [x] Pantalla **Informe de la semana**: cada regla con su estado, lo que dice el reglamento (con el artículo), el valor medido o el intervalo, y el motivo si no se puede saber; las deudas de la semana y las reglas de cada jornada. Textos en español y ucraniano.
- [x] Probado en el emulador API 33 con la copia anonimizada.

> 🏁 **Release v0.3.0** ✅ (13 nov 2026): motor del Reglamento 561/2006 con «No verificado», chips en Historial e Inicio, informe de la semana, descanso entre jornadas calculado solo, Historial por semanas y añadir jornadas pasadas. Probada actualizando en un emulador API 33 desde la v0.2.0 de la Release (las dos firmadas con la misma clave): sin cambios de base de datos, siguen las 10 jornadas y la jornada en curso.

> 🏁 **Release v0.5.0** ✅ (1 dic 2026): todo lo de E8 (MT-52 … MT-63), informes en PDF y CSV (MT-33, MT-33B), idioma en Ajustes (MT-34), bienvenida (MT-36), tests de interfaz y horizontal/tablet (MT-38) y el README (MT-40).

> 🏁 **Release v0.4.0** ✅ (22 nov 2026): pestañas como la app del conductor (Inicio · Viajes · Descanso · Historial), Inicio con avisos, iniciar y finalizar en la misma pantalla y «Lo que te queda»; descansos entre jornadas en la pestaña Descanso; totales en Historial; texto claro en «Descanso semanal» del informe (MT-49). Probada actualizando en un emulador API 33 desde la v0.3.0 de la Release (las dos firmadas con la misma clave): sin cambios de base de datos, siguen las 15 jornadas y la jornada en curso.

---

## E5 · Resumen, estadísticas y exportación (CSV + PDF) → **v1.0**

### MT-32 · Pantalla Resumen y estadísticas · L · *(adelantada a petición de Cristina, sin el motor de reglas)*
- [x] Pestaña **Resumen**: «Semana» o «2 semanas» (la elegida y la anterior, las de las 90 h), con flechas para ir hacia atrás. No deja pasar de la semana actual.
- [x] Totales: km, jornadas, tiempo de jornada y conducción del tacógrafo (avisa si a alguna jornada le falta). En la bisemana, cada semana por separado.
- [x] Km por día con barras (también los días sin trabajar) y descansos por clase, con lo que falta por compensar de los semanales reducidos.
- [x] Dominio puro `resumirPeriodo` (TDD, test T25): solo cuenta lo que empieza en el periodo, en la zona de referencia si hay.
- [ ] Fecha límite de las deudas y km por viaje: con el motor de reglas (E4) y con Viajes (E2).

### MT-33 · Exportar: CSV, periodo y botón «Exportar» · L · deps: MT-52 · (con parte de la antigua MT-33B)
> Va después de E8: nadie la ha pedido aún y, con MT-52, el PDF y el CSV de un viaje ya incluyen los viajes de antes de usar la app.
- [x] `jornadas.csv`, `viajes.csv` y `descansos.csv` (UTF-8 BOM, `;`, coma decimal). Compartir con `Intent.ACTION_SEND_MULTIPLE`.
- [x] Test del formato (que se abra bien en Excel).
- [x] Selección de periodo, la misma para CSV y PDF: semana, bisemana, mes, viaje o fechas libres.
- [x] Botón «Exportar → CSV / PDF» en Resumen y en el detalle de un viaje (el PDF de un viaje que faltaba en MT-18).
- **Criterio:** el conductor genera el PDF de un viaje y lo envía por WhatsApp en ≤ 4 toques.
- Hecho así: botón «Exportar» en Resumen (con la semana o bisemana que se ve) y en el detalle de un viaje (con ese viaje). El diálogo deja cambiar el periodo (Semana, 2 semanas, Mes, Viaje o Fechas, con flechas o calendario) y da «Compartir PDF», «Guardar PDF» y «Compartir CSV (Excel)», que manda los tres CSV juntos (`ACTION_SEND_MULTIPLE`). En Historial, «Resumen y PDF» pasa a «Resumen y exportar».
- El periodo de un viaje va del día de su primera jornada al de la última, con solo sus jornadas y los descansos entre ellas; el PDF lleva el nombre del viaje. Los CSV llevan los títulos en el idioma de la app, fechas «dd/MM/aaaa», horas «HH:mm» en la zona de cada registro, horas en decimal («9,50») y el país con su comunidad («ES (NA)»).
- Criterio cumplido: desde el viaje, «Exportar» → «Compartir PDF» → WhatsApp → el chat (4 toques).
- Probado en el emulador con la copia real del conductor: el PDF de su viaje del 13 nov (7 jornadas, 4.707 km, 6 descansos), sus tres CSV (BOM, `;`, coma decimal) y el PDF de fechas libres del 13 al 30 nov (la semana del 16 sale con sus 49 h 26). WhatsApp no está en el emulador: se probó el menú de compartir con Drive y Gmail.

### MT-33B · Informe de reglas en el PDF · L · deps: MT-30, MT-33
> **Primera parte hecha sin reglas** (con MT-32): «Compartir PDF» y «Guardar PDF» en Resumen. Cabecera, resumen, tablas de jornadas y descansos con su clase, cabecera repetida al cambiar de página, «Página X de Y» y aviso legal. Probado en API 33 en español y ucraniano (el cirílico sale bien).
> - `Informe` (dominio) + `GeneradorPdf` (puerto en `app`, porque los textos traducidos están en `app`) con `PdfDocument`. Se comparte con `FileProvider` (`cache/informes/`) y se guarda con `CreateDocument`.
> - El periodo y el botón «Exportar» pasan a MT-33.
- [x] `InformeModel` puro con el informe de reglas por semana y las deudas. Test T25.
- [x] El PDF lo pinta: una tabla por semana con cada regla y su estado.
- [x] Test instrumentado T26 (`PdfRenderer` cuenta las páginas).
- Hecho así: `reglasDelPeriodo` (dominio, puro) saca del informe del motor las semanas legales que toca el periodo (enteras, aunque el periodo empiece a mitad), con sus reglas de semana, las de cada jornada sumadas (solo las jornadas del periodo; en un viaje, las suyas) y las deudas de esas semanas. `PrepararInforme` lo pone en el `Informe`.
- En el PDF, después de las tablas: «Reglas del Reglamento (CE) 561/2006», una tabla por semana («Semana del … al … · conducción …») con cada regla y su estado en color (Cumple, Excedido, No verificado); debajo de cada una, en pequeño, el valor y el motivo. Las de jornada dicen cuántas cumplen, qué días se pasan y cuántas no se pueden comprobar. Al final, «Descansos por compensar».
- T25: `ReglasDelPeriodoTest`. T26: `PdfInformeTest` (instrumentado) cuenta las páginas con `PdfRenderer` (1 semana → 1 página; 2 meses → 4 o más). Se lanza con el emulador abierto instalando las dos APK y `am instrument` (con `connectedDebugAndroidTest` Gradle desinstala la app al acabar y se pierden los datos).
- Probado en el emulador con la copia real del conductor: el PDF de su viaje del 13 nov (2 páginas, semanas del 9 y del 16 con sus reglas) y el de noviembre (4 páginas, con la deuda de 6 h 45 del semanal reducido del 7 nov compensada).

---

## E6 · Idiomas → **v1.0**

### MT-34 · Idiomas · M · (antes MT-34 y MT-35) · *(pedido por Cristina el 22 nov 2026)*
- [x] En Ajustes, «Idioma de la app»: Español · Українська · Igual que el móvil. Se cambia al momento, sin tocar el idioma del móvil ni reiniciar la app, y se guarda aunque se cierre.
  - `locales_config.xml` y `AppCompatDelegate.setApplicationLocales` (en Android 13 también sale en Ajustes del sistema → Apps → Idioma).
  - Las fechas, los números y los países siguen el idioma elegido (ya usan `idiomaApp()`). El PDF, también.
- [x] `values-uk/strings.xml` completo (las mismas claves que el español; lo comprueba la CI).
- [ ] **Revisión por el conductor**, que es hablante nativo.
- [x] Lint `MissingTranslation` como error en la CI.
- Hecho así: sin AppCompat. `IdiomaApp`: en Android 13+ usa el `LocaleManager` del sistema (idioma por app, sale también en Ajustes del sistema); en Android 8 a 12 lo guarda en `SharedPreferences` y lo aplica en `attachBaseContext` de la app y de las pantallas, y al cambiarlo también al contexto de la app (notificaciones, PDF y CSV). La sección «Idioma de la app» va la primera de Ajustes y cada idioma está escrito en su idioma.
- Probado en el emulador (Android 13): cambia al momento, se mantiene al cerrar la app y «Igual que el móvil» lo quita. **Sin probar en Android 8 a 12** (no hay imagen de esas versiones en el PC).

---

## E7 · Pulido y uso real → **v1.0**

### MT-36 · Primer arranque y accesibilidad · M · (antes MT-36 y MT-37)
- [x] Pantalla de bienvenida con el aviso legal y la petición de permisos (notificaciones y alarmas exactas).
- [x] Revisar tamaños táctiles, contraste y TalkBack. Probar con guantes y de noche con el tema oscuro.
- Hecho así:
  - Bienvenida en 3 pasos antes de la app: 1) qué es, el idioma y el aviso legal (§15) con la privacidad; 2) los permisos (la misma tarjeta de Ajustes, con «Ahora no»); 3) el país de la empresa y el de residencia. Se puede volver atrás y todo se cambia después en Ajustes.
  - Sale solo en un móvil nuevo: `Ajustes.bienvenidaVista` (de este móvil, no va en la copia) y, si ya hay jornadas (quien actualiza desde una versión anterior), no sale aunque no se haya visto. La pantalla de carga sigue hasta saberlo, para que no parpadee.
  - Ajustes termina con el aviso legal, la privacidad y la versión instalada.
  - Accesibilidad: los tamaños ya se revisaron en MT-63; ahora ↺ y «Salida ✎» dicen a TalkBack lo que hacen, y los títulos de la bienvenida son encabezados. Los iconos sin descripción son decorativos (junto a un texto). Tema oscuro revisado en el emulador: se lee bien.
  - Visto al probar: borrar los datos de la app (o desinstalarla) en Android 13 borra también las copias automáticas que la app guardó en Documentos. Las copias de «Guardar copia» que se comparten o se guardan en Descargas no se ven afectadas.

### MT-38 · Tests de UI y compatibilidad · L · (antes MT-38 y MT-38B)
- [x] Compose UI test: iniciar → finalizar jornada → aparece en el historial.
- [x] GitHub Actions con `android-emulator-runner`: tests instrumentados en la **API mínima** y en la **última**.
- [x] Prueba manual en horizontal y en tablet o plegable (emulador).
- [ ] Instalar el APK de la Release en un móvil «limpio» (como el de un amigo) y revisar el primer arranque y los permisos.
- Hecho así:
  - T27 `JornadaCompletaTest`: pasa la bienvenida, inicia con 1.000 km, termina 9 h después con 1.500 km y 7 h 30 de conducción y la busca en el Historial. Con Hilt de pruebas (`HiltTestRunner`): la base de datos va en memoria y los ajustes a un archivo aparte (`AlmacenamientoModule`, que ahora es público en `core:data`, se cambia en los tests), y el reloj lo adelanta el test. En un emulador con datos de verdad no se toca nada: se instalan los dos APK y se lanza `adb shell am instrument -w com.cristinachdr.mitacografo.test/com.cristinachdr.mitacografo.HiltTestRunner` (no `connectedDebugAndroidTest`, que desinstala la app).
  - CI: job «Tests en emulador» en API 26 y 36 (la última con imagen de emulador estable; el SDK de compilación es el 37), en paralelo con el de siempre.
  - Horizontal: las pestañas pasan a una barra lateral cuando la pantalla mide menos de 480 dp de alto (abajo se comían casi media pantalla). Tablet: el contenido, como mucho de 720 dp de ancho y centrado. Probado en el emulador girándolo y con `wm size 2560x1600`.
  - Falta: el APK de la Release en un móvil limpio (lo más parecido, la bienvenida desde cero en el emulador, se probó en MT-36).

### MT-39 · Feedback del conductor · M (continuo)
- [ ] Tras 1–2 semanas de uso, recoger las quejas y mejoras como issues nuevas y priorizarlas.

### MT-40 · README y portfolio · M
- [x] README ~~en inglés~~ **en español** (decidido el 1 dic 2026: las ofertas de trabajo que mira Cristina están en español), con un resumen corto en inglés al final. Capturas, diagrama hexagonal, decisiones (intervalos y «No verificado», sin INTERNET, Instant + ZoneId) y cómo compilar.
- [ ] Añadir el proyecto al CV y a LinkedIn.
- Hecho así:
  - Capturas en `docs/capturas/` con **datos inventados** (nunca los del conductor): un emulador aparte (`Capturas_MiTacografo`, API 36) con una copia de seguridad inventada de tres viajes por ES, FR, DE y BE, y la barra de estado en modo demo. Nueve capturas: Inicio, «Lo que te queda», el informe con «Cumple», «No verificado» e intervalos, Historial, Viajes, Descanso, Salario, tema oscuro y ucraniano.
  - Diagrama de la arquitectura en Mermaid (GitHub lo dibuja solo), insignias de la CI y de la última release, y aviso de que `connectedDebugAndroidTest` borra los datos.

> 🏁 **Release v1.0.0** — la libreta se jubila.

---

## E8 · Lo que piden el conductor y Cristina (23 nov 2026) → **sin versión**

Ordenadas por prioridad: primero lo pequeño que más nota en el día a día. Van **antes que MT-33 y MT-33B** (decidido el 23 nov 2026). Casi todo sale de su app de ejemplo (versión b20, y desde el 28 nov la **b30**: MT-60 y MT-61), que ha crecido: es lo que tiene y aquí falta. En su descripción dice que quiere pasar su lógica **al estilo de nuestra app** (la «0.1.0 de cabecera azul con el botón redondo»).

### MT-52 · Añadir jornadas desde Inicio y viajes pasados desde Viajes · M · deps: MT-47, MT-51 · *(propuesta de Cristina)*
- [x] Quitar el botón «Añadir jornada» de Historial (y el hueco que deja abajo) y ponerlo en **Inicio**, debajo de la jornada: «Añadir una jornada pasada». Abre la misma pantalla de ahora (`RutaJornada(0)`).
- [x] En **Viajes**, botón «Añadir viaje pasado» junto a «Viajes anteriores». Ahora solo se puede iniciar uno nuevo; los viajes de antes de usar la app no se pueden pasar.
  - Pantalla: la de editar viaje con `RutaViaje(0)`: nombre (propuesto «Viaje del …»), inicio, fin (obligatorio) y observaciones; sin la lista de jornadas ni «Borrar».
  - Caso de uso `AnadirViaje`: errores nuevos `FALTA_EL_FIN` y `SOLAPA_CON_OTRO_VIAJE` (el en curso cuenta hasta ahora). Al guardarlo, las jornadas **sin viaje** que empiezan entre su inicio y su fin entran en él (como hace `AnadirJornada` al revés).
  - Tests en `CasosDeUsoViajeTest`; textos ES y UK.
- Al añadir un viaje pasado se propone de lunes a viernes de la semana anterior al viaje más antiguo (así no pisa a ninguno), y el nombre sigue a la fecha de inicio hasta que se escribe otro. Probado en el emulador con la copia real del conductor: el viaje del 2 al 10 nov recoge sus 8 jornadas sin viaje (4.498 km).

### MT-53 · Conducción durante la jornada y antes de medianoche del domingo · M · deps: MT-51 · (con la antigua MT-50) · *(petición del conductor)*
- [x] Con la jornada en curso, poder apuntar «Conducción de hoy hasta ahora» (lo que marca el tacógrafo). Así los contadores de «Lo que te queda» son exactos y no sale la nota «sin contar lo de hoy».
- [x] Al finalizar, el campo sale relleno con lo último apuntado.
- [x] *(antes MT-50, idea de la libreta)* El 04/10 trabajó la noche del domingo al lunes y repartió a mano la conducción entre las dos semanas. La app solo tiene el total, así que la conducción de esas semanas sale como un intervalo y a veces «No verificado» (`JORNADA_CRUZA_SEMANA`).
  - Si una jornada cruza la medianoche del domingo, un campo opcional «Conducción antes de medianoche» al finalizarla y al corregirla o añadirla.
  - Con el dato, el reparto por semanas es exacto (T20).
- [x] Migración de la base de datos (columnas nuevas, opcionales) y copia de seguridad que siga leyendo las antiguas.
- [x] Textos en español y ucraniano, y tests.
- En Inicio, «Apuntar la conducción de ahora» debajo de las casillas de conducción de «Finalizar jornada»: guarda la conducción y la hora (`ApuntarConduccion`, `conduccionApuntadaEn`). El motor cuenta como poco esa y como mucho esa más lo pasado desde entonces; la nota de los contadores dice «Con la conducción apuntada a las …».
- El campo de antes de medianoche sale al finalizar, al corregir y al añadir, solo si la jornada cruza el lunes a las 00:00 en la zona de referencia (`cruceDeSemana`). Si no cuadra con la total o con las horas a cada lado, error y no deja guardar; el motor, si aun así no cuadra, vuelve al intervalo.
- Base de datos 2 → 3 (`AutoMigration`, dos columnas opcionales), probada en `MigracionesTest` y en el emulador API 33 instalando encima de develop con una jornada en curso. Copia de seguridad: dos campos opcionales, las antiguas se siguen leyendo.
- En la app de ejemplo del conductor, el reparto («Conducción en el primer día natural») vale para cualquier medianoche; aquí solo hace falta la del domingo, porque la conducción diaria se cuenta por jornada.

### MT-54 · Botón «Pausa de 3 horas» · S · deps: MT-22 · *(petición del conductor)*
- [x] En la pestaña Descanso, un botón para el fraccionado 3 + 9: «La pausa terminó a las…» y la app apunta las 3 h anteriores. Más rápido que «Añadir» con inicio y fin.
- Botón «Pausa de 3 horas» arriba de la lista; abre un diálogo con la hora de fin (propone la de ahora) y «Se apunta un descanso de 11:00 a 14:00». Caso de uso `ApuntarPausaTresHoras`: guarda un DESCANSO (no una pausa) de 3 h, que el clasificador ya toma como 1.ª parte del fraccionado; el país es el de la jornada en curso o el del final de la última. Si pisa otro descanso o termina en el futuro, lo dice y no se cierra.
- Probado en el emulador con la copia real del conductor (23 nov, de 11:00 a 14:00: «1.ª parte de un fraccionado»).

### MT-55 · Comunidad autónoma en España · S · deps: MT-41 · *(petición del conductor)*
- [x] Si el país es España, elegir también la comunidad autónoma (las abreviaturas del tacógrafo: AN, AR, AST, C, CAN, CAT, CL, CM, CV, EXT, G, IB, LR, M, MU, NA, PV…), al iniciar y al finalizar. El tacógrafo se la pide al meter el país.
- [x] Se rellena con la del final de la jornada anterior, como el país.
- Códigos de la tabla oficial del JRC (Reglamento 1360/2002 y 2016/799, apéndice I): Canarias es **IC**, y en los tacógrafos inteligentes también Ceuta (CE) y Melilla (ME). La app HTML del conductor usa otros (CB, EX, GA, CN…), que no son los del tacógrafo.
- `regionInicio` y `regionFin` en la jornada (base de datos 3 → 4, copia de seguridad con campos opcionales). Solo se guardan si el país es España y el código existe; al cambiar a otro país, se quita. También al corregir y al añadir jornadas, y en Historial y el PDF sale «ES (NA) → FR».
- Probado en el emulador con la copia real del conductor. En ella apuntaba la comunidad en «Ciudad» (13 de 17 veces en España): en España, si la ciudad es solo un código del tacógrafo, pasa a la comunidad, en la migración 3 → 4 (`ComunidadDesdeCiudad`) y al restaurar copias antiguas (`conComunidadDeCiudad`).

### MT-56 · Detalles de su app · S · *(petición del conductor)*
- [x] Historial: las jornadas separadas por **cabeceras de viaje** («Viaje 3 nov → 9 nov · 2.560 km» / «Fuera de viaje»).
- [x] Aviso del descanso semanal también **6 h antes** del plazo (ahora: 24 h antes y pasado el plazo).
- [x] Km de hoy y del viaje en Inicio (pendiente de MT-51).
- [x] Descanso semanal que cruza dos semanas: elegir a qué semana cuenta (art. 8.9). Revisar qué hace ahora el motor.
  - Revisado: el motor ya aplica el art. 8.9 solo (D-2 en `ReglasDescansoSemanal`): cuenta en la semana en la que empieza y, si esa semana ya tiene uno, en la siguiente. Elegirlo a mano obligaría a guardar la elección de cada descanso, también de los calculados entre jornadas. **Decidido (24 nov 2026): se queda automático.**
- Cabeceras: `SemanaJornadas.porViaje()` parte la semana en tramos de un mismo viaje; si ninguna jornada va en un viaje, no hay cabeceras. «Viaje del 13 nov 2026 · 13 nov 2026 → 19 nov 2026 · 4.707 km» / «Fuera de viaje».
- Aviso del semanal en Inicio: a 24 h, a 6 h («Quedan menos de 6 h…») y pasado el plazo. Son avisos en la pantalla, no notificaciones.
- En Inicio, debajo de la jornada: «Hoy: 530 km · Viaje: 1.940 km» (km de las jornadas terminadas que empezaron hoy y del viaje en curso).
- Probado en el emulador con la copia real del conductor.

### MT-57 · Cuándo salir y despertador · M · deps: MT-13 · *(petición del conductor)*
- [x] Al finalizar la jornada, tarjeta en Inicio: con descanso de **9 h** → salida a las X y despertar a las Y; lo mismo con **11 h**.
- [x] Cuánto antes despertar: 30 / 45 / 60 / 90 / 120 min o a elegir.
- [x] Botón ⏰ para poner el despertador. **Suena de verdad con la app cerrada** (en la suya solo con la app abierta): alarma exacta y pantalla completa, como un despertador. Tono elegido del móvil.
- Inicio, al terminar la jornada: tarjeta «Cuándo salir» con 9 h y 11 h (salida y despertar, en la hora del móvil) y «⏰ Poner». Se quita cuando ya han pasado las dos salidas. Antelación con chips (30/45/60/90/120 min) u «Otra…» (hasta 240 min). El despertador puesto sale como «⏰ Despertador: sáb 15:04 · Quitar», con aviso si faltan los permisos de alarmas exactas o de pantalla completa (Android 14+).
- Dominio: `cuandoSalir()`, puerto `Despertador`, casos de uso `PonerDespertador`, `QuitarDespertador` y `ReprogramarDespertador` (al reiniciar el móvil). En Ajustes: antelación (va en la copia), tono y hora del despertador (son de cada móvil: no van en la copia y no se pisan al restaurar).
- Android: `setAlarmClock` (sale el ⏰ en la barra) → `DespertadorReceiver` → `DespertadorService` (servicio en primer plano, `mediaPlayback`): tono elegido en bucle con el volumen de **alarma** y vibración, hasta «Apagar» o 10 min. Su notificación abre `AlarmaActivity` encima del bloqueo. Tono en Ajustes → «Despertador», con el selector de tonos de alarma de Android.
- Probado en el emulador API 33 con la app en segundo plano y el móvil bloqueado: sonó a su hora exacta (15:04:03, volumen de alarma) y se paró con «Apagar».

### MT-58 · Salario · L · *(petición del conductor)*
- [x] Pestaña o pantalla «Salario». Periodo «del día N al N» (él elige el día de inicio, de 1 a 28) y flechas para ir al anterior y al siguiente.
- [x] Modo de cobro: **por km**, **dieta por día** o **dieta + km**. Con: nómina base (€), € por km y € de dieta por día.
- [x] Cuentan los viajes que **empiezan y terminan dentro** del periodo. Días = de la fecha de salida a la de vuelta, las dos incluidas. Km = suma de las jornadas del viaje.
- [x] Gastos de su bolsillo (descripción, importe y fecha), que se suman. Total = nómina + dieta y/o km + gastos, con el desglose y la lista de viajes.
- [x] Datos nuevos en la base de datos (migración) y en la copia de seguridad (que siga leyendo las antiguas).
  - Un viaje que cruza el día de corte no cuenta en ningún periodo: así lo hace su app (lo confirma su descripción de la b20). Día de corte por defecto: el 20.
- Pantalla «Salario», desde Viajes («€ Salario del periodo»): periodo con flechas (no pasa del de hoy), el total en grande con el desglose (nómina, dietas «7 días × 60 €», km «4.707 km × 0,045 €» y gastos), los viajes que cuentan, los gastos (con fecha, borrar y añadir) y «Cómo cobras» (modo, día de inicio, nómina y tarifas), que se guarda al escribir.
- **El periodo va del día N al día anterior del mes siguiente** (del 20 al 19): en su app el día N entraba en dos periodos y un gasto de ese día contaba dos veces.
- Dominio puro: `periodoSalario()` y `calcularSalario()` con `BigDecimal` (tarifas como 0,045 €/km sin errores de redondeo; importes a céntimos). Lo que cobra va en Ajustes (y en la copia); los gastos, en la tabla nueva `gasto` (base de datos 4 → 5) y en la copia. Las copias antiguas se siguen leyendo.
- Probado en el emulador con la copia real del conductor: periodo del 20 oct al 19 nov, su viaje del 13 al 19 nov (7 días, 4.707 km), con 60 €/día y 0,045 €/km → 631,82 €.
- *(29 nov 2026, pedido por Cristina, hecho en la rama de MT-33)* Salario pasa a ser una **pestaña** de la barra de abajo, entre Viajes y Descanso, como en la app del conductor (Зміна, Рейси, Зарплата, Відпочинок); se quita el botón de Viajes. Con cinco pestañas, la letra se encoge un poco si no cabe (en ucraniano, «Відпочинок»).

### MT-60 · Detalles de su app b30 · S · deps: MT-57, MT-55 · *(de su app, b30, 28 nov 2026)*
- [x] «Cuándo salir»: tocar la hora de salida de una opción para cambiarla a mano (p. ej. salir a las 05:00 en vez de a las 04:40); el despertador la sigue. Un ↺ vuelve a la calculada. Si con esa hora el descanso no llega a 9 h, en rojo.
  - Solo vale para la última jornada terminada: al terminar otra, se vuelve a las calculadas (en su app, `dep` y `depFor`).
- [x] «Hora propia» para el despertador: ponerlo a cualquier hora, sin salir de una de las dos opciones.
- [x] Pestaña Descanso: en cada descanso entre jornadas, dónde fue, con la comunidad si es en España (en su app, «E-CAT»; aquí «ES (CAT)», como en Historial).
- Lo demás nuevo de la b30 ya lo tiene esta app de otra forma: los tonos (aquí, los de alarma del móvil) y guardar el archivo de la copia (aquí, con el selector de Android).
- Salida a mano: `SalidasManuales` en Ajustes (de este móvil, no va en la copia ni se pisa al restaurar), `cuandoSalir()` las usa solo para su jornada, `salidaALas()` coge la hora más próxima después del fin y `CambiarSalida` mueve el despertador si estaba puesto para esa opción. Con la salida cambiada, el título dice el descanso real («Descanso de 8 h 05 min»), en rojo si no llega a 9 h.
- «⏰ Despertador a otra hora»: la próxima vez que el reloj marque esa hora (`proximaVezALas()`). El selector de hora ahora es un `DialogoHora` reutilizable.
- Descansos calculados entre jornadas: llevan la comunidad de la jornada anterior (`Descanso.region`, no se guarda en la base de datos) y salen como «ES (CAT)».
- Probado en el emulador: con la copia real del conductor salen «ES (NA)» y «ES (CV)» en Descanso; con una copia de prueba, la salida a las 22:00 da «Descanso de 8 h 05 min» en rojo, el despertar pasa a las 21:00 y ↺ vuelve a las 22:54.

### MT-59 · Ajuste de semanas · M · deps: MT-30 · *(petición del conductor)*
- [x] Para quien empieza a usar la app a mitad de semana: horas de conducción que ya llevaba esta semana y la anterior, ampliaciones a 10 h, reducidos y fin del último descanso semanal.
- [x] Botón «?» que lo explica: se rellena una vez antes de la primera salida; luego solo lo que falte, porque lo de las jornadas ya lo cuenta la app.
- [x] El motor de reglas lo usa como dato conocido (menos «No verificado» al empezar).
- Ajustes → «Ajuste de semanas» (dentro de las reglas), con «ⓘ» que lo explica: la semana (la primera con jornadas), la conducción de esa semana antes de usar la app y la de la anterior, y las ampliaciones y reducidos ya usados (con chips). Va en Ajustes y en la copia. Si después se añaden jornadas de antes y la primera semana cambia, avisa de que hay que revisarlo.
- El motor (`ContextoReglas.ajuste`): la conducción de antes deja de ser un intervalo, la semana anterior para las 90 h es exacta, y las ampliaciones y reducidos de antes cuentan; así no sale «No verificado» al empezar.
- El fin del último semanal no se guarda aparte: el botón «Apuntar el último descanso semanal» abre «Añadir descanso», y así el motor sabe si fue normal o reducido (y su deuda).
- Probado en el emulador con la copia real del conductor (empezó el lunes 2 nov a las 16:10): sin ajuste, la semana del 2 «entre 49 h 50 y 66 h» y «No verificado»; con 0 h antes y 40 h la semana anterior, 49 h 50 y 89 h 50 exactas, y todo «Cumple» menos el descanso semanal (falta apuntar su último semanal).

### MT-61 · Copias de seguridad automáticas · M · deps: MT-17 · *(de su app, b30, 28 nov 2026)* · (con dos ideas del backlog)
- [x] Copia automática **una vez al día** en una carpeta que el conductor elige una vez (Documentos, o una que se sincronice con su nube), como hace su app en el servidor. Se guardan las de los **últimos 14 días**; las más viejas se borran solas.
- [x] Freno de seguridad, como en su app: si en el móvil hay **mucho menos de la mitad** de jornadas que en la última copia, no se copia (para no pisar una buena con datos perdidos) y se avisa: «Restaura la copia».
- [x] En Ajustes → «Copia de seguridad»: «Última copia automática: …», y «Restaurar» con la lista de las copias por día y cuántas jornadas tiene cada una.
- [x] *(antes en el backlog)* «Copiar la copia como texto» para pegarla en Telegram, notas o correo, y «Restaurar desde texto» pegándola. La tiene su app desde la b20.
- [x] *(antes en el backlog)* Si la copia automática está apagada, recordatorio de hacer copia cada 30 días.
- Sin permiso de internet, como hasta ahora: la copia va a una carpeta del móvil (el conductor puede sincronizarla con Google Drive u otra). Su app la guarda en un servidor porque es una página web.
- Hecho así: el conductor elige la carpeta una vez (Ajustes → Copia de seguridad → «Elegir carpeta para la copia automática»), con el selector de carpetas de Android, y la app guarda `mi-tacografo-auto-AAAA-MM-DD.json` **al salir de la app**: una por día, y la de hoy se va actualizando con lo último que apuntó. Las de hace más de 14 días se borran solas. «Copiar ahora», «Cambiar de carpeta» y «Apagar».
- El freno (menos de la mitad de jornadas que la última copia automática) se avisa en Ajustes y en Inicio, con «Copiar igualmente». Al restaurar una copia, el freno se mide desde lo restaurado.
- El recordatorio sale en Inicio si hace 30 días o más de la última copia de cualquier tipo (o de la primera jornada, si nunca hizo ninguna). Con la copia automática funcionando no sale nunca; si deja de funcionar (carpeta borrada), sí.
- Probado en el emulador con la copia real del conductor: copia de 18 jornadas en Documents, al salir se borró una de hace 19 días, la lista enseña por día cuántas jornadas tiene (y «no se puede leer» si está rota), restaurar una de la lista, y copiar como texto y restaurar pegándolo.

---

## E9 · Comodidad para el conductor *(revisión de la app haciendo de camionero, 29 nov 2026)*

> Un agente usó la app en el emulador como un conductor que no la conoce (con prisa, de noche, con guantes). Estas tarjetas salen de lo que encontró; las capturas se quedaron en el ordenador de desarrollo.

### MT-62 · Inicio y «Lo que te queda» · M · (con un **bug**)
- [x] **Bug:** mientras descansa (sin jornada en curso), el descanso abierto no cuenta: tras 149 h en casa, Inicio decía «Descanso semanal: empezar como muy tarde el vie 27 nov» (ya pasado), «Diarios reducidos 1/3» y el informe «Plazo del semanal 199 h (límite 144 h)». Al iniciar la jornada se corrige solo. Causa: `plazoSiguienteSemanal` y los reducidos solo miran descansos cerrados. Un descanso en curso de 24 h o más cuenta ya como semanal: «Descanso semanal en curso desde …», el plazo cuenta desde él y los reducidos vuelven a 0.
- [x] «Cuándo salir»: tras un descanso largo, «Ya puedes salir cuando quieras» en vez de desaparecer; con una hora que deja menos de 9 h, decir por qué no vale («el descanso diario mínimo es 9 h») y avisar antes de poner el despertador.
- [x] Al pulsar «Iniciar jornada»: volver arriba, aviso corto «Jornada iniciada a las 21:14» y sin el error rojo «La hora de fin tiene que ser posterior…» antes de tocar nada. Al finalizar, «Jornada guardada: 530 km».
- [x] El botón principal (Iniciar / Finalizar jornada) siempre a la vista, sin bajar dos pantallas; ciudad, comunidad y observaciones en un «Más datos» plegable.
- [x] Pausas: «Iniciar pausa» deja elegir que empezó hace 0, 5, 10 o 15 min; una de menos de 1 min (pulsada por error) pregunta si se descarta.
- Hecho así: `descansoSemanalEnCurso` (dominio): sin jornada en curso y con 24 h o más desde la última, ese descanso entra en las reglas como un semanal que acaba «ahora» (sin inventarse su deuda mientras no termine). En «Lo que te queda» sale «Descanso semanal: en curso desde el …» con lo que significa (normal o, si sale antes de 45 h, reducido) en vez de un plazo ya pasado.
- El formulario de iniciar o finalizar va justo debajo del estado; ciudad, comunidad y observaciones en «Más datos ▾» (abierto si ya hay algo escrito). La hora automática no da error hasta que pase el minuto. Al iniciar o finalizar, la pantalla vuelve arriba y sale «Jornada iniciada a las 22:13» o «Jornada guardada: 21 km» durante 6 s.
- Pausas: casos de uso `AdelantarPausa` y `DescartarPausa`.
- Probado en el emulador con la copia real del conductor: con 150 h de descanso, «en curso desde el lun 23 nov 16:08», reducidos 0/3 y «Ya has descansado 150 h 04 min: puedes salir cuando quieras»; iniciar y finalizar con su aviso; la pausa pulsada por error se descarta; una salida a las 06:15 dice «No cumple» y pide confirmar el despertador. Después se restauró su copia.

### MT-63 · Comodidad en toda la app · M
- [x] **Con guantes:** todo lo que se toca, de 48 dp como mínimo (mejor 56): las opciones de «Despertar antes de salir», «Quitar», ↺, «Salida ✎» (que sea un botón), las flechas de semana en Exportar e Historial, los 0/1/2/3 del ajuste de semanas y la papelera de los gastos.
- [x] **Teclado:** el campo que se escribe, siempre encima del teclado (en Salario, «Dieta, € por día» queda tapado), y «Siguiente» en el teclado para pasar de km a horas y minutos.
- [x] **País:** botones grandes con sus países habituales (ES, FR, DE…) encima del campo, y que el buscador se vacíe al tocarlo.
- [x] **Textos:** en el informe, «mínimo 9 h» en los descansos (no «límite») y la pausa «No verificado» explicada («Condujiste 7 h 26; a partir de 4 h 30 hace falta una pausa de 45 min…»); número y unidad sin partirse de línea («149 h 04 min», «9 год»).
- [x] **Salario:** aviso arriba si no está configurado («Pon tu nómina y tu dieta ↓») y «Deshacer» al borrar un gasto.
- [x] **Ucraniano:** un solo término para conducción («Керування», no «Водіння») y para viaje («Поїздка», no «Рейс»); fechas sin el año cuando es el actual. Junto con la revisión del conductor (MT-34).
- Hecho así:
  - Flechas ‹ › de Resumen, Exportar, Historial y Salario y la papelera de los gastos, de 56 dp; los chips (antelación del despertador, 0/1/2/3) de 48 dp; «Salida ✎», ↺ y «Quitar» son botones con borde de 48 dp.
  - Teclado: `imePadding()` va ahora antes de `verticalScroll` (antes el hueco del teclado se sumaba dentro del scroll y el campo no subía) y el `NavHost` descuenta la barra de abajo (`consumeWindowInsets`). Los campos de una línea llevan «Siguiente»; las observaciones, salto de línea.
  - País: hasta 6 botones grandes encima del campo (`PreferenciasPaises.rapidos`: recientes y luego habituales) en iniciar, finalizar y editar jornada y en el descanso. El buscador ya se vaciaba al tocarlo.
  - Textos: «(mínimo 9 h 00 min)» en el descanso diario y «Condujiste 7 h 26 min (pausa a partir de 4 h 30 min)» con su explicación, también en el PDF. Número y unidad con espacio de no separación en todas las cadenas (ES y UK).
  - Salario: aviso arriba con «Ponerlas en «Cómo cobras» ↓» (baja hasta allí) y «Gasto borrado · Deshacer» durante 8 s.
  - Ucraniano: «керування» y «поїздка» (con sus declinaciones) en todas las cadenas. Fechas sin el año cuando es el actual (`FormatoFecha`), en los dos idiomas; el nombre propuesto de un viaje, que se guarda, lo sigue llevando.
  - Sin probar en el emulador: los chips de «Cuándo salir» (con sus datos ya ha descansado más de 9 h y no salen).

---

## Backlog futuro (sin planificar)

- Lectura de ficheros `.DDD` de la tarjeta del conductor y comparar con lo apuntado. *El conductor ya probó a leerlos: registro de actividades en TLV, FID 0504, por días y en UTC. Hace falta un archivo reciente que coincida con lo apuntado.*
- Rellenar país y comunidad autónoma con la ubicación al finalizar (idea del conductor). Ojo: `Geocoder` suele necesitar internet y la app no tiene ese permiso a propósito; habría que usar una tabla de fronteras sin conexión.
- Conexión por Bluetooth al tacógrafo VDO (idea del conductor). Investigar antes: no se sabe si admite otro cliente además de VDO Driver.
- Widget de la jornada en curso, y botones en la notificación («Iniciar / Terminar pausa», «Finalizar jornada») para no abrir la app *(revisión del 29 nov)*.
- Pasar de una pestaña a otra deslizando el dedo (la tiene su app, b20).
- En Viajes, el descanso entre un viaje y el siguiente (la tiene su app, b20).
- Art. 9 (ferri/tren) y art. 12 (excepciones) completos.
- Multi-manning (30 h).
- Gráficas mensuales.
- Aviso de pausa por conducción («llevas unas 4 h 15 desde la última pausa») *(revisión del 29 nov)*. Ojo: sin los tramos de conducción solo se puede estimar.
- Modo noche propio en la app (hoy sigue al del móvil) y pantalla encendida mientras se rellena un formulario *(revisión del 29 nov)*.
- Recordatorio al cruzar una frontera para apuntar el país (lo pide el tacógrafo) *(revisión del 29 nov)*.
- Ver las pausas dentro de la ficha de una jornada en Historial *(revisión del 29 nov)*.
- Google Play (prueba cerrada).
