import { NavItem } from './nav-item/nav-item';

/**
 * Menu lateral. Se agregan modulos aqui a medida que existen sus pantallas
 * (Venta, Productos, Inventario, Clientes, Proveedores, Caja, Reportes).
 */
export const navItems: NavItem[] = [
  { navCap: 'Inicio' },
  { displayName: 'Inicio', iconName: 'home', route: '/inicio' },

  { navCap: 'Catalogo' },
  { displayName: 'Categorias', iconName: 'category', route: '/categorias' },

  { navCap: 'Administracion', roles: ['ADMINISTRADOR'] },
  { displayName: 'Empleados', iconName: 'users', route: '/empleados', roles: ['ADMINISTRADOR'] },
];
