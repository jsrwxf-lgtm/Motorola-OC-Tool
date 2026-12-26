# Seguridad, permisos y restauración manual

## Modelo de privilegios

Android no concede a una app común acceso general a `settings`, `cmd`, `wm`, `device_config` o `pm`. Moto G86 Control integra la API y el provider de Shizuku y enlaza un UserService Binder que ejecuta como UID shell **2000**.

- La app verifica que el Binder esté disponible y que Shizuku haya concedido su permiso.
- Antes de enlazar el servicio, comprueba `Shizuku.getUid() == 2000`.
- No ejecuta como root ni intenta elevar privilegios por otros medios.
- No inicia Shizuku, no solicita autorización al abrirse y no ejecuta comandos al arrancar la app.
- El usuario debe iniciar Shizuku y aprobar el permiso. Las escrituras requieren una confirmación separada.

Shizuku iniciado como root (UID 0) no cumple el requisito y se rechaza. Que Shizuku indique “en ejecución” tampoco significa que esta app esté autorizada.

## Ejecución de comandos

El UserService ejecuta scripts con `sh -c`, combina salida estándar/error, limita la salida capturada a 180.000 bytes y termina la espera tras 60 segundos. La app informa el código de salida; los perfiles “best effort” intentan todos sus pasos y devuelven error si alguno falla.

Los nombres de paquete se validan antes de incorporarlos a comandos. Los valores dinámicos de shell se entrecomillan. Las pruebas unitarias cubren la validación del paquete y casos de quoting con comillas/metacaracteres.

## Restauración manual

La app no guarda una copia del estado previo y no hace rollback automático si un comando falla. Cada escritura requiere confirmación y muestra salida/código, pero el sistema puede aceptar solo parte de una secuencia.

Reiniciar no revierte necesariamente los cambios. Ajustes `settings`, `device_config`, las listas ANGLE y overrides `wm size`/`wm density` pueden persistir. Algunas propiedades temporales y estados de servicio sí pueden volver a su valor inicial.

La opción 7 restablece al valor predeterminado del sistema las claves `settings` y `device_config` usadas por la opción 1, limpia las propiedades gráficas `debug.*` de ese perfil, normaliza los estados térmico/potencia/Doze, elimina los overrides `wm size` y `wm density`, y devuelve `persist.traced.enable` a `1`. No modifica ART ni Game Mode. Las listas ANGLE se eliminan solo con confirmación aparte. Esta restauración manual no recupera valores personalizados previos ni revierte automáticamente una secuencia fallida. Revisa la opción 5 antes y después; los comandos que Android/OEM no soporta pueden fallar.

El submenú de resolución permite seleccionar presets 1080p, 900×2000 y 720×1600, introducir un tamaño/densidad personalizados dentro de límites, o restaurar los valores físicos. Cada cambio verifica el override devuelto por `wm`; ante fallo parcial intenta quitar ambos overrides.

En la ROM probada del Moto G86, `cmd power` ofrece el setter de fixed performance mode pero no una consulta de lectura; la opción 6 informa esa limitación en vez de dar un estado falso.

### Nota: modo oscuro (header)
El interruptor de modo oscuro solo escribe la preferencia de tema en `SharedPreferences` de la app (UI local). Ahora se activa tocando el icono clickeable del header de cada pantalla. No ejecuta comandos shell, no modifica ajustes del sistema, no requiere Shizuku y no altera el modelo de privilegios ni la restauración. No tiene impacto de seguridad.

## Riesgos del perfil Boost

“Full OC / Boost Extremo” **no hace overclock de CPU/GPU**. Intenta cambios de software que pueden ignorarse o ser incompatibles. Puede modificar ahorro de energía, Doze, scans de red, procesos en segundo plano, refresco, estadísticas y propiedades gráficas. Puede aumentar consumo o temperatura y afectar estabilidad, notificaciones o autonomía. No lo uses sin entender cada paso.

Game Mode, ANGLE, `speed`, downscale y FPS dependen de la versión de Android y del fabricante; no prometen mejoras. Revisa el estado y los resultados en el propio dispositivo.

## Privacidad

- No se requiere conexión de red para ejecutar funciones del dispositivo.
- Los reportes quedan en almacenamiento privado de la app hasta que el usuario los exporta.
- El reporte puede contener propiedades del dispositivo, ajustes y nombres de paquetes instalados.
- Desinstalar o borrar datos elimina reportes privados, pero no revierte cambios que ya se aplicaron al sistema.
