# Akira Negocios

Sistema de punto de venta para negocios con una o varias sucursales: inventario por
sucursal, ventas al contado y a crédito, clientes, proveedores y, más adelante,
facturación electrónica del SRI (Ecuador).

| Carpeta | Qué contiene | Stack |
| --- | --- | --- |
| [`backend/`](backend/) | API REST | Java 17, Spring Boot 3.4, Spring Security + JWT, JPA, PostgreSQL, Flyway |
| [`frontend/`](frontend/) | Interfaz web | Angular 19, Angular Material |
| [`docs/`](docs/) | Avance del proyecto y decisiones técnicas | Markdown |

Estado actual: **fase 1 terminada** (catálogo, clientes, proveedores, empleados y stock por sucursal). Sigue la fase 2: la venta.
Detalle y próximos pasos en [`docs/avance.md`](docs/avance.md).

## Levantar el proyecto en local

Requisitos: Java 17, Node 20 o superior y Docker.

```bash
# 1. Variables de entorno (una sola vez)
cp .env.example .env
#    Edita .env: JWT_SECRET (openssl rand -base64 32) y ADMIN_PASSWORD.

# 2. Base de datos
docker compose up -d db

# 3. Backend: terminal 1
cd backend
# (el backend lee ../.env automaticamente)
./mvnw spring-boot:run

# 4. Frontend: terminal 2
cd frontend
npm install
npm start
```

Abre `http://localhost:4200` e inicia sesión con `ADMIN_USERNAME` / `ADMIN_PASSWORD`.
La documentación de la API (Swagger) está en `http://localhost:8080/api/swagger-ui.html`.

Si el puerto 8080 está ocupado, cambia `SERVER_PORT` y `API_TARGET` en `.env`
(por ejemplo, 8090) y arranca el frontend con `API_TARGET=http://localhost:8090 npm start`.

## Cómo trabajamos

- **Ramas:** `main` siempre funciona. Cada cambio va en una rama (`feat/ventas`, `fix/login`)
  y entra por Pull Request.
- **CI:** cada PR corre las pruebas del backend y el build del frontend
  (`.github/workflows/ci.yml`). No se fusiona un PR con el CI en rojo.
- **Commits:** prefijo y descripción corta en español, como en el historial
  (`OP - Add: ...`, `OP - Fix: ...`).
- **Base de datos:** todo cambio de esquema es una migración nueva de Flyway en
  `backend/src/main/resources/db/migration`; nunca se edita una ya aplicada.
- **Módulos nuevos:** se copian los patrones de Categorías, tanto en el backend
  (`CategoryController`) como en el frontend (`features/categories`). Ver los README de cada carpeta.
- **Decisiones técnicas:** se anotan en [`docs/decisiones.md`](docs/decisiones.md).
- **Avance:** al cerrar una tarea o una fase se actualiza [`docs/avance.md`](docs/avance.md).

## Usuarios y roles

| Rol | Puede |
| --- | --- |
| ADMINISTRADOR | Todo, incluido registrar empleados y sus usuarios |
| VENDEDOR | Registrar clientes y ventas; ver catálogo |
| BODEGUERO | Gestionar catálogo e inventario |

No hay registro público: el administrador inicial se crea al primer arranque del backend
y él registra al resto del personal.
