# segury systems_core

Aplicación Android independiente de Termux, creada para reunir el núcleo SEGURY y sus ocho módulos. Termux + Debian pueden utilizarse como entorno de desarrollo; la aplicación instalada funciona como APK autónomo.

## plataformas oficiales

Este proyecto tiene exactamente tres destinos:

- **Android:** aplicación móvil distribuida como APK. El APK es exclusivamente para Android y no está destinado a instalarse en PC.
- **Windows:** aplicación de escritorio independiente, empaquetada como ejecutable `.exe`.
- **Linux:** aplicación de escritorio independiente, empaquetada como ejecutable para Linux.

Windows y Linux usan una interfaz de escritorio propia; no reutilizan el APK. GitHub Actions genera paquetes separados para ambos sistemas.

No se desarrollarán versiones para iOS, macOS ni otras plataformas. El entorno Termux + Debian se utiliza para desarrollo y no es un requisito para ejecutar la app Android.

## versión actual

**0.3.0 — centro de trabajo local en desarrollo.** Incluye interfaz Android con Kotlin y Jetpack Compose, navegación de ocho módulos, voz mediante el motor TTS de Android, respuestas locales básicas del kernel, simulación visual del enlace de alerta, bitácora de ideas y un centro de trabajo con tareas, prioridades, fechas límite, estados persistentes, búsqueda, filtros por estado, orden por prioridad/fecha y aviso de tareas vencidas.

Todo el texto de interfaz y las frases habladas están en minúsculas. La aplicación no solicita permisos de cámara, micrófono, archivos ni red en esta versión.

## estado honesto de los módulos

| módulo | disponible en 0.3.0 |
|---|---|
| 01 · robot antiguo | historia, fallas y lecciones del prototipo |
| 02 · alerta inalámbrica | simulación visual; no transmite radiofrecuencia |
| 03 · tótem 3d | documentación; falta integrar el modelo 3d |
| 04 · esp32 | documentación de arquitectura; no controla placas |
| 05 · segury-ia | comandos locales por reglas; no es un modelo de ia |
| 06 · bitácora | notas persistentes locales por módulo y centro de trabajo con tareas, prioridades, fechas, estados, búsqueda y filtros |
| 07 · seguridad | recomendaciones; no escanea ni protege en tiempo real |
| 08 · visión | diseño conceptual; no activa cámara ni visión artificial |

No se debe interpretar esta versión como antivirus, sistema de vigilancia, controlador de hardware ni asistente de IA generativa. Esas capacidades requieren implementación, permisos, hardware/modelos y pruebas adicionales.

## SEGURY PHONE — módulo launcher independiente

SEGURY PHONE se desarrolla como módulo Android separado en `phone-launcher/`, con identificador `com.segury.phone`. No reemplaza ni modifica el código de la aplicación principal `:app`.

El módulo se registra con los filtros Android `MAIN + HOME + DEFAULT` para que el usuario pueda elegirlo como aplicación de inicio. Conserva también `MAIN + LAUNCHER` para abrirlo desde el cajón de aplicaciones. El cajón consulta solo actividades que declaran `MAIN + LAUNCHER`, muestra su etiqueta e icono reales y abre la actividad seleccionada.

La visibilidad de paquetes se declara mediante un elemento `<queries>` específico para actividades `MAIN/LAUNCHER`. No se solicita `QUERY_ALL_PACKAGES`, acceso root, Accessibility Service, permisos de SMS, llamadas, contactos, cámara, micrófono, archivos, notificaciones ni ubicación. Los ajustes y el selector de launcher son controlados por Android.

La pantalla de inicio no reemplaza la pantalla de bloqueo ni la barra de sistema, no desactiva el launcher anterior y no impide regresar a la aplicación de inicio previa desde Ajustes de Android.

### Compilar SEGURY PHONE

