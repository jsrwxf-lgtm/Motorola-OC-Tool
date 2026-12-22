# Seguridad, permisos y límites

## Modelo de privilegios

Android no concede a una app común acceso general a `settings`, `cmd`, `wm`, `device_config` o `pm`. Moto G86 Control integra la API y el provider de Shizuku y enlaza un UserService Binder que ejecuta como UID shell **2000**.

- La app verifica que el Binder esté disponible y que Shizuku haya concedido su permiso.
- Antes de enlazar el servicio, comprueba `Shizuku.getUid() == 2000`.
- No ejecuta como root ni intenta elevar privilegios por otros medios.
- No inicia Shizuku, no solicita autorización al abrirse y no ejecuta comandos al arrancar la app.
- El usuario debe iniciar Shizuku y aprobar el permiso. Las escrituras requieren una confirmación separada.

Shizuku iniciado como root (UID 0) no cumple el requisito y se rechaza. Que Shizuku indique “en ejecución” tampoco significa que esta app esté autorizada.

## Ejecución de comandos

El UserService ejecuta scripts con `sh -c`, combina salida estándar/error, limita la salida capturada a 180.000 bytes y termina la espera tras 60 segundos. La app informa el código de salida; algunos perfiles son “best effort” y pueden continuar aunque un comando individual falle.

Los nombres de paquete se validan antes de incorporarlos a comandos. Los valores dinámicos de shell se entrecomillan. Las pruebas unitarias cubren la validación del paquete y casos de quoting con comillas/metacaracteres.

## Límites de los snapshots

El snapshot no es una copia completa del dispositivo ni una transacción atómica. Conserva claves seleccionadas, no cualquier cambio de cualquier comando:

- `settings`: las claves incluidas en `managedSettings` dentro de `MainActivity`;
- `device_config`: `activity_manager/max_phantom_processes` y `activity_manager/bg_current_drain_monitor_enabled`;
- overrides `wm size` y `wm density`;
- un `game_overlay` solo cuando la operación entrega el paquete correspondiente.

La restauración puede fallar si la ROM rechaza la escritura, una clave dejó de existir o el comando no está soportado. Algunas operaciones intentan rollback al fallar, pero un rollback también puede fallar. La app presenta el resultado de ambas operaciones.

No se restauran de forma portable:

- propiedades establecidas con `setprop`, incluidas propiedades persistentes;
- estado previo de Game Mode;
- estado/compilación ART;
- acciones puntuales como cerrar una app o recortar cachés;
- cualquier ajuste fuera de las listas capturadas.

El menú “Restaurar valores administrados” no restaura un backup universal. Conserva las listas ANGLE salvo que el usuario confirme limpiarlas.

## Riesgos del perfil Boost

“Full OC / Boost” **no hace overclock de CPU/GPU**. Intenta cambios de software que pueden ignorarse o ser incompatibles. Puede modificar ahorro de energía, Doze, scans de red, procesos en segundo plano, refresco, estadísticas y propiedades gráficas. Puede aumentar consumo o temperatura y afectar estabilidad, notificaciones o autonomía. No lo uses sin entender cada paso.

Game Mode, ANGLE, `speed`, downscale y FPS dependen de la versión de Android y del fabricante; no prometen mejoras. Revisa el estado y los resultados en el propio dispositivo.

## Privacidad

- No se requiere conexión de red para ejecutar funciones del dispositivo.
- Los snapshots y reportes quedan en almacenamiento privado de la app hasta que el usuario los exporta.
- El reporte puede contener propiedades del dispositivo, ajustes y nombres de paquetes instalados.
- Desinstalar o borrar datos elimina snapshots/reportes privados, pero no revierte cambios que ya se aplicaron al sistema.
