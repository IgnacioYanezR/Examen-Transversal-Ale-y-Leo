# Artesanías Ale y Leo

Proyecto académico de Desarrollo de Aplicaciones Móviles (DSY1105).
Este repositorio reúne los dos códigos fuente de la entrega.

| Carpeta | Contenido |
| --- | --- |
| [android](./android/) | App Android (Kotlin, Compose y Room). |
| [backend](./backend/) | API REST de Flask y persistencia SQLite. |

## Ejecutar la demo

1. En Windows, abre la carpeta `backend` y ejecuta `iniciar_backend.cmd`. Alternativamente, desde esa carpeta ejecuta `python bootstrap.py`. Se inicializa una base nueva en el entorno local.
2. Abre `android` en Android Studio y sincroniza Gradle.
3. En el emulador, usa `http://10.0.2.2:5000`. En un teléfono de prueba, configura el servidor con la IP de tu computador en la misma red local.
4. La cuenta administrativa incluida para la demo local es ficticia. Para el backend de prueba puedes establecer `ALEYLEO_ADMIN_MAIL` y `ALEYLEO_ADMIN_PASSWORD` antes de inicializar una base nueva. No reutilices estas credenciales ni expongas la demo HTTP a internet.

El APK firmado y el video se entregan por separado. No se incluyen archivos de firma, bases con datos, dependencias descargadas ni archivos de compilación.
