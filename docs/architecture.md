# Arquitectura Terrum

## Decisión principal

Terrum se desarrollará como una aplicación compuesta por frontend, backend y base de datos separados. El backend será un monolito modular con Spring Boot.

Esta decisión permite:

- Mantener el código organizado por dominios.
- Evitar la complejidad prematura de microservicios.
- Facilitar pruebas, despliegue y sustentación.
- Escalar posteriormente si un módulo lo exige.

## Capas del backend

Cada módulo debe respetar esta separación:

- `controller`: entrada HTTP y validación inicial.
- `dto`: datos de entrada y salida.
- `service`: reglas de negocio.
- `repository`: acceso a datos.
- `entity`: modelo persistente.

Los controladores no deben contener lógica de negocio. Las entidades no deben exponerse directamente por API cuando haya datos sensibles o reglas de transformación.

## Módulos planeados

- `auth`: login, refresh token, logout y 2FA.
- `users`: usuarios internos y compradores.
- `roles`: roles, permisos y scopes.
- `projects`: proyectos de parcelación.
- `lots`: lotes campestres y disponibilidad.
- `customers`: compradores y contactos.
- `reservations`: apartados de lotes.
- `sales`: trazabilidad comercial y cierre de ventas.
- `payments`: pagos y comprobantes.
- `documents`: contratos y archivos.
- `crm`: tareas, notas y seguimiento.
- `reports`: indicadores y reportes.
- `content`: contenido público del sitio.

## Seguridad

La seguridad se implementará con Spring Security, JWT, refresh tokens, roles, permisos y autenticación en dos pasos.

El 2FA será obligatorio para usuarios administrativos. Para compradores puede dejarse configurable.

## Patrones aplicables

- Strategy para canales de notificación.
- Adapter para servicios externos como correo, storage o WhatsApp.
- Facade para procesos complejos como convertir una reserva en venta.
- Repository para persistencia.
- DTO Mapper para separar entidades de respuestas API.

No se deben usar patrones si no aportan claridad o mantenibilidad.
