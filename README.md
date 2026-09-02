# Terrum

Plataforma inmobiliaria para centralizar proyectos campestres, lotes, compradores, reservas, ventas, pagos, documentos y trazabilidad comercial de Terrum.

## Estado actual

Base técnica y primer release funcional:

- Backend Spring Boot 3 con Java 21.
- Frontend React, TypeScript y Vite.
- PostgreSQL con Docker Compose.
- Flyway para migraciones.
- Swagger/OpenAPI.
- Health check público.
- Catálogo público inicial de proyectos y lotes.
- Login con JWT para administración.
- Registro público de compradores.
- Usuario `SUPER_ADMIN` semilla.
- Gestión administrativa de usuarios con roles.
- Filtros y paginación en usuarios.
- Consulta administrativa de proyectos con filtros y paginación.
- Panel administrativo con navegación superior por módulos.
- Modo oscuro y fecha visible en el panel.
- Endpoint administrativo protegido para crear proyectos con lotes.
- Estructura preparada para monolito modular.

## Requisitos

- Java 21.
- Maven 3.9+.
- Node 24+.
- npm 11+.
- Docker y Docker Compose para levantar la solución completa.

## Ejecución local sin Docker

Backend:

```bash
cd backend
mvn test
mvn spring-boot:run
```

## Pruebas backend

Suite rápida normal, sin Docker:

```bash
cd backend
mvn test
```

Esta suite usa H2 y está pensada para ejecutarse durante el desarrollo diario.

Gate de integración PostgreSQL real, explícito y preparado para CI:

```bash
cd backend
mvn verify -Ppostgres-it
```

Este comando requiere Docker. Levanta automáticamente `postgres:16-alpine` con Testcontainers, aplica Flyway desde cero usando las migraciones reales, valida con Flyway y confirma el schema con Hibernate `ddl-auto=validate`. El correo SMTP no es una dependencia externa de este gate: el perfil `postgres-it` usa configuración dummy de test y no realiza conexión real. En un CI futuro, `mvn test` y `mvn verify -Ppostgres-it` deben ser obligatorios antes de merge o release.

Frontend:

```bash
cd frontend
npm install
npm run dev
```

## Ejecución con Docker en desarrollo con hot reload

Para trabajar sin reconstruir imágenes después de cada cambio, usa el compose de desarrollo:

```bash
./scripts/dev-up.sh
```

Servicios de desarrollo:

- Frontend Vite: `http://localhost:8081` (`8081` del host apunta al `5173` del contenedor).
- Backend Spring Boot: `http://localhost:8080`.
- PostgreSQL desde el host/WSL: `localhost:5433` → dentro de Docker `postgres:5432`.

En este modo el frontend corre con Vite y monta `./frontend` como bind mount. El volumen `frontend_node_modules_dev` mantiene `node_modules` aislado del host. Los cambios en `.tsx`, `.ts` y `.css` se reflejan con HMR o recargando la página.

El backend corre con Maven, monta `./backend` como bind mount y usa Spring Boot DevTools. `spring-boot:run` hace la compilación inicial y luego `backend/scripts/dev-watch.sh` detecta cambios posteriores en `src/main`, espera unos segundos para agrupar varios guardados y ejecuta una sola compilación con `mvn -DskipTests compile`. DevTools reinicia Spring automáticamente cuando cambian clases o resources.

Cuando vayas a trabajar pesado con OpenCode, correr muchos tests o tocar muchos archivos backend de golpe, conviene apagar el entorno DEV para liberar RAM/CPU y evitar compilaciones simultáneas:

```bash
./scripts/dev-down.sh
# trabajar con OpenCode / ejecutar pruebas puntuales
./scripts/dev-up.sh
```

Esto no borra volúmenes ni datos, y no requiere reconstruir imágenes para cambios normales en `.ts`, `.tsx`, `.css`, `.java`, `.yml` o resources.

### Administrador local de desarrollo

Para crear una cuenta local con rol `ADMIN_TERRUM`, define la contraseña únicamente en un archivo local no versionado:

