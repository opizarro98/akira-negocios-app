# Avance del proyecto

Última actualización: 18 de diciembre de 2026.

El objetivo inmediato es un **MVP que permita hacer una venta real en una sucursal**
(fases 0 a 2). La facturación electrónica del SRI y los reportes van en la fase 3,
porque requieren el RUC activo y la firma electrónica.

| Fase | Contenido | Estado |
| --- | --- | --- |
| 0. Cimientos | Seguridad, modelo de datos, migraciones, módulo de referencia | Terminada |
| 1. Catálogo | Empresa, sucursales, usuarios, productos, stock, pantallas de gestión | Terminada (falta cargar datos reales) |
| 2. Venta (MVP) | Carga masiva de productos, pantalla de venta, pagos, crédito, caja por turno, ticket | En curso |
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

## Fase 1: Catálogo (terminada)

Cada módulo tiene backend (DTO, servicio, endpoints, pruebas) y pantalla.

### Backend

- [x] Empresa: `GET/PUT /company` (una sola empresa; solo el administrador la edita).
- [x] Sucursales: CRUD en `/branches` con borrado lógico.
- [x] Empleados: listado, edición, desactivación (ya no puede iniciar sesión) y
      restablecer contraseña. El administrador no puede desactivarse ni quitarse su rol.
- [x] Cambio de la propia contraseña: `PUT /auth/password`.
- [x] Proveedores: CRUD en `/suppliers`.
- [x] Clientes: búsqueda paginada por cédula/RUC o nombre, edición, desactivación y
      `GET /clients/by-identification/{id}`.
- [x] Una misma persona puede ser cliente, proveedor y empleado sin duplicarse.
- [x] Productos: CRUD paginado con filtro por categoría, búsqueda por código de barras
      (`GET /products/barcode/{code}`) y precio final con IVA calculado.
- [x] Stock por sucursal (`GET /stock`): incluye productos sin movimientos (stock 0) y
      marca los que están en el mínimo o por debajo (`lowOnly=true` para filtrarlos).
- [x] Movimientos de entrada y salida (`POST /inventory-movements`): bloquean la fila de
      stock, no permiten quedar en negativo, guardan el saldo y el usuario que lo hizo.
- [x] Kardex por sucursal y producto (`GET /inventory-movements`).
- [x] Migración `V2`: movimientos ligados al usuario, cliente "Consumidor final"
      (9999999999999) y 12 bancos de Ecuador.
- [x] Reglas de negocio con respuesta 422 y mensaje claro (por ejemplo, "Stock insuficiente").
- [x] 17 pruebas automáticas (6 nuevas de integración para la fase 1).

### Frontend

- [x] Empresa y sucursales (administrador).
- [x] Empleados: listado, alta y edición en diálogo, restablecer contraseña y desactivar.
- [x] Clientes: búsqueda paginada, alta y edición (Consumidor final protegido).
- [x] Proveedores: listado con filtro, alta y edición. Alerta con los datos que faltan
      (RUC, contacto, teléfono) en los proveedores creados desde la importación de productos.
- [x] Productos: búsqueda, filtro por categoría, formulario con precio final calculado
      e IVA por defecto de la empresa.
- [x] Inventario: selector de sucursal, stock con alertas de mínimo, entradas y salidas
      con motivo, y kardex.
- [x] "Cambiar contraseña" en el menú del usuario.
- [x] Campos de persona reutilizables para clientes, proveedores y empleados.

### Pendiente para cerrar el punto de control

- [ ] Cargar la empresa, las sucursales, los productos y el stock inicial de una tienda real
      (los productos y el stock ya se pueden subir desde Excel o CSV, ver fase 2).
- [ ] Probar las pantallas en el navegador con usuarios de cada rol (las pruebas automáticas
      y de API pasan, pero no se ha recorrido la interfaz con clics).

**Punto de control:** catálogo y stock de una sucursal real cargados en el sistema.

## Fase 2: Venta (MVP)

