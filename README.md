# segury systems_core

Aplicación Android independiente de Termux, creada para reunir el núcleo SEGURY y sus ocho módulos. El desarrollo se compila con GitHub Actions y Gradle; una vez instalada, la aplicación no necesita Termux.

## estado real de esta versión

**versión 0.1.0 — base inicial de desarrollo.** Incluye una interfaz oscura con acentos cian, ocho módulos navegables, diálogo básico del kernel, voz mediante el motor TTS instalado en Android y una bitácora de ideas guardada localmente. El módulo de alerta es una simulación visual.

Todavía no incluye un modelo de IA local, modelos 3D, integración ESP32, acceso a cámara, visión artificial ni análisis antivirus. Las pantallas de esos módulos identifican explícitamente su estado conceptual o pendiente. No se debe interpretar esta versión como protección antivirus del dispositivo.

## compilar

El workflow `.github/workflows/android-build.yml` compila `:app:assembleDebug` en cada push a `main` y publica el APK como artefacto `segury-systems-core-debug-apk` durante 14 días. También se puede ejecutar manualmente desde GitHub Actions.

Requisitos locales: JDK 17, Android SDK con plataforma 35 y Gradle compatible con Android Gradle Plugin 8.7.3.

## estructura

- `app/`: aplicación Android Kotlin + Jetpack Compose.
- `.github/workflows/`: compilación automatizada.

## privacidad

Las ideas se guardan en preferencias locales de la aplicación. La aplicación no solicita permisos de cámara, micrófono, almacenamiento ni red en esta versión.

## licencia

MIT. Consulta el archivo `LICENSE`.
