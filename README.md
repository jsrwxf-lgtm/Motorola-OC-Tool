# Moto G86 Control

Aplicación Android nativa para llevar al teléfono el menú de `BoostG86Power.bat`. Conserva el flujo principal **0–10** e incorpora submenús de resolución de pantalla, compilación ART, Game Mode/ANGLE, paquetes, diagnósticos y restauración manual.

## Inicio rápido

1. Instala Moto G86 Control y Shizuku en el mismo teléfono.
2. Inicia Shizuku mediante depuración inalámbrica. Para esta app el servidor debe usar identidad ADB shell, UID **2000**; la ejecución como root se rechaza.
3. Abre Moto G86 Control. Si la tarjeta de estado indica que falta autorización, tócala y aprueba el permiso en Shizuku.
4. Elige una función. Las operaciones de escritura solicitan confirmación y muestran la salida/código de cada comando.

La app no obtiene privilegios por sí sola, no ejecuta comandos al abrirse y no inicia Shizuku. Los comandos pueden fallar según Android, la ROM o el fabricante.

## Guías

- [Guía de instalación y solución de problemas](docs/GETTING_STARTED.md)
- [Guía de uso y menú completo](docs/USER_GUIDE.md)
- [Seguridad, permisos y restauración manual](docs/SAFETY_AND_RESTORATION.md)
- [Arquitectura y desarrollo](docs/DEVELOPMENT.md)

## Requisitos y compilación

El proyecto usa `minSdk 26`, `compileSdk 37` y `targetSdk 37` (Android 17), JDK 17, Gradle 9.6.0 y Android Gradle Plugin 9.5.3. Compila y ejecuta las pruebas con:

```powershell
.\gradlew.bat test
.\gradlew.bat assembleRelease
```

Para macOS/Linux usa `./gradlew`. El APK queda en `app/build/outputs/apk/release/`. La release [v1.1](https://github.com/jsrwxf-lgtm/Motorola-OC-Tool/releases/tag/v1.1) incluye el APK firmado y el código fuente.
