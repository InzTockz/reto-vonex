# Gestor de contactos

Aplicación web para registrar los **clientes y proveedores** de una pequeña empresa que hoy trabaja con hojas de cálculo (datos perdidos, duplicados y sin control de acceso).

Permite crear, buscar, ver, editar y eliminar contactos con nombres, apellidos, DNI, uno o más teléfonos, uno o más correos y una foto. Las reglas se validan en el servidor, el acceso requiere iniciar sesión y la sesión se mantiene al recargar o al volver otro día, hasta cerrar sesión.

| Capa | Tecnología |
|---|---|
| Backend | Java 21, Spring Boot 4.2, Spring Security 7, Spring Data JPA, Bean Validation, Flyway, MapStruct, Lombok |
| Frontend | Angular 20 (componentes standalone, signals, reactive forms), sin librerías de UI |
| Base de datos | MySQL 8.4 |
| Infraestructura | Docker: un Dockerfile por proyecto + `docker-compose.yml`; nginx como servidor web y proxy |

## Contenido

1. [Puesta en marcha](#puesta-en-marcha) · [Solución de problemas](#solución-de-problemas)
2. [Funcionalidades](#funcionalidades)
3. [Reglas de negocio](#reglas-de-negocio)
4. [Arquitectura](#arquitectura)
5. [Seguridad](#seguridad)
6. [API](#api)
7. [Decisiones técnicas](#decisiones-técnicas)
8. [Cómo se trabajó con la IA](#cómo-se-trabajó-con-la-ia)
9. [Mejoras pendientes](#mejoras-pendientes)
10. [Estructura del repositorio](#estructura-del-repositorio)

---

## Puesta en marcha

### Opción 1: Docker (recomendada)

Requisito: Docker con Docker Compose.

```bash
# 1. Variables de entorno: copia el ejemplo y cambia las contraseñas
cp .env.example .env          # en PowerShell: Copy-Item .env.example .env

# 2. Levanta todo (MySQL, backend y frontend)
docker compose up --build
```

3. Abre **http://localhost** (o `http://localhost:<APP_PORT>` si cambiaste el puerto en el `.env`).
4. Inicia sesión con `APP_ADMIN_USERNAME` / `APP_ADMIN_PASSWORD` del `.env`.

Variables que usa Docker (todas están en `.env.example`):

| Variable | Para qué sirve |
|---|---|
| `MYSQL_DATABASE`, `MYSQL_USER`, `MYSQL_PASSWORD` | Base de datos y usuario propio de la aplicación (no root) |
| `MYSQL_ROOT_PASSWORD` | Contraseña de root de MySQL (la aplicación no la usa) |
| `REMEMBER_ME_KEY` | Clave interna de la sesión persistente: un texto largo y aleatorio |
| `APP_ADMIN_USERNAME`, `APP_ADMIN_PASSWORD` | Primer administrador, se crea al arrancar si no hay usuarios (contraseña de 8+ caracteres) |
| `COOKIE_SECURE` | `true` solo si se sirve por HTTPS |
| `APP_PORT` | Puerto del host donde se publica la aplicación (por defecto 80) |

Si falta una variable obligatoria, `docker compose` se detiene e indica cuál. Los datos de MySQL y las fotos se guardan en volúmenes (`mysql_data`, `fotos`): sobreviven a `docker compose down`. Para borrarlos: `docker compose down -v`.

> **Importante:** define las contraseñas en el `.env` **antes** del primer `docker compose up`. MySQL y el administrador inicial se crean con esos valores una sola vez; cambiarlos después no tiene efecto y el backend dejará de conectarse (ver [Solución de problemas](#solución-de-problemas)).

### Opción 2: desarrollo local (sin Docker para la aplicación)

Requisitos: Java 21, Node 20.19+, 22.12+ o 24+ (lo que exige Angular 20) y un MySQL 8 local.

1. Crea la base de datos vacía: `CREATE DATABASE gestion_vonex;` (Flyway crea las tablas al arrancar).
2. En el `.env` de la raíz completa `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `REMEMBER_ME_KEY` y el administrador inicial. El backend lee ese archivo al ejecutarse fuera de Docker.
3. Backend (puerto 8080):
   ```bash
   cd gestion-backend
   ./mvnw spring-boot:run        # en Windows: mvnw.cmd spring-boot:run
   ```
4. Frontend (puerto 4200, con proxy de `/api` hacia el backend):
   ```bash
   cd gestion-frontend
   npm install
   npm start
   ```
5. Abre **http://localhost:4200**.

### Probar con un usuario sin permisos de administrador

No hay registro público de usuarios (ver [reglas](#reglas-de-negocio)). Para probar el rol `USUARIO` (no puede eliminar contactos) se puede crear uno directamente en la base. Este hash BCrypt corresponde a la contraseña de ejemplo `Usuario12345`; úsalo solo para pruebas:

```bash
docker compose exec db mysql -u root -p gestion_vonex   # pide MYSQL_ROOT_PASSWORD
```
```sql
INSERT INTO tbl_usuario (username, password, rol, estado)
VALUES ('usuario', '$2a$10$zVJdgoVPwNVOIsTQmpFe8OhD1kqwl0fCm43DLCAu1FRWW1BQGoVty', 'USUARIO', TRUE);
```

### Pruebas automáticas

```bash
# Backend, desde gestion-backend/: 39 tests; requiere Docker (Testcontainers levanta un MySQL 8.4 temporal)
./mvnw test

# Frontend, desde gestion-frontend/: 18 tests unitarios (Karma + Jasmine)
npm test
```

Los tests del backend usan el perfil `test` y **no leen el `.env`**, para dar el mismo resultado en cualquier máquina.

### Solución de problemas

Para diagnosticar, estos dos comandos muestran el estado de cada contenedor y el error del backend:

```bash
docker compose ps                 # un backend en "Restarting" indica que no logra arrancar
docker compose logs backend       # el motivo aparece en las líneas "Caused by"
```

#### La app carga pero no se puede iniciar sesión (la API responde 502)

**Síntoma**: la pantalla de login aparece, pero al ingresar sale "Ocurrió un error inesperado"; `docker compose ps` muestra el backend en `Restarting` y en `docker compose logs backend` aparece `Access denied for user 'gestion_app'`.

**Causa**: MySQL toma `MYSQL_USER`, `MYSQL_PASSWORD` y `MYSQL_ROOT_PASSWORD` **solo la primera vez**, cuando crea el volumen `mysql_data`. Si después se cambian en el `.env` (por ejemplo, se levantó primero con los valores de `.env.example` y luego se pusieron contraseñas propias), MySQL sigue esperando las anteriores y rechaza al backend.

**Solución A, empezar de cero** (borra los contactos, los usuarios y las fotos):

```bash
docker compose down -v            # -v elimina los volúmenes mysql_data y fotos
docker compose up --build         # MySQL se crea de nuevo con los valores actuales del .env
```

**Solución B, conservar los datos**: cambiar la contraseña dentro de MySQL para que coincida con el `.env`.

```bash
docker compose exec db mysql -u root -p     # pide la contraseña de root ANTERIOR (la del primer arranque)
```
```sql
ALTER USER 'gestion_app'@'%' IDENTIFIED BY 'el_nuevo_MYSQL_PASSWORD_del_env';
```
```bash
docker compose restart backend
```

(Si se usó otro `MYSQL_USER`, reemplazar `gestion_app` por ese nombre.)

#### Cambié `APP_ADMIN_PASSWORD` y el administrador sigue con la contraseña anterior

Es el mismo comportamiento: el administrador se crea **solo si no hay usuarios** en la base. Cambiar la variable después no modifica la contraseña guardada. Para aplicar la nueva, usar la solución A (empieza con la base vacía).

#### El puerto 80 está ocupado

`docker compose up` falla con un error como `port is already allocated` o `bind: address already in use`. Elegir otro puerto en el `.env` (por ejemplo `APP_PORT=8088`) y abrir `http://localhost:8088`.

---

## Funcionalidades

- **Inicio de sesión persistente**: la sesión sobrevive a recargar la página, cerrar el navegador o reiniciar el servidor, mientras se use al menos una vez cada 14 días. Termina al cerrar sesión.
- **Lista de contactos** con búsqueda por nombres, apellidos o DNI (sin distinguir tildes ni mayúsculas) y paginación, ambas en el servidor.
- **Crear y editar** en un mismo formulario: hasta 5 teléfonos y 5 correos, foto con vista previa y mensajes de error junto a cada campo.
- **Detalle** del contacto con su foto, datos y fechas de registro y modificación.
- **Eliminar** solo para administradores, con confirmación. Borra también el archivo de la foto.
- **Roles**: `ADMINISTRADOR` y `USUARIO`.

---

## Reglas de negocio

Todas se validan **en el backend** (Bean Validation en los DTOs y reglas en el service). Las validaciones de Angular repiten las mismas reglas solo para avisar antes de enviar; cada regla tiene tests por la API completa (`ContactoApiTest`).

| Campo | Regla |
|---|---|
| DNI | Obligatorio, exactamente 8 dígitos, único (409 si ya existe). Se guarda como texto: conserva ceros iniciales (`01234567`) |
| Nombres y apellidos | Obligatorios, 2–100 caracteres, solo letras (con tildes y ñ) y espacios |
| Teléfonos | Mínimo 1, máximo 5; celular peruano: 9 dígitos que empiezan con 9; sin repetidos en el mismo contacto |
| Correos | Mínimo 1, máximo 5; formato válido; se guardan en minúsculas; sin repetidos |
| Normalización | Antes de validar repetidos se quitan los espacios sobrantes y los correos pasan a minúsculas |
| Tipo | Obligatorio: `CLIENTE` o `PROVEEDOR` |
| Foto | Obligatoria al crear; opcional al editar (si no se envía, se conserva). JPG, PNG o WebP de hasta 2 MB, validada por su contenido real (no por la extensión) y guardada con un nombre aleatorio (UUID) |
| Archivos de foto | Al reemplazar la foto o eliminar el contacto, el archivo anterior se borra solo si la transacción se confirma |
| Eliminar | Solo `ADMINISTRADOR` |
| Usuarios | Sin registro público. El primer administrador se crea al arrancar desde variables de entorno |

Los errores siempre llegan con el mismo formato:

```json
{ "estado": 400, "mensaje": "Hay datos inválidos", "errores": { "dni": "El DNI debe tener exactamente 8 dígitos" } }
```

---

## Arquitectura

```
Navegador → frontend (nginx :80) ─┬─ /        → Angular compilado
                                  └─ /api/**  → backend (Spring Boot :8080) → db (MySQL :3306)
```

- Solo nginx publica un puerto. El backend y MySQL quedan en la red interna de Docker, inaccesibles desde fuera.
- El backend sigue una arquitectura en capas: `controller` (solo HTTP) → `service` (reglas de negocio) → `repository` (datos). Las entidades nunca salen del backend: la API recibe y devuelve DTOs, convertidos con MapStruct.
- Las fotos se guardan en un volumen (`/app/fotos`) y se sirven solo por un endpoint autenticado.

### Por qué frontend y backend separados (y no un monolito)

El enunciado sugiere un monolito con base de datos y deja el stack libre. Se eligió separar un frontend Angular y un backend Spring Boot por decisión consciente:

- **Se comporta como una sola aplicación.** nginx sirve Angular y la API bajo el **mismo origen**: el navegador no necesita CORS y las cookies de sesión son de primera parte, igual que en un monolito.
- **Se despliega como una sola unidad.** Un solo comando (`docker compose up --build`) levanta todo, con la base de datos incluida.
- **Cada parte con la herramienta adecuada.** Angular da una interfaz reactiva (búsqueda mientras se escribe, formularios dinámicos de teléfonos y correos, vista previa de la foto) y el backend queda como una API REST probada de forma independiente.
- **El costo se asumió y se resolvió**: dos proyectos y un proxy en vez de uno. A cambio, la seguridad se resolvió con cookies `HttpOnly` + CSRF, sin tokens en el navegador.

---

## Seguridad

| Tema | Cómo se resolvió |
|---|---|
| Contraseñas | Hash BCrypt. Nunca en texto plano ni en logs |
| Sesión | Sesión de Spring Security (`JSESSIONID`) + *remember-me* persistente (tabla `persistent_logins`): el token cambia en cada uso y el logout borra los tokens del usuario |
| Cookies | `HttpOnly` (JavaScript no puede leerlas), `SameSite=Lax`, `Secure` configurable para HTTPS. **Ningún token se guarda en `localStorage`** |
| CSRF | Activo (`csrf.spa()` de Spring Security 7 + un filtro que emite la cookie `XSRF-TOKEN`). Angular la reenvía en la cabecera `X-XSRF-TOKEN` |
| Login | Responde JSON. Mismo mensaje para usuario inexistente, contraseña incorrecta o usuario deshabilitado (no revela qué usuarios existen) |
| Autorización | En el backend (`SecurityConfig`): toda `/api/**` requiere sesión y `DELETE` solo `ADMINISTRADOR`. Los guards de Angular solo ocultan pantallas |
| Fotos | Validadas por *magic bytes*, nombre UUID (nunca el original), fuera de carpetas públicas, servidas solo a usuarios autenticados |
| Errores | Mensajes en español sin detalles internos (sin stack traces ni SQL) |
| Secretos | Solo por variables de entorno; el `.env` no se sube a Git |
| nginx | CSP estricta para la app (`script-src 'self'`), `X-Frame-Options: DENY`, `nosniff`, sin versión de nginx en las respuestas |
| Contenedores | El backend corre con un usuario sin privilegios; MySQL se usa con un usuario propio de la aplicación, no root |

Tests de seguridad (`SeguridadTest`, 12 casos): sin sesión → 401, `USUARIO` intentando eliminar → 403, login sin token CSRF → rechazado, mismo mensaje para contraseña incorrecta y usuario inexistente, usuario deshabilitado sin acceso, una petición anónima no crea sesión, la cookie *remember-me* reabre la sesión y el logout la invalida, contraseña guardada con BCrypt.

---

## API

| Método | Ruta | Acceso |
|---|---|---|
| POST | `/api/auth/login` (formulario `username`, `password`) | público |
| POST | `/api/auth/logout` | autenticado |
| GET | `/api/auth/me` | autenticado |
| GET | `/api/contactos?busqueda=&page=&size=` | autenticado |
| GET | `/api/contactos/{id}` | autenticado |
| POST | `/api/contactos` (multipart: `datos` + `foto`) | autenticado |
| PUT | `/api/contactos/{id}` (multipart: `datos` + `foto` opcional) | autenticado |
| DELETE | `/api/contactos/{id}` | ADMINISTRADOR |
| GET | `/api/contactos/{id}/foto` | autenticado |

- Crear y editar usan `multipart/form-data`: la parte `datos` lleva el JSON del contacto (con `Content-Type: application/json`) y la parte `foto` el archivo. Así los datos y la foto se guardan en una sola petición y una sola transacción.
- El listado devuelve `{ contenido, pagina, tamanio, totalElementos, totalPaginas }`, con `page` desde 0 y `size` entre 1 y 50 (por defecto 10), ordenado por apellidos y nombres.
- Códigos de error: 400 (validación), 401, 403, 404, 409 (DNI duplicado), 413 (foto mayor a 2 MB).

---

## Decisiones técnicas

| Decisión | Por qué |
|---|---|
| Sesión con cookies en lugar de JWT | Las cookies `HttpOnly` no son accesibles desde JavaScript (protección ante XSS), y el servidor puede cerrar la sesión de verdad (los JWT siguen siendo válidos hasta que vencen) |
| *Remember-me* con tokens en base de datos | Cumple el "login persistente" incluso si se reinicia el servidor; cada token se puede revocar y cambia en cada uso |
| Teléfonos y correos en tablas hijas | Permite 1 a N valores, validar repetidos y buscar, en vez de guardarlos como texto separado por comas |
| DNI y teléfonos como texto | No son números para operar y un tipo numérico perdería los ceros iniciales |
| Fotos en disco (volumen) y no en la base | La base queda liviana y las fotos se sirven por streaming; la base solo guarda el nombre UUID |
| Validación de la foto por contenido | La extensión y el `Content-Type` los decide el cliente; los primeros bytes del archivo no se pueden falsificar sin romper la imagen |
| Borrado de archivos ligado a la transacción | Si la base de datos falla, la foto anterior no se pierde |
| Búsqueda y paginación en el servidor | La lista puede crecer; el navegador solo recibe una página |
| Flyway + `ddl-auto: validate` | El esquema se versiona con scripts SQL revisables; Hibernate solo verifica que las entidades coincidan |
| MapStruct para DTOs | Conversión entidad ↔ DTO generada en compilación, sin reflexión, y con error de compilación si falta mapear un campo |
| Testcontainers con MySQL real | Los tests prueban contra el mismo motor que producción (no una base en memoria con otro SQL) |
| `Location` relativo en el 201 | La dirección pública (host, puerto, https) la conoce nginx, no el backend |

---

## Cómo se trabajó con la IA

El proyecto se desarrolló con **Claude Code** como agente, guiado por el archivo [`CLAUDE.md`](CLAUDE.md) del repositorio (stack, arquitectura, reglas de negocio, reglas de seguridad no negociables, convenciones y reglas de Git).

**Forma de trabajo**

1. La IA analizó el enunciado y resumió los requisitos. El desarrollador definió el stack y la arquitectura.
2. Antes de escribir código, la IA propuso el modelo de datos y el diseño de la sesión persistente; el desarrollador los revisó y pidió cambios.
3. El trabajo se dividió en fases (modelo de datos, seguridad, API, frontend, Docker, README). En cada fase: plan → implementación → tests → prueba con el sistema levantado → revisión del desarrollador → commit **solo cuando el desarrollador lo pedía**.
4. Las afirmaciones dudosas se verificaron con experimentos (tests temporales, peticiones con curl, pruebas en el navegador) en lugar de aceptarlas.

**Correcciones del desarrollador a la IA**

| Propuesta de la IA | Corrección | Resultado |
|---|---|---|
| Señaló que el enunciado pide un monolito | El stack es libre: se decidió Angular + Spring Boot separados con Docker | Se justificó la decisión ([ver arriba](#por-qué-frontend-y-backend-separados-y-no-un-monolito)) y se sirve todo bajo un mismo origen |
| Afirmó que los enums necesitaban `@JdbcTypeCode` además de `@Enumerated(STRING)` | El desarrollador lo cuestionó como redundante | Un experimento (con un control negativo) le dio la razón al desarrollador; se quitó |
| Constructores explícitos en las entidades hijas (teléfono, correo) | Innecesarios si se trabaja con DTOs y MapStruct | Se quitaron |
| Métodos `reemplazarTelefonos` / `reemplazarCorreos` en la entidad | El desarrollador preguntó si debían estar en el service | La IA explicó y demostró con un test temporal que reemplazar la colección con un setter rompe `orphanRemoval`; se mantuvieron, documentados |
| Nombres cortos como `q` o `c` en consultas y parámetros | Exigir nombres descriptivos y principios SOLID | Se renombró (`textoBusqueda`, `paginacion`, alias `contacto`) y se agregó la regla al `CLAUDE.md` |
| Versión de Lombok heredada del proyecto | Mantenerla declarada de forma explícita, igual en la dependencia y en los *annotation processors* (compatibilidad con MapStruct) | Se actualizó a 1.18.48 (la anterior no soportaba Java 21) y quedó explícita |
| — | Se pidió reevaluar si la paginación era necesaria | La IA argumentó mantenerla en el servidor y el desarrollador decidió mantenerla |

**Errores detectados y corregidos durante el desarrollo**

- **Contraseña en el primer commit**: la IA advirtió que la contraseña local de MySQL estaba escrita en `application.yaml`. Al inicio del proyecto, antes de empezar el desarrollo y con aprobación del desarrollador, se rehízo ese commit. Desde entonces todos los secretos van por variables de entorno.
- **CSRF en los tests**: el `csrf()` de spring-security-test no funciona con `csrf.spa()` (envía el token enmascarado). Se creó un helper (`CsrfComoAngular`) que lee la cookie y la reenvía en la cabecera, como hace Angular.
- **`csrf.spa()` no emite la cookie por sí solo**: sin un filtro adicional Angular nunca recibía el `XSRF-TOKEN`. Se agregó `CsrfCookieFilter`.
- **Peticiones anónimas creaban sesiones**: Spring guardaba la petición para redirigir después del login. Se desactivó con `NullRequestCache` y se agregó un test.
- **Los tests leían el `.env` del desarrollador**: un valor local hacía fallar el arranque de los tests. Se limitó la lectura del `.env` a perfiles distintos de `test`.
- **Login después de cerrar sesión (Angular)**: el logout borra la cookie CSRF y el siguiente login habría fallado con 403. Se resolvió volviendo a consultar `/api/auth/me`, que entrega una cookie nueva.
- **`Location` absoluto detrás de nginx**: perdía el puerto público. Se cambió a una ruta relativa, y se corrigió un test que no verificaba nada (`endsWith("")`).
- **CSP vs. estilos de Angular**: la optimización de estilos críticos de Angular usa un `onload` en línea que la CSP bloquearía, dejando la app sin estilos. Se desactivó esa optimización en el build.
- **Límite de nginx**: por defecto acepta 1 MB y habría rechazado fotos válidas de hasta 2 MB. Se ajustó a 5 MB, con respuesta JSON si se supera.

**Lo que el desarrollador no delegó**: la elección del stack y la arquitectura, la revisión de cada propuesta antes de implementarla, la aprobación de cada commit y del único cambio de historial, y las decisiones ante cada corrección listada arriba.

---

## Mejoras pendientes

- **Gestión de usuarios** desde la aplicación (hoy solo existe el administrador inicial y los usuarios se crean en la base).
- **Límite de intentos de login** para frenar ataques de fuerza bruta.
- **HTTPS** en nginx (con `COOKIE_SECURE=true`); la configuración ya está preparada para reconocer el esquema detrás del proxy.
- **Quitar metadatos EXIF** de las fotos (pueden incluir la ubicación GPS) volviendo a codificar la imagen al guardarla.
- **`actualizadoEn`** no cambia cuando solo se modifican teléfonos o correos (Hibernate solo detecta cambios en la tabla principal).
- **Tokens de remember-me** guardados con hash en la base (hoy se guardan tal cual, como hace la implementación estándar de Spring).
- **Robo de cookie de remember-me**: Spring lo detecta (`CookieTheftException`), pero hoy responde 500; debería responder 401 y avisar al usuario.
- **Pruebas end-to-end** automatizadas del flujo completo (hoy se verificó manualmente en el navegador) e **integración continua** que ejecute los tests en cada push.
- **Respaldo** programado del volumen de MySQL y de las fotos.

---

## Estructura del repositorio

```
reto-vonex/
├── gestion-backend/              Spring Boot (paquete com.gestion)
│   ├── src/main/java/com/gestion/
│   │   ├── config/               SecurityConfig, administrador inicial
│   │   ├── security/             UserDetailsService, filtro CSRF, respuestas JSON de seguridad
│   │   ├── controller/           AuthController, ContactoController
│   │   ├── dto/                  request / response
│   │   ├── mapper/               MapStruct
│   │   ├── service/              interfaces y serviceimpl/
│   │   ├── repository/
│   │   ├── entity/
│   │   ├── exception/            GlobalExceptionHandler y excepciones de negocio
│   │   └── storage/              almacenamiento y validación de fotos
│   ├── src/main/resources/db/migration/   scripts Flyway
│   └── Dockerfile
├── gestion-frontend/             Angular
│   ├── src/app/core/             sesión, guards, interceptor, encabezado
│   ├── src/app/features/         login y contactos (lista, formulario, detalle)
│   ├── nginx.conf
│   └── Dockerfile
├── docker-compose.yml
├── .env.example
└── CLAUDE.md                     instrucciones para el agente de IA
```
