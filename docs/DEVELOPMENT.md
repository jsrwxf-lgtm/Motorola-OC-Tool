# Arquitectura y desarrollo

## Estructura

```text
app/
  src/main/
    AndroidManifest.xml
    aidl/com/jsrwxf/motog86control/IShellService.aidl
    java/com/jsrwxf/motog86control/
      MainActivity.kt
      DisplayModePlan.kt
      ShellSafety.kt
      ShellUserService.kt
      ThemeManager.kt
    res/
  src/test/java/com/jsrwxf/motog86control/ShellSafetyTest.kt
  src/test/java/com/jsrwxf/motog86control/ThemeManagerTest.kt
docs/
```

- `MainActivity` implementa el menú, estado de Shizuku, confirmaciones, consultas, operaciones y restauración manual.
- El interruptor de modo oscuro se movió del menú principal al header de cada pantalla. El `iconTile` del header es clickeable para alternar el tema y muestra el estado visual actual; `ThemeManager.isDarkMode()` y `ThemeManager.toggleDarkMode()` mantienen la preferencia en `SharedPreferences`.
- `IShellService.aidl` define el Binder del UserService. Sus IDs de transacción explícitos deben permanecer coherentes con el contrato de Shizuku, incluido `destroy`.
- `ShellUserService` ejecuta scripts mediante `sh`, espera hasta 60 segundos y devuelve JSON con código de salida y salida limitada.
- `ShellSafety` valida nombres de paquete y escapa valores de shell.
- `ThemeManager` define los temas de color claro/oscuro (`ColoresTema`), la preferencia de modo oscuro persistente en `SharedPreferences` y el helper `tema()` usado por `MainActivity`. Sustituye los valores `Color.rgb()` hardcodeados que estaban repetidos en la UI por una única fuente de colores por tema (consolidación de redundancia de colores).
- El manifest declara el provider requerido por Shizuku; el módulo depende de `dev.rikka.shizuku:api` y `dev.rikka.shizuku:provider`.

## Flujo de una operación

1. La UI solicita confirmación cuando la operación escribe.
2. `ensureAuthorized` comprueba Binder, permiso y UID 2000.
3. `ensureShellService` enlaza el UserService con `Shizuku.bindUserService`.
4. Las consultas ejecutan el script y muestran el resultado.
5. La app no captura estado previo ni hace rollback automático. Las escrituras informan salida/código y la UI describe las acciones manuales disponibles.

No añadas ejecución de comandos al inicio de la app ni aceptes UID root como fallback.

## Requisitos y tareas

- JDK 17.
- Android SDK Platform 37 (Android 17) y Android Build Tools compatibles.
- Android Gradle Plugin 9.5.3.
- Gradle Wrapper 9.6.0.

En Windows PowerShell:

```powershell
.\gradlew.bat test
.\gradlew.bat assembleDebug
.\gradlew.bat assembleRelease
```

En macOS/Linux:

```sh
./gradlew test
./gradlew assembleDebug
./gradlew assembleRelease
```

Las pruebas JVM están en `app/src/test`. Requieren dependencias de Maven en la primera ejecución. Para validar integración real hace falta un dispositivo con Shizuku iniciado como UID 2000, la autorización concedida y Android SDK/ADB; los tests JVM no ejecutan comandos del teléfono.

## Firma local

El release se firma si existe `~/.android/motog86-control-release.properties` con estas claves:

```properties
storeFile=/ruta/privada/a/keystore.p12
storePassword=REEMPLAZAR
keyAlias=REEMPLAZAR
keyPassword=REEMPLAZAR
```

En Windows usa rutas con `/` en el archivo de propiedades, por ejemplo `C:/Users/usuario/.android/keystore.p12`. Mantén el keystore y sus contraseñas fuera de Git y con copia de respaldo. Perder el certificado impide firmar actualizaciones que Android acepte sobre la instalación existente. Si el archivo no está presente, `assembleRelease` genera un APK sin firmar; si está incompleto, Gradle falla explícitamente.

El artefacto está en `app/build/outputs/apk/release/app-release.apk`. La versión de Android (`versionCode`/`versionName`) se configura en `app/build.gradle.kts` y es independiente del tag de GitHub.

## Publicación

La release pública actual es [v1.5](https://github.com/jsrwxf-lgtm/Motorola-OC-Tool/releases/tag/v1.5). Incluye el APK Android `versionName 1.5`, `versionCode 6` y el archivo `MotoG86Control-v1.5-source.zip`. El tag de GitHub es independiente de la versión Android. Para una publicación posterior:

1. Incrementa `versionCode` y actualiza `versionName`.
2. Ejecuta tests y `assembleRelease`; valida firma/alineación del APK.
3. Crea un tag de release en el commit que contiene ese código.
4. Adjunta el APK firmado y el código fuente de ese mismo commit.
5. Conserva la clave de firma; no la adjuntes a la release ni al repositorio.

El archivo de fuente de cada release se genera desde el commit etiquetado y no incluye cachés, artefactos de compilación ni secretos locales.
