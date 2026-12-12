# Akira Negocios — Backend

API REST del punto de venta Akira Negocios: inventario, ventas, clientes y proveedores
para negocios con una o varias sucursales.

**Stack:** Java 17 · Spring Boot 3.4 · Spring Security + JWT · Spring Data JPA ·
PostgreSQL 16 · Flyway · MapStruct · springdoc-openapi · Testcontainers.

## Levantar en local

Requisitos: Java 17 y Docker.

```bash
# 1. Base de datos
docker compose up -d db

# 2. Variables de entorno
cp .env.example .env
# Edita .env: genera JWT_SECRET con `openssl rand -base64 32`
# y define ADMIN_PASSWORD para el administrador inicial.
set -a; source .env; set +a

# 3. Backend (aplica las migraciones de Flyway al arrancar)
./mvnw spring-boot:run
```

- API: `http://localhost:8080/api`
- Documentación (Swagger): `http://localhost:8080/api/swagger-ui.html`

El primer arranque crea el usuario administrador con `ADMIN_USERNAME` / `ADMIN_PASSWORD`
si la base no tiene usuarios. No existe registro público: los demás usuarios los crea
un administrador desde `POST /api/employees`.

## Autenticación y roles

1. `POST /api/auth/login` con `{"username": "...", "password": "..."}` devuelve el token,
   los roles y la sucursal del usuario.
2. Todas las demás rutas requieren el encabezado `Authorization: Bearer <token>`.

Roles: `ADMINISTRADOR`, `VENDEDOR`, `BODEGUERO` (enum `RolUserEnum`). Los permisos se
declaran en cada endpoint con `@PreAuthorize`.

## Base de datos

El esquema lo administra Flyway (`src/main/resources/db/migration`); Hibernate solo lo
valida (`ddl-auto=validate`). Para cambiar el esquema:

1. Modifica la entidad.
2. Crea una nueva migración `V<n>__descripcion.sql`. Nunca edites una migración ya aplicada.
3. Corre las pruebas: fallan si la entidad y la migración no coinciden.

## Pruebas

```bash
./mvnw test
```

Las pruebas de integración levantan su propio PostgreSQL con Testcontainers (requieren Docker).

## Convenciones para nuevos módulos

`CategoryController` es el módulo de referencia. Cada módulo nuevo sigue el mismo patrón:

- DTOs `XxxRequest` (con validaciones) y `XxxResponse` en `model/dto/xxx`; las entidades
  nunca salen de la API.
- Mapper MapStruct en `service/mapper`.
- Servicio con `@Transactional` y excepciones `ResourceNotFoundException` (404) y
  `DuplicateResourceException` (409); el manejador global da formato a los errores.
- Endpoints REST en plural (`/categories`, `/clients`, `/employees`) con permisos por rol.
- Borrado lógico con el campo `active`.
- Prueba de integración del flujo principal.
