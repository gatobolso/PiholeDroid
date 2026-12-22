# Changelog

Cambios destacados de PiholeDroid, del más reciente al más antiguo.
El formato se basa en [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/).

## [1.0] - 2026-12-22

Primera versión de PiholeDroid (`versionName` `1.0`, `versionCode` `1`).

### Añadido
- Varias instancias de Pi-hole v6, con contraseña, sin contraseña o con 2FA (TOTP), y certificados autofirmados opcionales.
- Contraseñas y sesiones cifradas con AES-256-GCM y Android Keystore.
- Menú lateral estilo Pi-hole Web con estado en vivo, métricas de carga/memoria, submenús de *Settings* y *Tools*, y pie con versiones de Core, FTL y Web.
- Panel con tarjetas de resumen interactivas, gráfico de actividad de 24 horas y rankings de dominios y clientes.
- Pausa del bloqueo DNS con tiempos predefinidos, personalizados o indefinida.
- Registro de consultas con búsqueda, filtros y opción de permitir o bloquear cada dominio.
- Logs en vivo de `pihole.log`, `FTL.log` y `webserver.log`.
- Gestión de dominios, listas, grupos y clientes.
- Registros DNS locales, dispositivos de red, interfaces y búsqueda en listas.
- Configuración completa de *Settings → System*, *DNS* y *DHCP* (modos *Basic / Expert*), incluyendo concesiones activas con búsqueda/paginación y reservas estáticas (`dhcp.hosts`).
- Actualización de Gravity, reinicio de DNS, vaciado de logs/red y avisos de diagnóstico.
- Copias de seguridad con Teleporter y edición de los ajustes de Pi-hole.
- Configuración de firma de *release* mediante `keystore.properties` (archivos `*.jks`, `*.keystore` y `keystore.properties` ignorados en Git) y artefactos `app-release.apk` (firmado) y `app-debug.apk` adjuntos a la release.
- Licencia MIT y aviso de licencia del logotipo de Pi-hole.