```bash
touch .env.dev.local
```

Contenido esperado:

```dotenv
DEV_ADMIN_BOOTSTRAP_ENABLED=true
DEV_ADMIN_RESET_EXISTING_PASSWORD=false
DEV_ADMIN_EMAIL=admin@terrum.local
DEV_ADMIN_PASSWORD=<tu-password-local>
# Opcional: solo si esa cuenta debe quedar como propietaria SUPER_ADMIN en DEV.
DEV_ADMIN_SUPER_ADMIN_EMAIL=admin@terrum.local
```

No uses una contraseña real de producción. El archivo `.env.dev.local` está ignorado por Git. Si la cuenta ya existe, el backend no la duplica, no toca su contraseña y no reduce su rol. Para la cuenta marcada explícitamente en `DEV_ADMIN_SUPER_ADMIN_EMAIL`, el bootstrap DEV garantiza el rol `SUPER_ADMIN`. Para recuperar acceso en desarrollo de forma excepcional, activa temporalmente `DEV_ADMIN_RESET_EXISTING_PASSWORD=true`; esto solo funciona con perfil `dev`, actualiza la contraseña local si cambió, habilita la cuenta si estaba deshabilitada e invalida sesiones previas mediante `tokenVersion`. Después de recuperar acceso, vuelve a dejar `DEV_ADMIN_RESET_EXISTING_PASSWORD=false` para que los cambios de contraseña desde `/admin/mi-cuenta` sobrevivan reinicios.

Para detener sin borrar datos ni volúmenes:

```bash
./scripts/dev-down.sh
```

Logs útiles:

```bash
docker compose -f docker-compose.dev.yml logs -f frontend
docker compose -f docker-compose.dev.yml logs -f backend
docker compose -f docker-compose.dev.yml logs -f postgres
```

Solo deberías reconstruir o recrear imágenes si cambias Dockerfile, dependencias del sistema, versión base de la imagen o configuración estructural del contenedor. Cambios normales en código frontend/backend no requieren `docker compose build`.

## Ejecución con Docker tradicional / producción local

Primero crear el archivo `.env` a partir de `.env.example` y ajustar contraseñas locales.

```bash
docker compose up --build
```

Servicios:

- Backend: `http://localhost:8080`
- Swagger: `http://localhost:8080/swagger-ui.html`
- Health backend: `http://localhost:8080/api/v1/health`
- Catálogo público: `http://localhost:8080/api/v1/public/projects`
- Login: `POST http://localhost:8080/api/v1/auth/login`
- Registro comprador: `POST http://localhost:8080/api/v1/auth/register`
- Usuarios admin: `GET/POST http://localhost:8080/api/v1/admin/users`
- Crear proyecto administrativo: `POST http://localhost:8080/api/v1/admin/projects`
- Frontend Docker: `http://localhost:8081`
- Panel administrativo local: `http://localhost:5173/admin`
- PostgreSQL desde el host/WSL: `localhost:5433` → contenedor `5432`

## Backup y restore

La guía operativa de backup, restore y drill aislado está en [`docs/backup-restore.md`](docs/backup-restore.md). Cubre PostgreSQL con `pg_dump -Fc`, media local persistida en volumen, manifest con SHA-256 y guardrails para no restaurar accidentalmente sobre DEV/PROD.

## Usuario administrador local

El backend crea automáticamente un usuario administrador si no existe.

Valores por defecto para desarrollo local (pueden ser modificados en `.env.example`):

- Correo: El valor de `ADMIN_EMAIL`
- Contraseña: El valor de `ADMIN_PASSWORD`

En un ambiente real de producción se deben definir contraseñas fuertes de forma segura usando `.env`:

- `ADMIN_EMAIL`
- `ADMIN_PASSWORD`
- `JWT_SECRET`
- `ALLOWED_ORIGINS`

## Prueba rápida de API

Login:

```bash
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"<TU_CORREO_ADMIN>","password":"<TU_PASSWORD_ADMIN>"}'
```

## Panel administrativo

