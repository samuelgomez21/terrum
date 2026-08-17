# Modelo De Base De Datos

## Motor

PostgreSQL será la base de datos principal. Las migraciones se manejarán con Flyway.

## Entidades implementadas inicialmente

- `app_metadata`
- `projects`
- `lots`

## Entidades planeadas

- `users`
- `roles`
- `permissions`
- `user_roles`
- `role_permissions`
- `refresh_tokens`
- `two_factor_codes`
- `audit_logs`
- `project_images`
- `lot_status_history`
- `customers`
- `customer_notes`
- `reservations`
- `reservation_status_history`
- `sales`
- `sale_status_history`
- `payments`
- `payment_receipts`
- `documents`
- `crm_tasks`
- `notifications`
- `content_pages`

## Regla importante

No se deben modificar migraciones antiguas después de aplicarlas en un ambiente compartido. Cada cambio debe entrar como una migración nueva.
