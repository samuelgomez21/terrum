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

Frontend:

```bash
cd frontend
npm install
npm run dev
```

## Ejecución con Docker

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
