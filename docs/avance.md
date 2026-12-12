# Avance del proyecto

Última actualización: 12 de diciembre de 2026.

El objetivo inmediato es un **MVP que permita hacer una venta real en una sucursal**
(fases 0 a 2). La facturación electrónica del SRI y los reportes van en la fase 3,
porque requieren el RUC activo y la firma electrónica.

| Fase | Contenido | Estado |
| --- | --- | --- |
| 0. Cimientos | Seguridad, modelo de datos, migraciones, módulo de referencia | Terminada |
| 1. Catálogo | Empresa, sucursales, usuarios, productos, stock, pantallas de gestión | Siguiente |
| 2. Venta (MVP) | Pantalla de venta, pagos, crédito, caja por turno, ticket | Pendiente |
| 3. Completar | Facturación SRI, compras a proveedor, reportes, dashboard | Pendiente |

Puntos de control: la fase 0 cierra con la API probada en Swagger, la fase 1 con el
catálogo y el stock cargados, y la fase 2 con la primera venta real en una tienda.

## Fase 0: Cimientos (terminada)

### Backend

- [x] Login con JWT. La clave secreta y la duración del token vienen de variables de entorno.
- [x] Todas las rutas requieren sesión, salvo `/auth/login` y Swagger.
- [x] Roles unificados en `ADMINISTRADOR`, `VENDEDOR` y `BODEGUERO`, con permisos por endpoint.
- [x] Administrador inicial creado al arrancar. Se eliminó el registro público.
- [x] Token inválido o vencido: respuesta 401 en JSON.
- [x] Auditoría: cada registro guarda quién lo creó y modificó, y cuándo.
- [x] Modelo de datos corregido: tipos de dato, nombres de columnas, cascadas, IVA por
      línea y pagos en efectivo sin cuenta bancaria.
- [x] Flyway con la migración inicial `V1__esquema_inicial.sql`; Hibernate solo valida.
- [x] DTOs y MapStruct: las entidades no salen de la API.
- [x] Errores con formato único y mensajes en español (400, 401, 403, 404, 409).
- [x] Swagger en `/api/swagger-ui.html`.
- [x] CRUD de Categorías como módulo de referencia.
- [x] Alta de empleado (persona, empleado, usuario y roles) y alta de cliente.
- [x] 11 pruebas automáticas (unitarias y de integración con PostgreSQL real).

### Frontend

- [x] Sesión con vencimiento, interceptor JWT y cierre de sesión automático ante un 401.
- [x] Guards de sesión y de rol; menú filtrado por rol.
- [x] Pantallas: login, inicio, Categorías (CRUD completo) y registro de empleados.
- [x] Plantilla Modernize limpia: sin páginas de ejemplo, enlaces PRO ni librerías sin uso.
- [x] Proxy de desarrollo (`/api`) configurable con `API_TARGET`.

### Infraestructura

- [x] Monorepo `akira-negocios-app` con el historial de los dos repositorios anteriores.
- [x] `docker-compose.yml` con PostgreSQL 16 y `.env.example` en la raíz.
- [x] CI en GitHub Actions: pruebas del backend y build del frontend en cada PR.

### Pendientes que quedaron de la fase 0

- [ ] Rotar las credenciales que quedaron en el historial de git (la clave JWT anterior y
      `postgres`/`root`). El código ya no las usa; solo importa si algún servidor real las tiene.
- [ ] Archivar en GitHub los repositorios `akira-Negocios` y `akira-Negocios-FrontEnd`.

## Fase 1: Catálogo (siguiente)

Cada módulo incluye backend (DTO, servicio, endpoints, prueba) y pantalla, siguiendo el
patrón de Categorías.

- [ ] Empresa: datos del negocio, RUC y tarifa de IVA por defecto.
- [ ] Sucursales: CRUD y asignación de empleados a una sucursal.
- [ ] Empleados: listado, edición, desactivación y cambio de contraseña.
- [ ] Proveedores: CRUD.
- [ ] Clientes: listado, edición y búsqueda por identificación (el alta ya existe).
- [ ] Productos: CRUD con categoría, proveedor, precios, IVA y código de barras.
- [ ] Stock por sucursal: carga inicial y movimientos de entrada y salida con motivo.
- [ ] Alertas de stock mínimo.
- [ ] Datos semilla en una migración: cliente "Consumidor final" y bancos de Ecuador.

**Punto de control:** catálogo y stock de una sucursal real cargados en el sistema.

## Fase 2: Venta (MVP)

- [ ] Venta como una sola transacción: descuenta stock, registra el movimiento, los pagos y,
      si es a crédito, la deuda del cliente.
- [ ] Pantalla de venta rápida: búsqueda, lector de código de barras y atajos de teclado.
- [ ] Pagos mixtos: efectivo, tarjeta, transferencia y QR.
- [ ] Ventas a crédito y abonos de clientes.
- [ ] Caja por turno: apertura, cierre y arqueo.
- [ ] Ticket para impresora térmica.

**Punto de control:** primera venta real en una tienda.

## Fase 3: Completar

- [ ] Facturación electrónica SRI: XML, firma, envío y RIDE en PDF. Requiere RUC activo,
      firma electrónica (.p12) y habilitación en el ambiente de pruebas del SRI.
- [ ] Compras a proveedor con ingreso de mercadería.
- [ ] Reportes: ventas por día, producto y vendedor; stock bajo; cuentas por cobrar.
- [ ] Dashboard con datos reales.
- [ ] Imágenes Docker de backend y frontend para desplegar.
