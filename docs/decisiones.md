# Decisiones técnicas

Registro corto de decisiones que afectan a todo el proyecto: qué se decidió y por qué.
Si una decisión cambia, se agrega una entrada nueva que la reemplaza; no se borra la anterior.

## 2026-12-12 · Monorepo en lugar de dos repositorios

Backend y frontend viven en `akira-negocios-app`, con el historial de ambos repositorios
anteriores. Un cambio que toca los dos lados se hace en un solo commit y un solo PR, y el CI
prueba ambos juntos. Se descartaron los submódulos de git porque cada cambio pedía commits
en tres repositorios.

## 2026-12-12 · Roles fijos en un enum

Los roles son `ADMINISTRADOR`, `VENDEDOR` y `BODEGUERO` (`RolUserEnum`). Los permisos se
escriben en el código (`@PreAuthorize`), así que no tiene sentido crear roles desde la
interfaz. Se eliminaron las tablas `role` y `employee_role`. El cargo del empleado
(cajero, bodeguero, etc.) es un texto libre aparte del rol.

## 2026-12-12 · Sin registro público de usuarios

En un punto de venta solo el personal inicia sesión. El primer administrador se crea al
arrancar con `ADMIN_USERNAME` / `ADMIN_PASSWORD`, y él registra a los demás empleados.
Los clientes no tienen usuario.

## 2026-12-12 · Flyway administra el esquema

Hibernate solo valida (`ddl-auto=validate`); todo cambio de esquema es una migración nueva.
Antes, `create-drop` borraba la base en cada reinicio. Las pruebas de integración fallan
si una entidad y las migraciones no coinciden.

## 2026-12-12 · La API solo expone DTOs

Las entidades JPA nunca se serializan. Cada módulo tiene `XxxRequest` (con validaciones) y
`XxxResponse`, convertidos con MapStruct. Así se evitan ciclos JSON, carga accidental de
relaciones y fuga de datos, como el hash de la contraseña.

## 2026-12-12 · Borrado lógico

Las entidades heredan el campo `active` de `Auditable`. "Eliminar" lo marca como inactivo,
para no romper el historial de ventas y movimientos.

## 2026-12-12 · Venta sin cliente = consumidor final

`sale.client_id` es opcional: una venta sin cliente corresponde a consumidor final. Cuando
llegue la facturación SRI se evaluará crear un cliente fijo "Consumidor final"
(9999999999999).

*Actualización (fase 1):* el cliente "Consumidor final" ya existe, creado por la migración
`V2`. No se puede editar ni desactivar.

## 2026-12-12 · Montos con BigDecimal y precios sin IVA

Todos los montos son `BigDecimal` con 2 decimales (`numeric(12,2)`). Los precios del
producto se guardan sin IVA, y cada línea de venta guarda su tarifa y su valor de IVA,
porque el SRI exige el desglose por tarifa (0% y 15%).

## 2026-12-12 · Frontend llama a /api con proxy en desarrollo

El frontend usa la URL relativa `/api`. En desarrollo, `proxy.conf.js` la redirige al backend
(configurable con `API_TARGET`), sin CORS. En producción, frontend y backend se sirven bajo
el mismo dominio.

## 2026-12-12 · Una persona, varios papeles

`person` es única por identificación. Al registrar un cliente, proveedor o empleado con una
cédula o RUC que ya existe, se reutiliza esa persona y se actualizan sus datos, en lugar de
fallar o duplicarla. Lo que no se permite es duplicar el papel (dos clientes con la misma
persona devuelven 409). La identificación no se puede cambiar después.

## 2026-12-12 · Movimientos de inventario ligados al usuario

`inventory_movement` guarda el usuario que lo registró (no el empleado, porque el
administrador inicial no tiene ficha de empleado) y el saldo después del movimiento
(`stock_after`), para tener un kardex sin recalcular. La fila de `branch_product` se bloquea
(`PESSIMISTIC_WRITE`) durante el movimiento para que dos operaciones simultáneas no
descuadren el stock. La venta de la fase 2 usará este mismo servicio.

## 2026-12-12 · 422 para reglas de negocio

Los datos mal formados devuelven 400. Una petición válida que rompe una regla del negocio
(stock insuficiente, contraseña actual incorrecta, desactivarse a uno mismo) devuelve 422
con un mensaje para mostrar al usuario (`BusinessException`).

## 2026-12-12 · Formato de paginación

Los listados que pueden crecer (clientes, productos, stock, movimientos) usan `page` (desde
0) y `size` (máximo 100) y devuelven
`{ content, page, size, totalElements, totalPages }`. Los catálogos pequeños (categorías,
sucursales, proveedores, empleados) devuelven la lista completa.

## 2026-12-18 · Compras: último costo y pagos ligados a la compra

El precio de compra del producto es el de la última factura (no un promedio ponderado): es lo que el
dueño compara con la factura y es fácil de explicar. Cada línea guarda el costo anterior para ver los
cambios. Las cuentas por pagar viven en la misma compra (`pending_amount`, `due_date`, estado
`PAGADA`/`PENDIENTE`) y cada pago es un `supplier_payment` ligado a ella, en lugar de una tabla de
deudas aparte como la de clientes. Pagar en efectivo desde la caja es opcional: si se marca, se
registra un retiro en la caja abierta de quien paga; si no, se entiende que se pagó con dinero de otro
lado (banco o dueño) y la caja no cambia.
