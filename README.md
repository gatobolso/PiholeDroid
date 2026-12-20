# PiholeDroid

Aplicación Android nativa en **Kotlin** y **Jetpack Compose (Material 3)** para administrar una o múltiples instancias de **Pi-hole v6** con paridad completa respecto a su interfaz web oficial.

---

## Compatibilidad

- **Pi-hole v6** (REST API `/api/*`, autenticación por sesión `X-FTL-SID` / `X-FTL-CSRF` y soporte 2FA TOTP).
- **Android**: `minSdk 24` (Android 7.0) · `targetSdk 37` / `compileSdk 37`.
- Red local HTTP, HTTPS estándar o HTTPS con certificados autofirmados (configurable por instancia).

---

## Funcionalidades

### 1. Gestión Multi-Instancia y Seguridad
- Alta, edición, prueba de conexión y cambio rápido entre múltiples servidores Pi-hole desde la barra superior o el selector de instancias.
- Soporte para autenticación con contraseña, instancias sin contraseña y verificación en dos pasos (**2FA TOTP**).
- Almacenamiento local en `DataStore` con cifrado **AES-256-GCM** respaldado por **Android Keystore** para contraseñas, `SID` y tokens `CSRF`.
- Renovación automática de sesión ante respuestas `401 Unauthorized`.

### 2. Panel principal y Menú lateral estilo Pi-hole Web
- **Menú lateral (`ModalNavigationDrawer`)**:
  - Cabecera con logotipo oficial de Pi-hole, estado en vivo (`Activo` / `Pausado` con cuenta atrás / `Desconectado`), frecuencia (`q/min`), **Load** (`1m / 5m / 15m`) y **Memoria RAM (%)** vía `GET /api/info/system`.
  - Secciones **MAIN** (*Dashboard*, *Query Log*), **GROUP MANAGEMENT** (*Groups*, *Clients*, *Domains*, *Lists* con contadores en tiempo real), **DNS CONTROL** (desplegable para pausar/activar el bloqueo), **SYSTEM** (*Settings*, *Tools* con badge de alertas de diagnóstico) y **DONATE**.
- **Tarjetas KPI interactivas** (idénticas a la web):
  - **Consultas totales** (`X clientes activos →`) → abre *Sistema → Red y DHCP*.
  - **Bloqueadas** (`Ver bloqueadas →`) → abre *Consultas* filtrado por bloqueadas (`upstream=blocklist`).
  - **% Bloqueado** (`Ver consultas →`) → abre *Consultas* mostrando todas las consultas.
  - **Dominios en lista** (`Gestionar listas →`) → abre *Listas*.
- **Control del bloqueo DNS**: activar o pausar con preajustes (`10 s`, `30 s`, `5 min`, `15 min`, `30 min`, `1 h`), minutos personalizados o indefinidamente con temporizador en vivo.
- **Gráfico de actividad 24 h**: barras apiladas interactivas por intervalos de 10 minutos (*Bloqueadas*, *Cacheadas*, *Reenviadas*).
- **Desgloses y rankings**: tipos DNS, respuestas, estados, Top Dominios, Top Clientes (pulsables para filtrar consultas), servidores Upstream con latencia y matriz de versiones (*Core*, *Web*, *FTL*, *Docker*) + última ejecución de Gravity.

### 3. Consultas DNS y Logs en vivo
- Búsqueda de dominios con soporte de comodines (`*`).
- Filtros por estado (*Todas*, *Bloqueadas*, *Reenviadas*, *Cacheadas*, *Bloq. Gravity*, *Bloq. Lista*, *Bloq. Regex*), tipo de registro (`A`, `AAAA`, `HTTPS`, `PTR`, `TXT`), cliente y modo **Base histórica** (`disk=true`).
- Paginación por cursor y hoja de detalle para permitir o bloquear el dominio en un toque o filtrar por cliente.
- **Logs en vivo (Tail)**: lectura incremental en tiempo real de `pihole.log` (`dnsmasq`), `FTL.log` y `webserver.log`.

