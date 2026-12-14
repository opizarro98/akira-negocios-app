-- Fase 1.
-- 1) Los movimientos de inventario se registran a nombre del usuario que los hace
--    (antes exigian un empleado, y el administrador inicial no tiene uno).
-- 2) Cada movimiento guarda el stock resultante, para auditar el kardex.
-- 3) Datos semilla: cliente "Consumidor final" y bancos de Ecuador.

alter table inventory_movement drop column employee_id;
alter table inventory_movement add column user_id bigint not null references users;
alter table inventory_movement add column stock_after integer not null;
comment on column inventory_movement.user_id is 'Usuario que registro el movimiento';
comment on column inventory_movement.stock_after is 'Stock de la sucursal despues del movimiento';
create index idx_inventory_movement_user_id on inventory_movement (user_id);
create index idx_inventory_movement_date on inventory_movement (date);

insert into person (identification, first_name, last_name, type, active, created_at, created_by)
values ('9999999999999', 'CONSUMIDOR', 'FINAL', 'CLIENTE', true, now(), 'SYSTEM');

insert into client (person_id, active, created_at, created_by)
select person_id, true, now(), 'SYSTEM' from person where identification = '9999999999999';

insert into bank (name, active, created_at, created_by) values
    ('Banco Pichincha', true, now(), 'SYSTEM'),
    ('Banco Guayaquil', true, now(), 'SYSTEM'),
    ('Banco del Pacifico', true, now(), 'SYSTEM'),
    ('Produbanco', true, now(), 'SYSTEM'),
    ('Banco Bolivariano', true, now(), 'SYSTEM'),
    ('Banco Internacional', true, now(), 'SYSTEM'),
    ('Banco del Austro', true, now(), 'SYSTEM'),
    ('Banco de Machala', true, now(), 'SYSTEM'),
    ('Banco General Ruminahui', true, now(), 'SYSTEM'),
    ('Banco Solidario', true, now(), 'SYSTEM'),
    ('Banco de Loja', true, now(), 'SYSTEM'),
    ('Cooperativa JEP', true, now(), 'SYSTEM');
