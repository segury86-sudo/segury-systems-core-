# SEGURY PHONE — Premium Android Launcher

SEGURY PHONE es un launcher Android real e independiente en el módulo Gradle `:phone-launcher`. La app principal SEGURY se mantiene separada.

## Funciones de esta versión de desarrollo

- Registro como aplicación HOME y lanzamiento normal desde el icono de la app.
- Detección de actividades instaladas con `MAIN + LAUNCHER`, etiquetas e iconos.
- Apertura de aplicaciones reales.
- Cajón con búsqueda.
- Escritorio con favoritos persistentes: mantener pulsada una app del cajón la fija o la quita.
- Varias páginas de escritorio deslizables; los favoritos se distribuyen automáticamente entre páginas.
- Mantener pulsada una app fijada para moverla antes/después o quitarla.
- Widgets Android reales mediante `AppWidgetHost`: selección del sistema, configuración del proveedor, visualización y eliminación.
- Controles que abren paneles de configuración oficiales de Android para Wi‑Fi, Internet, Bluetooth, sonido, batería y pantalla.
- Reloj y fecha dinámicos.
- Ajustes para establecer el launcher predeterminado, abrir ajustes Android, información de la app y selector de fondos.

## Compilar

Requisitos: JDK 17, Android SDK 35 y Gradle 8.9 (Android Gradle Plugin 8.7.3).

```bash
gradle --no-daemon :phone-launcher:testDebugUnitTest
gradle --no-daemon :phone-launcher:lintDebug
gradle --no-daemon :phone-launcher:assembleDebug
```

APK: `phone-launcher/build/outputs/apk/debug/phone-launcher-debug.apk`.

GitHub Actions ejecuta pruebas unitarias, Android Lint, build y verificación de firma y package ID. El APK debug es para pruebas, no una release firmada para distribución.

## Seguridad y límites

- No solicita `QUERY_ALL_PACKAGES`; declara visibilidad limitada mediante `<queries>`.
- No solicita permisos de llamadas, SMS, contactos, cámara, micrófono, archivos, ubicación, notificaciones ni Internet.
- No usa root, Accessibility Service, VPN, device admin ni procesos ocultos.
- Los widgets los proporciona cada app y se muestran a través de las APIs oficiales de Android. Un widget puede tener su propia configuración o solicitar permisos bajo el control de Android.
- Los controles rápidos abren paneles oficiales; no simulan cambiar radios o ajustes protegidos.
- El usuario elige y puede abandonar el launcher desde Ajustes de Android.
- No sustituye Android, la pantalla de bloqueo, el marcador, los SMS ni las aplicaciones de sistema. Abre las apps reales instaladas.

## Compatibilidad

Min SDK 26 (Android 8.0). El selector de rol HOME se usa desde Android 10; en versiones anteriores se abre la configuración de aplicación de inicio. Debe verificarse en dispositivos físicos de distintos fabricantes antes de una distribución estable.