Requisitos: JDK 17, Android SDK Platform 35 y Gradle 8.9 (Android Gradle Plugin 8.7.3).

```bash
gradle --no-daemon :phone-launcher:testDebugUnitTest
gradle --no-daemon :phone-launcher:lintDebug
gradle --no-daemon :phone-launcher:assembleDebug
```

El APK de depuración se genera en `phone-launcher/build/outputs/apk/debug/phone-launcher-debug.apk`. Es un APK de prueba firmado con la clave de depuración; no es una publicación de producción.

El workflow `.github/workflows/phone-launcher-build.yml` ejecuta pruebas unitarias, Android Lint, compilación y verificación de firma/identificador del APK. El artefacto se publica en Actions como `segury-phone-debug-apk`.

### Activar y restaurar el launcher

1. Instala el APK y abre SEGURY PHONE.
2. En Ajustes de SEGURY PHONE, pulsa **Establecer como launcher predeterminado**.
3. Confirma la selección en el diálogo del sistema Android.
4. Para regresar al launcher anterior, abre Ajustes de Android → Aplicaciones → Aplicaciones predeterminadas → Aplicación de inicio y elige el anterior. Los nombres pueden variar por fabricante.

La selección de aplicación de inicio siempre pertenece al usuario y al sistema Android.

## compilar con github actions

El workflow `.github/workflows/android-build.yml` compila `:app:assembleDebug` en cada push a `main` y publica el APK como artefacto `segury-systems-core-debug-apk` durante 14 días.

1. Abre la pestaña **Actions** del repositorio.
2. Selecciona la ejecución más reciente del workflow **android debug apk**.
3. Espera a que termine con estado **success**.
4. Descarga el artefacto `segury-systems-core-debug-apk`.

## compilar localmente

Requisitos: JDK 17, Android SDK con plataforma 35 y Gradle compatible con Android Gradle Plugin 8.7.3.

```bash
gradle --no-daemon :app:assembleDebug
```

El APK se genera en `app/build/outputs/apk/debug/app-debug.apk`.

## privacidad y datos

Las ideas y tareas Android se guardan en las preferencias privadas de la aplicación en el dispositivo y la app desactiva las copias de seguridad automáticas del sistema (`allowBackup=false`). Las ediciones de Windows y Linux mantienen sus propios archivos locales. No existe sincronización entre plataformas ni envío a un servidor. Desinstalar la aplicación o borrar sus datos elimina ese almacenamiento local.

## licencia

MIT. Consulta el archivo `LICENSE`.

## compilación de escritorio (windows y linux)

La edición de escritorio está en `desktop/segury_desktop.py` y utiliza la biblioteca estándar de Python para la interfaz y el almacenamiento local. No requiere Termux, Android ni conexión a un servicio externo.

Para ejecutar desde Python 3.10 o superior:

```bash
python desktop/segury_desktop.py
```

El workflow `.github/workflows/desktop-build.yml` empaqueta por separado un ejecutable de Windows (`.exe`) y uno de Linux mediante PyInstaller. Los artefactos se publican en GitHub Actions durante 14 días.

La edición de escritorio incluye un centro de trabajo operativo: crear tareas, asignar prioridad (normal, alta o urgente), establecer fecha límite opcional, moverlas entre pendiente / en curso / completada, reabrirlas y eliminarlas. También permite buscar por título, filtrar por estado, ordenar por prioridad y fecha, y marcar visualmente las tareas vencidas. Los totales por estado se actualizan al modificar la lista. Las tareas se guardan en `tasks.json` dentro de la carpeta de datos del usuario, con escritura atómica y recuperación segura ante JSON dañado. La bitácora también permanece local. Los datos de cada plataforma son independientes: actualmente no existe sincronización entre Android, Windows y Linux. El workflow ejecuta pruebas automáticas de almacenamiento y ciclo de vida de tareas antes de empaquetar. Las simulaciones no representan control de hardware ni protección antivirus real.
