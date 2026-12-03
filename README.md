# Mi Tacógrafo

[![CI](https://github.com/Cristina-Ch-Dr/Mi-Tacografo/actions/workflows/ci.yml/badge.svg?branch=develop)](https://github.com/Cristina-Ch-Dr/Mi-Tacografo/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/Cristina-Ch-Dr/Mi-Tacografo?include_prereleases&label=versi%C3%B3n)](https://github.com/Cristina-Ch-Dr/Mi-Tacografo/releases)
[![Licencia: MIT](https://img.shields.io/badge/licencia-MIT-blue)](LICENSE)

App Android **sin conexión** que sustituye la libreta de papel de un conductor profesional de camión. Apunta las jornadas, los kilómetros, la conducción y los descansos, avisa antes de pasarse de horas y comprueba todo contra el **Reglamento (CE) 561/2006** sobre tiempos de conducción y descanso.

Está hecha para un conductor real, que la usa a diario en rutas internacionales por Europa. Por eso las decisiones de diseño salen de su día a día: botones grandes, pocos pasos, que funcione sin cobertura y que **nunca invente un dato que no tiene**.

> Las capturas usan datos inventados.

| Inicio | Lo que te queda | Informe de la semana |
|:---:|:---:|:---:|
| <img src="docs/capturas/inicio.png" width="250" alt="Inicio con la jornada en curso y el próximo aviso"> | <img src="docs/capturas/semana.png" width="250" alt="Contadores de conducción de la semana y de dos semanas"> | <img src="docs/capturas/informe.png" width="250" alt="Reglas de la semana: Cumple y No verificado"> |
| **Historial** | **Viajes** | **Descansos** |
| <img src="docs/capturas/historial.png" width="250" alt="Historial por semanas con totales y estado"> | <img src="docs/capturas/viajes.png" width="250" alt="Viaje en curso y viajes anteriores"> | <img src="docs/capturas/descanso.png" width="250" alt="Descansos clasificados automáticamente"> |
| **Salario** | **Tema oscuro** | **En ucraniano** |
| <img src="docs/capturas/salario.png" width="250" alt="Salario del mes: nómina, dietas y kilómetros"> | <img src="docs/capturas/oscuro.png" width="250" alt="Inicio con el tema oscuro"> | <img src="docs/capturas/ucraniano.png" width="250" alt="Inicio en ucraniano"> |

## Qué hace

- **Jornadas** en un toque: empezar, pausar y terminar, con la hora, los km y la conducción que marca el tacógrafo. También se añaden jornadas pasadas.
- **Avisos** a su hora (12 h 30, 13 h, 14 h 30 y 15 h desde el inicio), aunque el móvil esté en reposo, y un **despertador** para el fin del descanso.
- **«Lo que te queda»**: conducción de la semana y de dos semanas, días ampliados, diarios reducidos, cuándo empieza como muy tarde el descanso semanal y cuántas horas quedan por compensar.
- **Reglamento 561/2006**: conducción diaria, semanal y bisemanal, pausas, descansos diarios (normal, reducido y fraccionado 3 + 9), semanales (normal y reducido) y sus compensaciones, en transporte internacional y nacional.
- **Viajes**, **descansos clasificados solos** y **salario** del mes (nómina, dietas, kilómetros y gastos).
- **Informes en PDF y CSV**, y **copias de seguridad** en JSON, con copia automática diaria.
- En **español y ucraniano**, con tema claro y oscuro, y adaptada a horizontal y a tablet.

## Decisiones técnicas

### Arquitectura hexagonal en módulos Gradle

El dominio es **Kotlin puro**: no sabe nada de Android, de Room ni de Compose. Define puertos (interfaces) y la app los implementa con adaptadores. Así el motor de reglas se prueba sin emulador y la base de datos o la interfaz se pueden cambiar sin tocarlo.

```mermaid
flowchart TB
    subgraph app["app · adaptadores de entrada y plataforma"]
        UI["Compose UI"] --> VM["ViewModels<br/>(StateFlow)"]
        PLAT["platform/<br/>alarmas · notificaciones · PDF · CSV"]
    end
    subgraph domain["core:domain · Kotlin puro"]
        UC["Casos de uso"] --> RULES["Motor de reglas 561/2006"]
        UC --> PORTS["Puertos<br/>JornadaRepository · SettingsRepository<br/>AlarmScheduler · Clock · BackupPort…"]
    end
    subgraph data["core:data · adaptadores de salida"]
        ROOM["Room"]
        DS["DataStore"]
        JSON["Copia JSON"]
    end
    VM --> UC
    PLAT -. implementa .-> PORTS
    ROOM -. implementa .-> PORTS
    DS -. implementa .-> PORTS
    JSON -. implementa .-> PORTS
```

- `core:domain` solo depende de la librería estándar de Kotlin, de `coroutines-core` y de `javax.inject`.
- Las entidades de Room no salen de `core:data`: se convierten en modelos del dominio.
- El dominio devuelve **códigos, no textos**. La interfaz los traduce, y por eso añadir un idioma es solo añadir un `strings.xml`.

### «No verificado»: no inventar datos

La libreta solo tiene el total de conducción del día, no cuándo se condujo. Una app que diera «Cumple» sin saberlo sería peligrosa. Cada regla devuelve **Cumple**, **Excedido** o **No verificado**, y cuando un dato es incierto calcula un **intervalo**:

```
si el máximo posible ≤ límite  → Cumple
si el mínimo posible > límite  → Excedido
si no                          → No verificado (y explica por qué)
```

Por ejemplo, una jornada que cruza la medianoche del domingo reparte su conducción entre dos semanas de una forma que la app no conoce. Si incluso en el peor reparto ninguna semana pasa de 56 h, el resultado es «Cumple» sin inventar nada. Se ve en la captura del informe: «entre 51 h 50 min y 54 h 17 min (límite 90 h)».

### Sin permiso de Internet

La app **no pide `INTERNET`**: Android garantiza que los datos no salen del móvil. No hay cuentas, servidores ni analítica. Los datos solo salen en las copias y los informes que el conductor decide compartir.

### Fechas: `Instant` + `ZoneId`

Cada registro guarda el instante en UTC y la zona horaria del lugar donde ocurrió. Las duraciones se calculan con instantes, así que un cambio de hora en octubre o una jornada que empieza en Madrid y acaba en Kiev dan la duración correcta. La semana legal (de lunes 00:00 a domingo 24:00) se mide en una zona de referencia configurable.

### Otras decisiones

- **Alarmas exactas** con `AlarmManager.setExactAndAllowWhileIdle`. WorkManager no es puntual, y un aviso de «te quedan 30 min» que llega tarde no sirve. Se reprograman al reiniciar el móvil.
- **PDF con la API nativa** (`android.graphics.pdf.PdfDocument`), sin iText: su licencia AGPL obligaría a publicar todo el proyecto bajo AGPL.
- **Compatibilidad desde Android 8.0 (API 26)** hasta la última versión. Todo lo que depende de la versión va detrás de `Build.VERSION.SDK_INT` o de las clases `*Compat`.

## Calidad

- **Más de 400 tests**:
  - unos 260 en el dominio: cada regla con sus casos límite, cambios de hora y jornadas entre países;
  - Room y la copia de seguridad, con base de datos en memoria y Robolectric;
  - ViewModels, con un reloj y repositorios falsos;
  - tests instrumentados: el PDF real y un recorrido completo de principio a fin con Hilt de pruebas.
- **GitHub Actions** en cada PR:
  - ktlint con las reglas de Compose, tests, Android Lint y compilación;
  - tests instrumentados en emulador con la API mínima (26) y una reciente (36).
- **Releases automáticas**: cada tag `v*` firma el APK con un keystore guardado en los *secrets* y lo publica en GitHub Releases.
- **Gitflow** (`main`, `develop`, `feature/MT-xx-…`) y commits convencionales.
- **Kanban** con criterios de hecho: [docs/KANBAN.md](docs/KANBAN.md).

## Stack

| | |
|---|---|
| Lenguaje | Kotlin 2.4, coroutines y Flow |
| Interfaz | Jetpack Compose, Material 3, Navigation Compose con rutas *type-safe* |
| Arquitectura | Hexagonal (puertos y adaptadores), MVVM con `StateFlow` y estado inmutable |
| Datos | Room (con migraciones y esquemas exportados), DataStore, kotlinx.serialization |
| Inyección | Hilt |
| Tests | JUnit, kotlinx-coroutines-test, Robolectric, Compose UI Test, Hilt testing |
| Calidad | ktlint (`ktlint_official` + compose-rules), Android Lint |
| Build | Gradle Kotlin DSL, Version Catalog, KSP |
| CI/CD | GitHub Actions, android-emulator-runner |

## Estructura

```
app/            Interfaz (Compose), ViewModels, navegación y plataforma Android
                (alarmas, notificaciones, PDF, CSV, archivos de copia)
core/domain/    Modelo, motor de reglas 561/2006, casos de uso y puertos. Kotlin puro
core/data/      Room, DataStore y copia de seguridad en JSON
docs/           Especificación técnica, Kanban y capturas
```

## Compilar y probar

Hace falta Android Studio (o el SDK de Android) y un JDK 17 o posterior.

```bash
# APK de depuración
./gradlew :app:assembleDebug

# Lo mismo que la CI: estilo, tests, lint y compilación
./gradlew ktlintCheck :core:domain:test :core:data:testDebugUnitTest :app:testDebugUnitTest \
          :core:data:lintDebug :app:lintDebug :app:assembleDebug
```

Tests instrumentados en un emulador o un móvil conectado:

```bash
./gradlew :app:connectedDebugAndroidTest
```

> ⚠️ `connectedDebugAndroidTest` desinstala la app al terminar y **borra sus datos**. En un dispositivo con datos de verdad, instala los dos APK (`app-debug.apk` y `app-debug-androidTest.apk`) con `adb install -r` y lanza `adb shell am instrument -w com.cristinachdr.mitacografo.test/com.cristinachdr.mitacografo.HiltTestRunner`.

Para una versión release firmada en local, copia `keystore.properties.example` como `keystore.properties`, rellénalo y ejecuta `./gradlew :app:assembleRelease`.

## Instalar

Descarga el APK de la última versión en [Releases](https://github.com/Cristina-Ch-Dr/Mi-Tacografo/releases) e instálalo (hay que permitir «Instalar apps desconocidas»). Las actualizaciones se instalan encima y conservan los datos.

## Documentación

- [Especificación técnica](docs/ESPECIFICACION.md): reglas del reglamento, diseño del motor, modelo de datos, tests y CI.
- [Plan Kanban](docs/KANBAN.md): épicas, tarjetas y lo que se ha ido haciendo.

## Aviso legal

Mi Tacógrafo es una herramienta personal de apoyo. **No sustituye al tacógrafo** ni a sus registros oficiales y no tiene validez ante una inspección. Los cálculos son orientativos y dependen de los datos introducidos.

## Licencia

[MIT](LICENSE) © 2026 Cristina Chvartatska Drukholska

---

### In English

Offline Android app (Kotlin, Jetpack Compose, Room, Hilt) that replaces a truck driver's paper logbook: it records work days, mileage, driving time and rest periods, sends exact-time reminders and checks everything against **EU Regulation (EC) 561/2006**. It follows a **hexagonal architecture** with a pure-Kotlin domain. Its rules engine never assumes missing data: each rule is *Compliant*, *Exceeded* or **Not verified**, using interval arithmetic. It requests **no INTERNET permission** and stores every timestamp as `Instant` + `ZoneId`. More than 400 tests and CI on GitHub Actions, including emulator tests on API 26 and 36. UI in Spanish and Ukrainian.