### 4. Gestión de Grupos, Dominios, Listas y Clientes
- **Dominios**: gestión CRUD de reglas exactas y expresiones regulares (`allow` / `deny`), asignación a grupos y activación/desactivación.
- **Listas**: alta, edición, activación y borrado de *Adlists* y *Allowlists* (`/api/lists`).
- **Grupos**: creación, edición, comentarios y activación (`/api/groups`).
- **Clientes**: configuración de clientes (`/api/clients`) y alta rápida desde sugerencias detectadas (`/api/clients/_suggestions`).

### 5. Sistema, Red y Herramientas
- **DNS Local**: alta y borrado de registros `A / AAAA` y `CNAME` (con TTL opcional).
- **Red y DHCP**: tabla de dispositivos detectados (pulsables para inspeccionar sus consultas) y estado/concesiones DHCP activas.
- **Herramientas y Diagnóstico**: avisos de diagnóstico descartables, ejecución de **Update Gravity** con consola de salida, **Reiniciar DNS**, **Vaciar logs**, **Vaciar tabla de red / ARP** (con fallback automático de `/api/action/flush/network` a `/api/action/flush/arp`).
- **Teleporter**: exportación e importación de copias `.zip` usando el selector de archivos del sistema (`CreateDocument` / `OpenDocument`).
- **Ajustes**: edición parcial (`PATCH /api/config`) de DNS, DHCP, Web/API y opciones generales sin sobreescribir claves de solo lectura.

---

## Stack Técnico y Arquitectura

- **Lenguaje y Build**: Kotlin `2.5.0`, Android Gradle Plugin `9.5.3`, Java 11.
- **UI**: Jetpack Compose BOM `2026.08.00`, Material 3, Navigation Compose `2.10.2`, Edge-to-Edge.
- **Red y Serialización**: Retrofit `3.0.0`, OkHttp `5.5.1`, `kotlinx-serialization-json` `1.13.0`.
- **Persistencia**: `androidx.datastore:datastore-preferences` `1.3.0` + `AndroidKeyStore`.
- **Tests**: JUnit 4, `kotlinx-coroutines-test` `1.11.0`, OkHttp `MockWebServer`.

```text
app/src/main/java/com/gatobolso/piholedroid/
├── core/
│   ├── network/        # Normalización de URLs
│   └── security/       # Cifrado AES-256-GCM con Android Keystore
├── data/
│   ├── local/          # DataStore cifrado de instancias y sesiones
│   ├── remote/         # Retrofit PiHoleV6Api, DTOs, fábrica OkHttp y gestor de sesión
│   └── repository/     # Implementaciones de repositorios (Dashboard, Queries, Lists, System, Instances)
├── di/                 # AppContainer (inyección manual de dependencias)
├── domain/
│   ├── model/          # Modelos de dominio
│   └── repository/     # Contratos de repositorios
└── ui/
    ├── dashboard/      # Panel principal, tarjetas KPI y gráficos 24 h
    ├── instances/      # Listado y editor de instancias Pi-hole
    ├── lists/          # Dominios, listas, grupos y clientes
    ├── main/           # Shell principal, barra superior y menú lateral
    ├── navigation/     # PiHoleNavHost
    ├── queries/        # Query Log y Logs en vivo
    ├── system/         # DNS local, Red/DHCP, herramientas, Teleporter y ajustes
    └── theme/          # Colores, tipografía y tema Material 3
```

---

## Compilación y Tests

### Requisitos
- Android Studio (con JDK 17+ / JBR incluido).
- Android SDK `37` instalado.

### Comandos Gradle
```bash
# Compilar APK de depuración
./gradlew :app:assembleDebug

# Ejecutar todos los tests unitarios (22 tests con MockWebServer)
./gradlew :app:testDebugUnitTest
```
En Windows PowerShell:
```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
```

---

## Créditos

- El logotipo de Pi-hole utilizado en los iconos y en la interfaz procede del repositorio oficial [`pi-hole/graphics`](https://github.com/pi-hole/graphics) (licencia MIT).
