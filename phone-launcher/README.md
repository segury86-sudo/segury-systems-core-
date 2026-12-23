# SEGURY PHONE — Premium Android Launcher

**Versión del módulo:** 0.3.0  
**Package ID:** `com.segury.phone`

SEGURY PHONE es un launcher Android real e independiente en el módulo Gradle `:phone-launcher`. La aplicación principal SEGURY se mantiene separada.

## Funciones incluidas

- Registro como aplicación HOME y lanzamiento normal desde el icono de la app.
- Detección de actividades instaladas con `MAIN + LAUNCHER`, etiquetas e iconos reales.
- Apertura de aplicaciones reales y búsqueda en el cajón.
- Escritorio con favoritos persistentes.
- Varias páginas deslizables; los favoritos se distribuyen automáticamente entre páginas.
- Mantener pulsada una app fijada para moverla antes/después o quitarla.
- Personalización de escritorio: 3, 4 o 5 columnas y opción para mostrar u ocultar nombres de iconos. Preferencias guardadas localmente.
- Widgets Android reales mediante `AppWidgetHost`: selector del sistema, configuración del proveedor, visualización y eliminación.
- Accesos a paneles oficiales de Android para Wi‑Fi, Internet, Bluetooth, volumen, batería y pantalla.
- Reloj y fecha dinámicos.
- Ajustes para elegir SEGURY PHONE como launcher, abrir ajustes Android, información de la app y selector de fondos.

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
