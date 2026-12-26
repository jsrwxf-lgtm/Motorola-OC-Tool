# Moto G86 Control

Aplicación Android nativa para gestionar opciones de rendimiento, resolución de pantalla, compilación ART, Game Mode/ANGLE, paquetes, diagnósticos y restauración manual en dispositivos compatibles.

## Funciones

El menú principal reúne las operaciones del dispositivo:

| Opción | Descripción |
|---|---|
| 1 · Full OC / Boost Extremo | Aplica un perfil experimental de ajustes de software. No realiza overclock de CPU o GPU. |
| 2 · Compilación ART | Solicita compilaciones `speed` o `speed-profile` para paquetes. |
| 3 · Resolución de pantalla | Elige presets, define resolución/densidad personalizadas o restaura la resolución nativa. |
| 4 · Game Mode por juego | Gestiona modos de juego, downscale/FPS y selección de driver ANGLE por paquete. |
| 5 · Verificar estado real | Consulta ajustes, pantalla, energía, temperatura y valores relacionados con los perfiles. |
| 6 · Monitor térmico | Muestra lecturas térmicas y de batería que actualiza mientras está abierto. |
| 7 · Restaurar configuraciones normales | Restablece los ajustes persistentes administrados por el perfil, la pantalla y estados compatibles. |
| 8 · Escaneo ADB | Genera y permite exportar un reporte de diagnóstico local. |
| 9 · Gestión de juegos, caché y suspensión | Lista paquetes y ofrece acciones de caché, suspensión y Game Mode. |
| D · Modo oscuro | Ahora en el header (parte superior) de cada pantalla: toca el icono del header para alternar entre tema claro y oscuro; la preferencia se guarda y persiste entre sesiones. |

Consulta la [guía de uso](docs/USER_GUIDE.md) para conocer cada opción, sus límites y resultados esperados.

## Requisitos y puesta en marcha

- Android 8.0 (API 26) o posterior.
- [Shizuku](https://shizuku.rikka.app/) instalado e iniciado en el mismo dispositivo.
- Shizuku ejecutándose como **ADB shell (UID 2000)**. La app rechaza UID root.
- Permiso de Shizuku concedido a Moto G86 Control.

1. Instala [MotoG86Control-v1.5.apk](https://github.com/jsrwxf-lgtm/Motorola-OC-Tool/releases/tag/v1.5) desde GitHub Releases.
2. Inicia Shizuku siguiendo sus instrucciones. En Android 11 o posterior puede iniciarse en el teléfono mediante depuración inalámbrica, sin PC después de la configuración.
3. Abre Moto G86 Control y concede el permiso cuando Shizuku lo solicite.
4. Comprueba el acceso con **Verificar estado real** antes de aplicar cambios.

La app no inicia Shizuku, no obtiene privilegios por sí sola y no ejecuta comandos al abrirse. Las operaciones de escritura requieren confirmación y muestran el código de salida y la respuesta del sistema. La disponibilidad de cada comando depende de Android y del fabricante.

## Seguridad y restauración

La app no guarda snapshots ni hace rollback automático. Reiniciar el teléfono no garantiza que se eliminen los ajustes persistentes. La opción **Restaurar configuraciones normales** restablece los valores predeterminados de las configuraciones persistentes administradas por la opción 1, elimina overrides de pantalla y limpia también las propiedades gráficas `debug.*` del perfil; no recupera valores personalizados anteriores ni modifica ART o Game Mode. La limpieza de listas ANGLE requiere confirmación aparte.

Los nombres Full OC / Boost Extremo describen un perfil experimental de software, no un overclock. Game Mode, ANGLE, ART, downscale y FPS pueden no estar disponibles en todas las ROM y no garantizan mejoras de rendimiento. Lee [Seguridad, permisos y restauración manual](docs/SAFETY_AND_RESTORATION.md) antes de aplicar cambios.

## Guías

- [Guía de instalación y solución de problemas](docs/GETTING_STARTED.md)
- [Guía de uso y menú completo](docs/USER_GUIDE.md)
- [Seguridad, permisos y restauración manual](docs/SAFETY_AND_RESTORATION.md)
- [Arquitectura y desarrollo](docs/DEVELOPMENT.md)

## Compilar y probar

El proyecto usa `minSdk 26`, `compileSdk 37` y `targetSdk 37` (Android 17), JDK 17, Gradle 9.6.0 y Android Gradle Plugin 9.5.3. Compila y ejecuta las pruebas con:

```powershell
.\gradlew.bat test
.\gradlew.bat assembleRelease
```

Para macOS/Linux usa `./gradlew`. El APK queda en `app/build/outputs/apk/release/`. La release [v1.5](https://github.com/jsrwxf-lgtm/Motorola-OC-Tool/releases/tag/v1.5) incluye el APK firmado y el código fuente.