En desarrollo local con Vite:

```text
http://localhost:5173/admin
```

Funcionalidades actuales:

- Login con el usuario superadmin local.
- Dashboard con indicadores del catálogo y usuarios.
- Navegación superior por módulos.
- Modo oscuro.
- Fecha visible.
- Módulo de proyectos.
- Módulo de usuarios con filtros y paginación.
- Creación de usuarios internos por rol.
- Registro público de compradores desde el sitio público.
- Creación de proyectos con lote inicial.
- Publicación inmediata en el catálogo público.

Módulos visibles preparados:

- Proyectos.
- Usuarios.
- Reservas.
- Pagos.
- Seguridad.

## Retomar mañana

El producto quedó en un punto estable después de separar mejor el catálogo público de la gestión administrativa. Antes de seguir agregando módulos grandes, lo recomendado es validar Docker, levantar la solución completa y probar el flujo principal desde la interfaz.

### Punto de partida

- Backend Spring Boot compila y las pruebas pasan.
- Frontend React compila y pasa lint.
- El panel administrativo ya permite login, crear proyectos, crear usuarios, filtrar usuarios y filtrar proyectos.
- El módulo de proyectos ya usa un endpoint administrativo protegido con JWT.
- La consulta administrativa de proyectos soporta búsqueda por nombre o ubicación, filtro por estado y paginación.
- El catálogo público se mantiene separado en `/api/v1/public/projects`.
- El panel admin usa `/api/v1/admin/projects` para tareas internas.
- Docker Compose está preparado para PostgreSQL, backend y frontend.
- Docker no se pudo ejecutar en el WSL usado hoy porque no está disponible en esa distro.

### Primero validar Docker en WSL

```bash
docker --version
docker compose version
```

Si aparece que Docker no existe en WSL, activar la integración desde Docker Desktop:

```text
Docker Desktop > Settings > Resources > WSL Integration > activar esta distro
```

Después cerrar y abrir la terminal, o ejecutar desde PowerShell:

```powershell
wsl --shutdown
```

### Levantar todo con Docker

```bash
cp .env.example .env
docker compose up --build
```

URLs principales:

- Frontend Docker: `http://localhost:8081`
- Backend: `http://localhost:8080`
- Health: `http://localhost:8080/api/v1/health`
- Swagger: `http://localhost:8080/swagger-ui.html`
- Catálogo público: `http://localhost:8080/api/v1/public/projects`

Usuario local inicial (ver configuración del `.env`):

- Correo: El valor de `ADMIN_EMAIL`
- Contraseña: El valor de `ADMIN_PASSWORD`

### Flujo manual recomendado

1. Abrir `http://localhost:8081` y revisar que cargue el sitio público.
2. Entrar al panel administrativo desde `/admin`.
3. Iniciar sesión con el superadmin local.
4. Crear un proyecto con un lote inicial.
5. Confirmar que el proyecto aparece en el catálogo público.
6. Registrar un comprador desde el sitio público.
7. Volver al panel admin y revisar el comprador en usuarios.
8. Probar filtros de usuarios por nombre, rol y estado.
9. Probar filtros administrativos de proyectos por nombre, ubicación y estado.
10. Probar paginación de proyectos y usuarios si hay varios registros.
11. Probar un error controlado, por ejemplo crear usuario con correo repetido.

### Si Docker sigue sin funcionar

Levantar backend y frontend por separado:

```bash
cd backend
mvn spring-boot:run
```

```bash
cd frontend
npm run dev
```

Para backend local sin Docker se necesita PostgreSQL disponible en `localhost:5433` con las credenciales de `.env.example`, o ajustar las variables de entorno correspondientes. Dentro de Docker, el backend sigue usando `postgres:5432`.

## Docker en WSL

Si Docker responde con `permission denied while trying to connect to the docker API`, agrega tu usuario al grupo `docker`:

```bash
sudo usermod -aG docker $USER
```

Luego cierra la terminal WSL y vuelve a abrirla, o ejecuta desde PowerShell:

