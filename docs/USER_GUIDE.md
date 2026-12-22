# Guía de uso

## Convenciones

- El menú principal conserva la numeración `0–11`.
- Las consultas marcadas como lectura no modifican deliberadamente el sistema.
- Una operación de escritura solicita confirmación. Lee el aviso antes de continuar.
- El resultado muestra código de salida y texto del comando; un intento no implica que Android haya aceptado el cambio.
- La app requiere Shizuku autorizado como UID 2000. La autorización se solicita al tocar la tarjeta de estado o al iniciar una operación.

## Menú principal

| Opción | Función |
|---|---|
| 0 · Salir | Cierra la pantalla de la aplicación. |
| 1 · Full OC / Boost EXTREMO | Solicita una secuencia experimental de siete grupos de cambios de energía, Doze, refresco, procesos, propiedades gráficas y cachés. No es overclock real. No guarda valores previos ni revierte automáticamente si falla un paso. La opción 8 restablece los ajustes persistentes que administra el perfil, pero no recupera valores personalizados ni garantiza revertir propiedades temporales. |
| 2 · Compilación ART | Abre las opciones para compilar todos los paquetes en `speed`, solicitar `speed-profile` para todos, compilar un paquete/juego en `speed` o volver a solicitar `speed-profile`. La compilación puede consumir tiempo y almacenamiento; los resultados dependen de Android. |
| 3 · Activar modo 1080p | Aplica y verifica el override `1080x2400` y `400 dpi`. Si no se confirma la lectura, informa error e intenta quitar los overrides. |
| 4 · Restaurar resolución nativa | Quita los overrides `wm size` y `wm density`; el sistema vuelve a los valores físicos del panel. |
| 5 · Game Mode por juego | Solicita el nombre de paquete y abre las acciones de Game Mode, overlays y selección de driver. |
| 6 · Verificar estado real | Consulta ajustes, propiedades, energía, Doze, pantalla, temperatura y valores relacionados con los perfiles administrados. Es una comprobación de estado, no una prueba de rendimiento. |
| 7 · Monitor térmico | Muestra datos de `thermalservice` y batería en modo de solo lectura. Actualiza cada tres segundos hasta cerrar el diálogo. |
| 8 · Restaurar configuraciones normales (sin ART) | Restablece los ajustes persistentes de la opción 1, la resolución/densidad y los modos térmico/potencia/Doze. ART y Game Mode no se modifican. Solicita confirmación adicional para limpiar las listas ANGLE. |
| 9 · Escaneo ADB | Genera un reporte de diagnóstico de solo lectura y permite elegir dónde exportarlo. Puede incluir propiedades del dispositivo, ajustes y paquetes instalados. |
| 10 · Gestión de juegos, caché y suspensión | Lista paquetes de terceros, solicita trim de cachés, suspende/reanuda un paquete o aplica Game Mode performance a candidatos heurísticos. |
| 11 · Reinicio y restauración manual | Explica qué cambios pueden persistir y qué opciones usar para retirarlos manualmente. |

## Game Mode y ANGLE

Después de elegir un paquete, el submenú permite:

- solicitar Game Mode `performance` o `battery`, o restablecer el modo predeterminado;
- establecer downscale (`0.75`, `0.80`, `0.85` o `1.00`) y, opcionalmente, FPS (`30`, `40`, `45`, `60`, `90` o `120`);
- asignar el driver ANGLE o el driver nativo a un paquete;
- eliminar solo la entrada de un paquete o limpiar todas las listas globales;
- consultar modos/configuraciones y cerrar el paquete.

Para downscale/FPS la app lee primero `game_overlay`; si no puede leerlo, cancela la operación porque no pudo verificar que el sistema expone esta configuración. No hay copia previa ni rollback. Game Mode/ANGLE pueden no estar soportados por la ROM y no garantizan mayor rendimiento o FPS.

## Paquetes

- **Mostrar apps de terceros** ejecuta `pm list packages -3`. La lista de candidatos a juego se basa en palabras del nombre del paquete y puede incluir falsos positivos u omitir juegos.
- **Trim caches** solicita a Android liberar hasta 1 GiB de caché; no equivale a borrar datos privados de las apps.
- **Suspender** puede detener alarmas y notificaciones del paquete seleccionado. **Reanudar** revierte la suspensión solicitada.
- **Game Mode por lote** muestra los candidatos antes de aplicar. Si un paso falla, intenta quitar los overrides en los paquetes ya procesados con `cmd game reset`; no conserva ni restaura necesariamente el modo anterior.

## Restauración manual

La app no guarda snapshots ni revierte automáticamente una secuencia fallida. Reiniciar el teléfono no elimina necesariamente valores de `settings`, `device_config`, listas ANGLE ni overrides de pantalla. La opción 8 restablece al valor predeterminado del sistema las claves persistentes gestionadas por la opción 1, quita los overrides de tamaño/densidad y activa `persist.traced.enable` con su valor normal (`1`). ART y Game Mode quedan intactos; las listas ANGLE se limpian solo si se confirma por separado. Esto no recupera valores personalizados anteriores ni garantiza limpiar propiedades temporales. Comprueba la salida de cada comando y usa la opción 6 para verificar el estado.

## Reportes

El escaneo guarda una copia privada y abre el selector de documentos del sistema para exportarla. El usuario elige el destino. Moto G86 Control no envía el reporte por red.
