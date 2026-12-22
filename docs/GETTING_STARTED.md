# Instalación y solución de problemas

## Requisitos

- Android 8.0 (API 26) o posterior.
- Shizuku instalado y en ejecución en el mismo dispositivo.
- Backend Shizuku iniciado como **ADB shell (UID 2000)**. Moto G86 Control no permite UID root.
- Permiso de Shizuku concedido a Moto G86 Control antes de ejecutar comandos.

La app no necesita una conexión USB ni un PC después de instalarla. En Android 11 y posteriores, Shizuku puede iniciarse en el teléfono con depuración inalámbrica. Sigue el flujo de emparejamiento/inicio que muestra la aplicación Shizuku; el proceso puede requerir iniciarse de nuevo tras reiniciar el teléfono.

## Instalar

1. Descarga `MotoG86Control-v1.1.apk` desde [GitHub Releases](https://github.com/jsrwxf-lgtm/Motorola-OC-Tool/releases/tag/v1.1).
2. Instala el APK. Android puede solicitar autorización para instalar apps desde esa fuente.
3. Instala e inicia Shizuku.
4. Abre Moto G86 Control. El indicador de estado identifica si falta el Binder, el permiso de la app o el UID shell.
5. Si aparece “Shizuku activo · falta autorizar”, toca la tarjeta y aprueba la solicitud mostrada por Shizuku.
6. Vuelve a la acción deseada y confirma explícitamente cualquier escritura.

La release de GitHub `v1.1` incluye la versión Android `versionName 1.4`, `versionCode 5`. El tag de GitHub y la versión Android son identificadores distintos.

## Estados de Shizuku

| Indicador | Significado | Qué hacer |
|---|---|---|
| Shizuku no detectado | La app todavía no ha recibido el Binder del servicio. | Confirma que Shizuku está iniciado; vuelve a primer plano o toca la tarjeta para actualizar. Comprueba que instalaste una versión con el provider de Shizuku. |
| Shizuku activo, falta autorizar | El servidor responde, pero la app no tiene permiso. | Toca la tarjeta de estado y aprueba la solicitud en Shizuku. |
| UID distinto de 2000 | Shizuku responde con otra identidad, por ejemplo root. | Reinicia Shizuku mediante depuración inalámbrica/ADB shell. Root se rechaza intencionalmente. |
| Conectado, permiso concedido, UID 2000 | La app puede intentar iniciar el UserService shell. | Ejecuta una consulta de solo lectura para comprobar el acceso real. |

El estado se refresca cuando se recibe o muere el Binder y al volver a la app. Tocar la tarjeta vuelve a comprobarlo; si falta permiso, inicia la solicitud de Shizuku.

## Si no conecta

1. Comprueba en Shizuku que el servicio indique **en ejecución**, no solo que la app Shizuku esté instalada.
2. Abre Shizuku y verifica que Moto G86 Control figure como cliente; concede el permiso si está pendiente o fue revocado.
3. Vuelve a Moto G86 Control y toca la tarjeta de estado.
4. Si el estado dice “no detectado”, vuelve a iniciar el backend Shizuku, cierra y vuelve a abrir Moto G86 Control.
5. Si el estado muestra un UID distinto de 2000, utiliza el inicio sin root. Esta app rechaza explícitamente UID 0.
6. Una vez conectado, prueba **Verificar estado real**. Revisa el código de salida y la salida completa; Android/OEM puede rechazar comandos individuales.

Iniciar manualmente el servidor desde una sesión ADB y ver `shizuku_server ... exit with 0` confirma que el proceso arrancó, pero no concede automáticamente el permiso a la app ni sustituye el provider/API cliente declarado en el APK.

## Actualizar o desinstalar

Instala una actualización sobre la app existente para conservar sus datos privados. Las actualizaciones deben estar firmadas con el mismo certificado que la instalación actual. La app no guarda snapshots; desinstalarla o borrar sus datos no revierte los cambios aplicados al sistema. Reiniciar tampoco restaura necesariamente ajustes persistentes.
