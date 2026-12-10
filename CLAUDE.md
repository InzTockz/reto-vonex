# CLAUDE.md

Instrucciones para el agente de IA que trabaja en este repositorio.

## Contexto

Gestor de contactos (clientes y proveedores) para una pequeña empresa que hoy usa hojas de cálculo: pierde datos, tiene duplicados y cualquiera ve todo. Es una prueba técnica: **el desarrollador debe poder explicar cada línea**. Por eso:

- Antes de implementar algo no trivial, explica el plan en pocas líneas y espera confirmación.
- Prefiere código simple y explicable a código "ingenioso". Nada de dependencias sin justificar.
- Si una instrucción del desarrollador choca con una regla de seguridad de este archivo, avisa antes de seguir.

## Stack

| Capa | Tecnología |
|---|---|
| Backend | Java 21, Spring Boot 4.2, Spring Security, Spring Data JPA, Bean Validation, MapStruct, Lombok |
| Frontend | Angular 20 (componentes standalone, signals, control flow `@if`/`@for`, reactive forms) |
| Base de datos | MySQL 8 |
| Infraestructura | Docker: un Dockerfile por proyecto + `docker-compose.yml` en la raíz |

## Arquitectura

Frontend y backend separados (decisión consciente, justificada en el README), servidos bajo **un mismo origen**:

```
Navegador → frontend (nginx :80) ─┬─ /        → Angular compilado
                                  └─ /api/**  → backend (Spring Boot :8080) → db (MySQL :3306)
```

- Solo nginx se publica al host. Backend y base de datos quedan en la red interna de Docker.
- Por el mismo origen **no se configura CORS**. En desarrollo, `ng serve` usa `proxy.conf.json` para replicar el `/api`.
- Fotos en un volumen Docker (`/app/fotos`), datos de MySQL en el volumen `mysql_data`.

## Estructura

```
reto-vonex/
├── gestion-backend/        com.gestion
│   ├── config/             SecurityConfig, UsuarioInicialConfig, configuración de almacenamiento
│   ├── security/           UserDetailsService, filtro de cookie CSRF, respuestas JSON de seguridad
│   ├── controller/         AuthController, ContactoController
│   ├── dto/request|response
│   ├── mapper/             MapStruct
│   ├── service/ + serviceimpl/
│   ├── repository/
│   ├── entity/
│   ├── exception/          GlobalExceptionHandler + excepciones de negocio
│   └── storage/            FotoStorageService
├── gestion-frontend/src/app
│   ├── core/               auth.service, auth.guard, manejo de errores HTTP
│   ├── features/auth/      login
│   ├── features/contactos/ lista, formulario (crear/editar), detalle
│   └── shared/
├── docker-compose.yml
└── .env.example
```

## Comandos

```bash
# Todo el sistema
docker compose up --build

# Backend (desde gestion-backend/)
./mvnw spring-boot:run
./mvnw test        # requiere Docker: Testcontainers levanta un MySQL 8.4 temporal

# Frontend (desde gestion-frontend/)
npm install
npm start          # ng serve con proxy a /api
npm test
npm run build
```

## Buenas prácticas y SOLID

- **Nombres descriptivos, sin abreviaturas**: variables, parámetros, alias JPQL y métodos dicen qué son (`textoBusqueda`, `paginacion`, `contacto`), nunca `q`, `c`, `x`, `tmp`.
- **S (responsabilidad única)**: cada clase hace una cosa. El controller solo recibe y responde; las reglas de negocio van en el service; guardar archivos va en `FotoStorageService`; mapear entidad ↔ DTO va en el mapper.
- **O (abierto/cerrado)**: reglas nuevas se agregan sin reescribir las existentes (p. ej. una anotación de validación nueva, no un `if` más en un método gigante).
- **L (sustitución de Liskov)**: una implementación debe poder reemplazar a su interfaz sin sorpresas (mismo contrato, mismas excepciones documentadas).
- **I (segregación de interfaces)**: interfaces pequeñas y específicas (`ContactoService`, `FotoStorageService`), no una interfaz genérica para todo.
- **D (inversión de dependencias)**: se depende de interfaces, inyectadas por constructor (`private final` + constructor), nunca con `@Autowired` en atributos.
- Métodos cortos, sin código muerto ni comentarios que repitan lo que el código ya dice: los comentarios explican el **porqué**.
- Versiones de dependencias que generan código (Lombok, MapStruct) **declaradas explícitamente** en el pom, iguales en la dependencia y en los annotation processors.

