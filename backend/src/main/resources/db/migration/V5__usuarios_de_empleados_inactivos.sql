-- Corrige datos: un empleado creado con estado INACTIVO quedaba con su usuario activo y
-- podia iniciar sesion. El usuario de un empleado inactivo queda desactivado, y la marca
-- active del empleado coincide con su estado.

update users u
set active = false
from employee e
where e.person_id = u.person_id
  and e.status = 'INACTIVO'
  and u.active;

update employee
set active = (status = 'ACTIVO')
where active <> (status = 'ACTIVO');