```powershell
wsl --shutdown
```

Después valida:

```bash
docker ps
docker compose build
docker compose up --build
```

Crear proyecto usando el token recibido:

```bash
curl -X POST http://localhost:8080/api/v1/admin/projects \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer TU_TOKEN" \
  -d '{
    "name": "Bosques de Terrum",
    "location": "Armenia, Quindio",
    "description": "Proyecto campestre para validar el flujo administrativo.",
    "status": "ACTIVE",
    "startingPrice": 88000000,
    "areaRange": "1000 m2 - 1800 m2",
    "lots": [
      {
        "code": "BT-01",
        "areaSquareMeters": 1100,
        "price": 88000000,
        "status": "AVAILABLE"
      }
    ]
  }'
```

Crear usuario interno como superadmin:

```bash
curl -X POST http://localhost:8080/api/v1/admin/users \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer TU_TOKEN" \
  -d '{
    "fullName": "Vendedor Terrum",
    "email": "vendedor@tu-dominio.com",
    "password": "VendedorPassword123*",
    "role": "VENDEDOR",
    "enabled": true
  }'
```

Listar usuarios con filtros y paginación:

```bash
curl "http://localhost:8080/api/v1/admin/users?role=VENDEDOR&page=0&size=8" \
  -H "Authorization: Bearer TU_TOKEN"
```

Listar proyectos administrativos con filtros y paginación:

```bash
curl "http://localhost:8080/api/v1/admin/projects?search=Bosques&status=ACTIVE&page=0&size=8" \
  -H "Authorization: Bearer TU_TOKEN"
```

Registrar comprador públicamente:

```bash
curl -X POST http://localhost:8080/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "fullName": "Comprador Demo",
    "email": "comprador@tu-dominio.com",
    "password": "CompradorPassword123*"
  }'
```

## Arquitectura

La arquitectura definida es un monolito modular para backend y un frontend separado. Esta decisión evita la complejidad prematura de microservicios y mantiene límites claros por dominio.

Módulos iniciados:

- Autenticación básica JWT.
- Registro de compradores.
- Usuarios y roles.
- Proyectos inmobiliarios.
- Lotes.

Módulos planeados:

- Refresh token, logout y 2FA.
- Clientes/compradores.
- Reservas.
- Ventas.
- Pagos.
- Documentos.
- CRM comercial.
- Reportes.
- Contenido público.

## Próximo release recomendado

Continuar por fases, sin construir todo de golpe. La siguiente fase recomendada es iniciar `Reservas` con alcance mínimo, porque el proyecto ya tiene proyectos, lotes, usuarios y estados de lote.

Alcance recomendado:

- Crear migración para tabla `reservations`.
- Relacionar reserva con lote, comprador y usuario responsable.
- Crear estados iniciales: `PENDING`, `APPROVED`, `CANCELLED`.
- Crear endpoint administrativo protegido para reservar un lote disponible.
- Validar que no se pueda reservar un lote vendido o ya reservado.
- Cambiar el estado del lote a `RESERVED` cuando la reserva se crea correctamente.
- Agregar prueba de integración del flujo feliz y del caso inválido.
- Conectar el módulo visual de `Reservas` solo si el backend queda estable primero.

Después de reservas mínimas, seguir con `Clientes/Compradores` para enriquecer datos comerciales:

- Documento, teléfono, ciudad y fuente de contacto.
- Estado comercial del comprador.
- Vendedor asignado.
- Notas y seguimiento.

Después de ese release, seguir con:

- Ventas.
- Pagos y comprobantes.
- Documentos.
- Auditoría de acciones críticas.
- Refresh token, logout real y 2FA.

## Estado de verificación

Última verificación ejecutada correctamente:

```bash
cd backend
mvn test
```

```bash
cd frontend
npm run build
npm run lint
```

Resultado actual:

- Backend: 9 pruebas pasando.
- Frontend: build correcto.
- Frontend: lint correcto.
- Docker: pendiente de validar cuando Docker Desktop tenga activada la integración con WSL.