## Modelo de datos

- `tbl_usuario`: `id_usuario`, `username` (UNIQUE), `password` (hash BCrypt), `rol` (ADMINISTRADOR | USUARIO), `estado`.
- `tbl_contacto`: `id_contacto`, `nombres`, `apellidos`, `dni` (VARCHAR(8) UNIQUE), `tipo` (CLIENTE | PROVEEDOR), `foto` (nombre UUID del archivo), `creado_en`, `actualizado_en`.
- `tbl_contacto_telefono` y `tbl_contacto_correo`: tablas hijas 1:N de `tbl_contacto`.
- `persistent_logins`: tokens de remember-me de Spring Security.

Convenciones JPA:
- El DNI y los teléfonos son `String`, nunca numéricos (pierden ceros y no se operan).
- Colecciones con `@OneToMany` hacia entidades hijas. Nunca `@Column` sobre un `Set`.
- **No usar `@Data` en entidades**: solo `@Getter`/`@Setter` (evita bucles en `equals`/`hashCode`/`toString`).
- Los enums se guardan con `@Enumerated(EnumType.STRING)`.

## API

| Método | Ruta | Acceso |
|---|---|---|
| POST | `/api/auth/login` | público |
| POST | `/api/auth/logout` | autenticado |
| GET | `/api/auth/me` | autenticado |
| GET | `/api/contactos?busqueda=&page=&size=` | autenticado (búsqueda y paginación en el servidor) |
| GET | `/api/contactos/{id}` | autenticado |
| POST | `/api/contactos` (multipart: `datos` + `foto`) | autenticado |
| PUT | `/api/contactos/{id}` (multipart: `datos` + `foto` opcional) | autenticado |
| DELETE | `/api/contactos/{id}` | ADMINISTRADOR |
| GET | `/api/contactos/{id}/foto` | autenticado |

- Los controladores reciben y devuelven **DTOs, nunca entidades**. El controller solo traduce HTTP; las reglas van en el service.
- Crear y editar usan `multipart/form-data`: parte `datos` con el JSON de `ContactoRequest` (Content-Type `application/json`) y parte `foto` con el archivo.
- Listado: `page` (desde 0), `size` (1–50, por defecto 10), orden fijo por apellidos y nombres. Respuesta `PaginaResponse` (`contenido`, `pagina`, `tamanio`, `totalElementos`, `totalPaginas`), nunca el `Page` de Spring.
- `fotoUrl` lleva `?v=<versión>` para que el navegador no muestre una foto vieja desde su caché.
- Errores: siempre `ErrorResponse` (`estado`, `mensaje`, `errores` campo → mensaje) desde `GlobalExceptionHandler`: 400 (validación o regla), 401, 403, 404, 409 (DNI duplicado), 413 (foto > 2 MB).

## Reglas de negocio

Se validan **siempre en el backend** (Bean Validation en DTOs + reglas en el service). Las validaciones de Angular son solo para la experiencia de usuario.

| Campo | Regla |
|---|---|
| DNI | 8 dígitos numéricos, único (409 si ya existe) |
| Nombres y apellidos | obligatorios, 2–100 caracteres, letras (con tildes y ñ) y espacios |
| Teléfonos | mínimo 1, máximo 5; celular peruano `^9\d{8}$`; sin repetidos en el contacto |
| Correos | mínimo 1, máximo 5; formato válido; se guardan en minúsculas; sin repetidos |
| Foto | obligatoria al crear, opcional al editar (si no se envía se conserva); JPG/PNG/WebP, máximo 2 MB, validada por contenido (magic bytes), renombrada con UUID; al reemplazarla o eliminar el contacto se borra el archivo anterior solo si la transacción se confirma |
| Nombres, apellidos, correos | se normalizan antes de validar repetidos: espacios sobrantes fuera, correos en minúsculas |
| Tipo | obligatorio: CLIENTE o PROVEEDOR |
| Eliminar | solo ADMINISTRADOR; borra también el archivo de la foto |
| Usuarios | sin registro público; se crean por script semilla o un administrador |

