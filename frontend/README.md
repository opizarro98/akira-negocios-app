# Akira Negocios — Frontend

Interfaz web del punto de venta Akira Negocios. Angular 19 + Angular Material,
sobre la plantilla Modernize (versión gratuita) ya adaptada.

## Levantar en local

Requisitos: Node 20 o superior y el backend corriendo (ver el [README general](../README.md)).

```bash
npm install
npm start          # http://localhost:4200
```

`npm start` redirige las llamadas a `/api` hacia el backend (`proxy.conf.js`), así que en
desarrollo no hace falta configurar CORS. Si el backend no está en el puerto 8080:

```bash
API_TARGET=http://localhost:8090 npm start
```

Inicia sesión con el administrador inicial que crea el backend (`ADMIN_USERNAME` / `ADMIN_PASSWORD`).

## Estructura

```
src/app/
  core/
    auth/        sesión (AuthService), interceptor JWT, guards de login y de rol
    api/         utilidades comunes de la API (mensajes de error)
  features/      una carpeta por módulo: pantalla + servicio HTTP
    auth/        login
    home/        inicio
    categories/  CRUD de categorías (módulo de referencia)
    employees/   registro de empleados (solo ADMINISTRADOR)
  layouts/       layout principal (menú lateral y barra superior) y layout en blanco
```

## Cómo agregar un módulo

1. Crea `features/<modulo>/` con su servicio (`<modulo>.service.ts`) y su componente.
   Usa `categories/` como ejemplo.
2. Agrega la ruta en `app.routes.ts`. Si es solo para algunos roles, usa
   `canActivate: [roleGuard]` y `data: { roles: [...] }`.
3. Agrega el item al menú en `layouts/full/sidebar/sidebar-data.ts` (con `roles` si aplica).
4. Si usas un ícono de Tabler nuevo, impórtalo en `app.config.ts`.

El token se agrega solo a cada petición. Si el backend responde 401, la sesión se cierra
y se vuelve al login. Los errores del backend se muestran con `errorMessage()` de `core/api`.
