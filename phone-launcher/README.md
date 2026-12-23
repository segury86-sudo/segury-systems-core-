# SEGURY PHONE — Premium Android Launcher

SEGURY PHONE es un launcher Android real e independiente dentro de este repositorio, aislado en el módulo Gradle `:phone-launcher`. No sustituye la app principal `:app`.

## Funciones implementadas

- Se registra ante Android como actividad HOME mediante `MAIN + HOME + DEFAULT`.
- Conserva una actividad `MAIN + LAUNCHER` para iniciar el launcher desde el cajón normal.
- Solicita el rol HOME al usuario con `RoleManager.ROLE_HOME` en Android 10+.
- Descubre actividades instaladas que declaran `MAIN + LAUNCHER`, muestra sus etiquetas e iconos y abre las actividades reales.
- Incluye cajón de aplicaciones con búsqueda.
- Reloj y fecha dinámicos.
- Actualización de la lista de apps al volver a primer plano o solicitar refresco.
- Ajustes funcionales para abrir el selector de fondos, ajustes de Android y ficha de la aplicación.

## Construcción

Desde la raíz del repositorio, con JDK 17, Android SDK 35 y Gradle 8.9:

```bash
gradle --no-daemon :phone-launcher:testDebugUnitTest
gradle --no-daemon :phone-launcher:lintDebug
gradle --no-daemon :phone-launcher:assembleDebug
```

APK: `phone-launcher/build/outputs/apk/debug/phone-launcher-debug.apk`.

GitHub Actions automatiza pruebas, Lint, build y verificación del APK. El artefacto debug sirve para probar; no es una release firmada para distribución.

## Política de seguridad

- No solicita `QUERY_ALL_PACKAGES`; usa visibilidad declarativa acotada con `<queries>`.
- No usa root, Accessibility Service, VPN, servicios ocultos ni administración del dispositivo.
- No solicita permisos de llamadas, SMS, contactos, cámara, micrófono, archivos, ubicación o notificaciones.
- No altera radios, ajustes protegidos ni la pantalla de bloqueo.
- El usuario elige y puede abandonar el launcher mediante Ajustes de Android.
- No recopila ni transmite datos; el módulo no declara permiso de Internet.
- Solo abre actividades de inicio exportadas por las aplicaciones instaladas.

## Compatibilidad

Min SDK 26 (Android 8.0). Se utiliza el selector de rol HOME desde Android 10; en versiones anteriores se abre la pantalla de ajustes de aplicación de inicio.
