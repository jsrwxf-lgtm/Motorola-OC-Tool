# Moto G86 Control

Aplicación Android nativa para portar el menú de `BoostG86Power.bat` al propio teléfono. La pantalla principal conserva las opciones **0–11** y ofrece submenús de ART, Game Mode/ANGLE, gestión de paquetes y snapshots. La app no necesita un PC una vez instalada.

## Requisito de acceso

Los comandos `settings`, `cmd`, `wm`, `device_config`, `pm` y otros que modifican el sistema requieren identidad **ADB shell**. Android no concede esa identidad a una app normal. La app usa la API y el provider oficial de Shizuku, más un UserService Binder que ejecuta como UID shell 2000; no invoca root, no simula permisos y **no inicia ni autoriza comandos al abrirse**.

1. Instala e inicia Shizuku en el mismo teléfono mediante depuración inalámbrica, para que el servicio use el UID ADB shell (2000). El modo root se rechaza.
2. Concede a Moto G86 Control el permiso que solicita Shizuku.
3. Toca de nuevo la acción deseada; cada operación que cambia el sistema presenta confirmación antes de ejecutarse.

Si Shizuku no está conectado o el permiso no fue concedido, las operaciones se detienen y la pantalla de estado distingue entre servicio desconectado, permiso pendiente e identidad incorrecta. El estado se actualiza al recibir/perder el Binder y al volver a primer plano; también se puede tocar la tarjeta para actualizarlo. Algunos comandos seguirán siendo rechazados por la ROM, el OEM o Android 17; la app muestra salida y código de retorno en vez de dar por hecho que funcionaron.

## Alcance y seguridad

- **Full OC / Boost no hace overclock real.** Reproduce intentos de ajustes userspace/debug del BAT, incluidos Doze, límites reportados, propiedades debug, procesos y energía. Android puede ignorar o bloquear muchos. El perfil puede elevar consumo/temperatura, perjudicar autonomía o estabilidad; úsalo solo si entiendes cada cambio.
- La temperatura y los diagnósticos son de solo lectura. La pantalla térmica consulta cada tres segundos hasta cerrarla.
- Los cambios de tamaño de pantalla, perfiles agresivos, listas ANGLE y ajustes administrados capturan un snapshot local antes de aplicarse. Si falla una operación con snapshot, se intenta restaurarlo automáticamente. El menú 11 permite capturar, restaurar y comparar el último snapshot.
- El snapshot incluye las claves `settings` administradas, claves `device_config` del perfil, tamaño/densidad override y `game_overlay` al cambiar downscale/FPS. Se guarda en el almacenamiento privado de la app y se pierde al borrar sus datos/desinstalarla.
- No puede restaurar propiedades `setprop` (algunas son persistentes), estado Game Mode, compilación ART ni acciones puntuales. El estado anterior de estos elementos no se expone de forma portable; usa los comandos reset/perfilado correspondientes. El restablecimiento de fábrica conserva ANGLE salvo que confirmes limpiarlo.
- Los resultados de `speed`, resolución, FPS, ANGLE y ajustes OEM dependen del dispositivo. Game Mode/ANGLE no garantizan más rendimiento; downscale o FPS solicitados pueden no estar soportados.
- El escaneo genera un reporte de solo lectura local y ofrece exportarlo mediante el selector de documentos del sistema. El usuario elige el destino; no se envía por red.

## Compilar

Proyecto Gradle Kotlin/Android, `minSdk 26`, `compileSdk 37` y `targetSdk 37` (Android 17). Usa JDK 17 y Android SDK Platform 37. El wrapper fija Gradle 9.6.0 y Android Gradle Plugin 9.5.3:

```text
gradlew.bat test
gradlew.bat assembleRelease
```

El APK se genera en `app/build/outputs/apk/release/`. Si existe `~/.android/motog86-control-release.properties` con `storeFile`, `storePassword`, `keyAlias` y `keyPassword`, Gradle firma el release; de lo contrario genera un APK sin firmar. Conserva una copia segura de la clave y sus contraseñas para poder actualizar la app, y nunca las guardes en el repositorio. Las pruebas unitarias cubren la validación de nombres de paquete y el quoting de argumentos de shell. La primera compilación descarga Android Gradle Plugin, Shizuku API y los paquetes SDK faltantes.