- [x] Carga masiva de productos desde Excel (.xlsx, .xls) o CSV (`POST /products/import`):
  - Plantilla descargable en Excel o CSV (`GET /products/import/template`).
  - Dos pasos: primero revisa el archivo sin guardar nada y muestra qué pasará con cada fila
    (nuevo, se actualiza o error con el motivo); luego guarda las filas válidas en una sola
    transacción.
  - Si el código de barras ya existe, actualiza el producto (las celdas vacías conservan el
    valor actual). Crea las categorías que falten. Acepta precio sin IVA o PVP con IVA.
  - Columna `stock_inicial` opcional: se registra como entrada en la sucursal elegida (se elige
    sola si hay una sola sucursal).
  - Si el proveedor no existe, se crea con RUC temporal (`PEND-...`) y queda pendiente completar
    sus datos en Proveedores.
  - CSV con `,` o `;`, en UTF-8 o en la codificación de Excel en Windows, aunque tenga líneas en
    blanco antes de la cabecera. Máximo 5 MB y 5000 filas.
  - 8 pruebas nuevas (25 en total).
- [x] Venta como una sola transacción (`POST /sales`): precios e IVA salen del catálogo,
      descuenta stock con su movimiento en el kardex ("Venta #N"), guarda los pagos y, si es a
      crédito, la deuda del cliente. Si algo falla (por ejemplo, stock insuficiente) no se guarda nada.
- [x] Migración `V3`: la venta queda a nombre del usuario (como los movimientos) y guarda el
      efectivo recibido para calcular el cambio.
- [x] Pantalla de venta rápida (`/vender`): lector de código de barras, búsqueda por nombre,
      "3*codigo" para varias unidades, cliente por cédula/RUC o alta rápida, y atajos
      F2 (producto), F4 (cliente) y F12 (cobrar). La venta en curso sobrevive a una recarga.
- [x] Cobro: efectivo con billetes sugeridos y cambio, pagos mixtos (efectivo, tarjeta,
      transferencia y QR) y venta a crédito con abono inicial, plazo y cupo del cliente.
- [x] Listado de ventas por sucursal y fechas (`/ventas`) con el detalle de cada venta.
- [x] Un vendedor solo vende en su sucursal; el bodeguero no vende. 1 prueba de integración
      nueva que recorre todo el flujo (26 en total).
- [x] Anular una venta (`POST /sales/{id}/void`, con motivo): el stock vuelve con una entrada en el
      kardex y la deuda (si fue a crédito y no tiene abonos) se anula.
  - Con la caja de la venta abierta, la venta deja de contar en esa caja. El vendedor solo anula
    sus propias ventas y solo con su caja abierta.
  - Con la caja ya cerrada, solo el administrador anula, y el efectivo se devuelve como retiro de
    su caja abierta (la caja cerrada no cambia: ese efectivo ya se contó).
  - La venta anulada se ve tachada en el listado; el ticket reimpreso dice "ANULADA".
- [x] Abonos de clientes (`/client-debts`, pantalla `/cobros`): cuentas por cobrar con búsqueda,
      vencidas marcadas, detalle con abonos y comprobante impreso. El abono se cobra con la caja
      abierta y el efectivo entra en el arqueo. Al saldar, la deuda pasa a pagada y libera el cupo.
- [x] Cuentas bancarias de la empresa (`/bank-accounts`, sección en Empresa y sucursales). Al cobrar
      una venta o un abono con transferencia se elige la cuenta de destino (con una sola, queda
      elegida); sale en el detalle y en el ticket.
- [x] Caja por turno (`/cash-sessions`, pantalla `/caja`, migración `V4`):
  - Cada vendedor abre su propia caja en su sucursal con un fondo inicial; solo una abierta por usuario.
  - Sin caja abierta no se vende, y se vende en la sucursal de la caja. Cada venta queda ligada a su caja.
  - Ingresos y retiros de efectivo con motivo (no se retira más de lo que hay).
  - Cierre con arqueo: esperado = fondo + ventas en efectivo + ingresos − retiros; el vendedor ve el
    esperado, ingresa lo contado y se guarda la diferencia (sobrante o faltante) con observaciones.
  - Resumen por forma de pago (efectivo, tarjeta, transferencia, QR y crédito).
  - Historial: el administrador ve todas las cajas y puede cerrar la de otro usuario; el vendedor, las suyas.
  - 1 prueba de integración nueva (29 en total).
- [x] Imprimir el cierre de caja (o un corte parcial con la caja abierta) en la impresora térmica,
      con firma del cajero. Se reimprime desde el historial.