Si cambias o agregas una regla, actualiza también la sección de reglas del README.

## Seguridad (no negociable)

- Contraseñas con `BCryptPasswordEncoder`. Nunca en texto plano ni en logs.
- **Sesión persistente**: sesión de Spring Security (`JSESSIONID`) + remember-me con `PersistentTokenBasedRememberMeServices` y `JdbcTokenRepositoryImpl` (tabla `persistent_logins`). El logout borra los tokens del usuario y las cookies.
- **Cookies** `HttpOnly`, `SameSite=Lax` y `Secure` cuando haya HTTPS. **Nunca guardar tokens en `localStorage`.**
- **CSRF activo**: `csrf.spa()` (Spring Security 7) + `CsrfCookieFilter`, porque `spa()` no genera el token por sí solo y sin el filtro Angular no recibiría la cookie `XSRF-TOKEN`. Angular envía `X-XSRF-TOKEN` automáticamente. **Prohibido `csrf().disable()`.**
- En los tests, el `csrf()` de spring-security-test no sirve con la configuración SPA (envía el token enmascarado): se usa el helper que lee la cookie y la reenvía en la cabecera, igual que Angular.
- Login con `formLogin` (parámetros `username` y `password`) que responde JSON; mismo mensaje para usuario inexistente, contraseña incorrecta o usuario deshabilitado.
- Las peticiones anónimas no crean sesión (`NullRequestCache`).
- El primer administrador se crea al arrancar desde `APP_ADMIN_USERNAME` / `APP_ADMIN_PASSWORD`, nunca desde una migración con contraseña.
- Los GET nunca modifican datos.
- La autorización real está en `SecurityConfig` (`/api/**` autenticado, DELETE solo ADMINISTRADOR). Los guards de Angular solo ocultan pantallas.
- Fotos: fuera de cualquier carpeta pública, servidas solo por el endpoint autenticado, nombre generado (nunca el nombre original), sin rutas armadas con datos del usuario.
- Los mensajes de error no revelan detalles internos (stack traces, SQL, si un usuario existe o no).
- **Secretos solo por variables de entorno.** `application.yaml` usa `${DB_URL}`, `${DB_USERNAME}`, `${DB_PASSWORD}`, `${REMEMBER_ME_KEY}`, etc. El `.env` está en `.gitignore`; cada variable nueva se agrega a `.env.example` con un valor de ejemplo.

## Pruebas y verificación

- Cada regla de negocio tiene al menos un test (caso válido y caso inválido), por la API completa en `ContactoApiTest`.
- Los tests usan el perfil `test`: MySQL en Testcontainers y **no leen el `.env`** del desarrollador, para dar el mismo resultado en cualquier máquina.
- Para enviar CSRF en tests usar `CsrfComoAngular.token(mockMvc)`, no `csrf()` de spring-security-test.
- Tests de seguridad con MockMvc: sin sesión → 401; USUARIO intentando DELETE → 403; POST sin CSRF → 403.
- Antes de dar algo por terminado: compila, los tests pasan y lo probaste con el sistema levantado. Si algo no se pudo verificar, dilo explícitamente.

## Git

- Commits pequeños, uno por cambio lógico, con mensajes en español que digan qué cambió.
- No hacer commit sin que el desarrollador revise el cambio y lo pida.
- Nunca reescribir el historial (`rebase`, `--amend` de commits ya subidos, `push --force`).
- Nunca commitear `.env`, credenciales, `node_modules/`, `target/` ni la configuración del IDE.

## Registro del trabajo con IA

El README debe explicar cómo se trabajó con la IA. Cuando propongas algo que el desarrollador corrija o descarte, o detectes un error en código previo, menciónalo de forma explícita para que pueda registrarlo.
