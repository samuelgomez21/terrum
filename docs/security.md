# Seguridad

## Enfoque

La plataforma ya cuenta con autenticación inicial basada en JWT para proteger endpoints administrativos. El siguiente paso de seguridad es completar refresh tokens, logout, permisos finos y autenticación en dos pasos.

## Reglas

- Las contraseñas se almacenarán con BCrypt.
- Los tokens no se escribirán en logs.
- Los endpoints privados se protegerán con permisos explícitos.
- El 2FA será obligatorio para roles administrativos.
- Las subidas de archivos deberán validar tipo, peso y permisos.
- Las acciones críticas deberán generar auditoría.

## Implementado actualmente

- `POST /api/v1/auth/login` para obtener token JWT.
- Usuario administrador local creado por variables de entorno.
- Contraseñas almacenadas con BCrypt.
- `/api/v1/admin/**` protegido por rol `SUPER_ADMIN` o `ADMIN_TERRUM`.
- `/api/v1/public/**`, health y Swagger públicos.

Variables importantes:

- `JWT_SECRET`
- `JWT_EXPIRATION_MINUTES`
- `ADMIN_EMAIL`
- `ADMIN_PASSWORD`

## Roles iniciales

- `SUPER_ADMIN`
- `ADMIN_TERRUM`
- `VENDEDOR`
- `COMPRADOR`


## IP de cliente y proxies

Configuración visible:

```yaml
terrum:
  security:
    trust-forwarded-headers: false
```

Por defecto está en `false` para que Terrum use `remoteAddr` y no confíe en headers enviados por el usuario. Solo debe activarse en `true` cuando el backend esté detrás de un reverse proxy o load balancer confiable que sobrescriba `X-Forwarded-For` y `X-Real-IP`.

No expongas el backend directamente a internet confiando en esos headers, porque un cliente podría falsificarlos y afectar controles como rate limiting por IP.
