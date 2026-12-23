# segury systems_core

Aplicación Android independiente de Termux, creada para reunir el núcleo SEGURY y sus ocho módulos. Termux + Debian pueden utilizarse como entorno de desarrollo; la aplicación instalada funciona como APK autónomo.


## plataformas oficiales

Este proyecto tiene únicamente dos destinos:

- **Android:** aplicación móvil distribuida como APK. El APK es exclusivamente para Android y no está destinado a instalarse en PC.
- **PC:** tendrá una compilación de escritorio independiente, con su propio instalador/paquete. No se reutilizará el APK como instalador de PC.

No se desarrollarán versiones para iOS ni para otras plataformas móviles. El entorno Termux + Debian se utiliza para desarrollo y no es un requisito para ejecutar la app Android.

## versión actual

**0.2.0 — base funcional en desarrollo.** Incluye interfaz Android con Kotlin y Jetpack Compose, navegación de ocho módulos, voz mediante el motor TTS de Android, respuestas locales básicas del kernel, simulación visual del enlace de alerta y bitácora persistente de ideas por módulo mediante almacenamiento privado local.

Todo el texto de interfaz y las frases habladas están en minúsculas. La aplicación no solicita permisos de cámara, micrófono, archivos ni red en esta versión.

## estado honesto de los módulos

| módulo | disponible en 0.2.0 |
|---|---|
| 01 · robot antiguo | historia, fallas y lecciones del prototipo |
| 02 · alerta inalámbrica | simulación visual; no transmite radiofrecuencia |
| 03 · tótem 3d | documentación; falta integrar el modelo 3d |
| 04 · esp32 | documentación de arquitectura; no controla placas |
| 05 · segury-ia | comandos locales por reglas; no es un modelo de ia |
| 06 · bitácora | notas persistentes locales por módulo |
| 07 · seguridad | recomendaciones; no escanea ni protege en tiempo real |
| 08 · visión | diseño conceptual; no activa cámara ni visión artificial |

No se debe interpretar esta versión como antivirus, sistema de vigilancia, controlador de hardware ni asistente de IA generativa. Esas capacidades requieren implementación, permisos, hardware/modelos y pruebas adicionales.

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

Las ideas se guardan en las preferencias privadas de la aplicación en el dispositivo. No se envían a un servidor. Desinstalar la aplicación o borrar sus datos elimina ese almacenamiento local.

## licencia

MIT. Consulta el archivo `LICENSE`.
