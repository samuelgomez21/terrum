# Pruebas

## Backend

Pruebas esperadas:

- Unitarias para servicios.
- Integración para controladores.
- Integración para repositorios.
- Seguridad por rol y permiso.
- Flujos de autenticación y 2FA.
- Reservas, ventas, pagos y cambios de estado.

Pruebas actuales:

- Carga del contexto Spring Boot.
- Health check público.
- Catálogo público de proyectos y lotes.
- Login JWT.
- Validación de payload de login.
- Protección de endpoint administrativo sin token.
- Creación administrativa de proyectos con token.
- Validación de payload para proyectos y lotes.

Comando actual:

```bash
cd backend
mvn test
```

## Frontend

Pruebas esperadas:

- Componentes principales.
- Formularios.
- Rutas protegidas.
- Flujos end-to-end con Playwright.

Comando actual de build:

```bash
cd frontend
npm install
npm run build
```
