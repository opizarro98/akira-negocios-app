-- Fase 2: ventas.
-- 1) La venta se registra a nombre del usuario que la hace, igual que los movimientos de
--    inventario (antes exigia un empleado, y el administrador inicial no tiene uno).
-- 2) Se guarda el efectivo que entrego el cliente, para mostrar el cambio en el ticket.

alter table sale drop column employee_id;
alter table sale add column user_id bigint not null references users;
alter table sale add column cash_received numeric(12,2);
comment on column sale.user_id is 'Usuario que registro la venta';
comment on column sale.cash_received is 'Efectivo entregado por el cliente; el cambio es este valor menos el pago en efectivo';
create index idx_sale_user_id on sale (user_id);
create index idx_sale_branch_date on sale (branch_id, date);