- [x] Migración `V6` y 1 prueba de integración nueva que recorre anulación, abonos y cuentas (31 en total).
- [x] Ticket para impresora térmica de 58 u 80 mm, con el diálogo de impresión del navegador
      (sirve con cualquier impresora instalada en el sistema):
  - Encabezado con empresa, RUC, sucursal y teléfonos; productos, subtotales, IVA, pagos,
    cambio y crédito. Lleva "Documento sin validez tributaria" hasta tener la facturación del SRI.
  - Se imprime al confirmar la venta (automático o con la tecla P) y se reimprime desde el
    detalle de la venta, marcado como "REIMPRESION".
  - Configuración por equipo (botón de impresora en `/vender`): ancho del papel, impresión
    automática, mensaje al pie e impresión de prueba.
  - Para imprimir sin diálogo: impresora térmica como predeterminada y Chrome abierto con
    `--kiosk-printing`.

**Punto de control:** primera venta real en una tienda.

## Fase 3: Completar

- [ ] Facturación electrónica SRI: XML, firma, envío y RIDE en PDF. Requiere RUC activo,
      firma electrónica (.p12) y habilitación en el ambiente de pruebas del SRI.
- [x] Compras a proveedor con ingreso de mercadería (`/purchases`, pantallas `/compras` y `/compras/nueva`,
      migración `V8`):
  - La factura del proveedor (número opcional, fecha, sucursal) ingresa el stock en una sola transacción,
    con su movimiento en el kardex ("Compra #N - Factura X"). La misma factura del mismo proveedor no se
    registra dos veces.
  - El precio de compra de cada producto pasa a ser el de la última factura; se guarda el costo anterior y
    la pantalla avisa si el margen sobre el precio de venta queda bajo 15 %. Si el producto no tenía
    proveedor habitual, queda este.
  - Contado o crédito. Al contado se elige la forma de pago y, en efectivo, si sale de la caja abierta (se
    registra como retiro y el arqueo cuadra). A crédito vence según los días de crédito del proveedor (30
    si no tiene) y queda en cuentas por pagar.
  - Cuentas por pagar: total pendiente y vencido, filtro "Solo por pagar" y pagos parciales con detalle.
  - Administrador y bodeguero registran compras (el bodeguero solo en su sucursal); solo el administrador
    registra los pagos. El vendedor no ve compras.
  - La compra en curso sobrevive a una recarga. 1 prueba de integración nueva (33 en total).
  - Pendiente: anular una compra registrada por error (hoy se corrige con una salida manual de inventario).
- [ ] Reportes: ventas por día, producto y vendedor; stock bajo; cuentas por cobrar.
- [x] Dashboard con datos reales en la pantalla de inicio, uno por rol (adelantado el 17 de diciembre):
  - Administrador: ventas de hoy y del mes contra el periodo anterior, clientes, cuentas por cobrar,
    ventas de 14 días (cobrado y a crédito), formas de pago, ticket promedio, últimas ventas,
    productos más vendidos, ventas por vendedor, cajas abiertas y aviso de stock bajo. Filtro por sucursal.
  - Vendedor: sus ventas de hoy, de la semana y del mes, su caja, lo cobrado hoy por forma de pago,
    sus ventas a crédito pendientes, sus últimas ventas y lo que más vende.
  - Bodega: productos activos, stock bajo, agotados, por vencer (30 días), entradas y salidas de
    14 días, stock por categoría, productos para reponer, próximos a vencer, últimos movimientos y
    proveedores por completar.
  - El administrador puede ver los tres tableros; quien tiene varios roles cambia entre los suyos.
  - Endpoints `GET /dashboard/admin`, `/dashboard/seller` y `/dashboard/warehouse`; gráficos con
    ApexCharts (los de la plantilla). 1 prueba de integración nueva (32 en total).
- [x] Control de fechas de vencimiento opcional por empresa (migración `V7`, interruptor en
      Empresa y sucursales). Desactivado, el producto no pide la fecha y el inicio de bodega no
      muestra los productos por vencer; las fechas guardadas se conservan.
- [x] Menú lateral y barra superior: un solo corte de 1024 px (debajo, el menú flota y se abre con
      la hamburguesa; desde ahí queda fijo y vuelve a aparecer al agrandar la ventana). La barra
      superior quedó pegada arriba, con el título de la pantalla.
- [ ] Imágenes Docker de backend y frontend para desplegar.
