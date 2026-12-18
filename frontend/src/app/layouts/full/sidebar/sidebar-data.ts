import { NavItem } from './nav-item/nav-item';

/**
 * Menu lateral. Los roles deben coincidir con los permisos del backend;
 * el backend sigue siendo quien decide (el menu solo oculta opciones).
 */
export const navItems: NavItem[] = [
  { navCap: 'Inicio' },
  { displayName: 'Inicio', iconName: 'home', route: '/inicio' },

  { navCap: 'Ventas', roles: ['ADMINISTRADOR', 'VENDEDOR'] },
  { displayName: 'Vender', iconName: 'shopping-cart', route: '/vender', roles: ['ADMINISTRADOR', 'VENDEDOR'] },
  { displayName: 'Caja', iconName: 'cash', route: '/caja', roles: ['ADMINISTRADOR', 'VENDEDOR'] },
  { displayName: 'Cuentas por cobrar', iconName: 'credit-card', route: '/cobros', roles: ['ADMINISTRADOR', 'VENDEDOR'] },
  { displayName: 'Ventas', iconName: 'receipt', route: '/ventas', roles: ['ADMINISTRADOR', 'VENDEDOR'] },

  { navCap: 'Catalogo' },
  { displayName: 'Productos', iconName: 'package', route: '/productos' },
  { displayName: 'Categorias', iconName: 'category', route: '/categorias' },
  { displayName: 'Inventario', iconName: 'building-warehouse', route: '/inventario' },
  { displayName: 'Compras', iconName: 'truck-delivery', route: '/compras', roles: ['ADMINISTRADOR', 'BODEGUERO'] },

  { navCap: 'Contactos' },
  { displayName: 'Clientes', iconName: 'user', route: '/clientes' },
  { displayName: 'Proveedores', iconName: 'truck', route: '/proveedores' },

  { navCap: 'Administracion', roles: ['ADMINISTRADOR'] },
  { displayName: 'Empleados', iconName: 'users', route: '/empleados', roles: ['ADMINISTRADOR'] },
  { displayName: 'Empresa y sucursales', iconName: 'building-store', route: '/empresa', roles: ['ADMINISTRADOR'] },
];
