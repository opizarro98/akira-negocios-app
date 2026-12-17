-- Control de fechas de vencimiento opcional por empresa. Activo por defecto para no ocultar
-- las fechas que ya estan cargadas; una tienda que no maneja perecibles lo desactiva.
alter table company add column track_expiration boolean not null default true;

comment on column company.track_expiration is 'Si la tienda controla fechas de vencimiento de los productos';
