import { Routes } from '@angular/router';
import { BlankComponent } from './layouts/blank/blank.component';
import { FullComponent } from './layouts/full/full.component';
import { authGuard, guestGuard, roleGuard } from './core/auth/auth.guard';

export const routes: Routes = [
  {
    path: '',
    component: FullComponent,
    canActivate: [authGuard],
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'inicio' },
      {
        path: 'inicio',
        title: 'Inicio',
        loadComponent: () => import('./features/home/home.component').then((m) => m.HomeComponent),
      },
      {
        path: 'vender',
        title: 'Vender',
        canActivate: [roleGuard],
        data: { roles: ['ADMINISTRADOR', 'VENDEDOR'] },
        loadComponent: () => import('./features/sales/pos.component').then((m) => m.PosComponent),
      },
      {
        path: 'caja',
        title: 'Caja',
        canActivate: [roleGuard],
        data: { roles: ['ADMINISTRADOR', 'VENDEDOR'] },
        loadComponent: () => import('./features/cash/cash.component').then((m) => m.CashComponent),
      },
      {
        path: 'cobros',
        title: 'Cuentas por cobrar',
        canActivate: [roleGuard],
        data: { roles: ['ADMINISTRADOR', 'VENDEDOR'] },
        loadComponent: () => import('./features/debts/debts.component').then((m) => m.DebtsComponent),
      },
      {
        path: 'ventas',
        title: 'Ventas',
        canActivate: [roleGuard],
        data: { roles: ['ADMINISTRADOR', 'VENDEDOR'] },
        loadComponent: () => import('./features/sales/sales.component').then((m) => m.SalesComponent),
      },
      {
        path: 'compras',
        title: 'Compras',
        canActivate: [roleGuard],
        data: { roles: ['ADMINISTRADOR', 'BODEGUERO'] },
        loadComponent: () => import('./features/purchases/purchases.component').then((m) => m.PurchasesComponent),
      },
      {
        path: 'compras/nueva',
        title: 'Nueva compra',
        canActivate: [roleGuard],
        data: { roles: ['ADMINISTRADOR', 'BODEGUERO'] },
        loadComponent: () => import('./features/purchases/purchase-form.component').then((m) => m.PurchaseFormComponent),
      },
      {
        path: 'productos',
        title: 'Productos',
        loadComponent: () => import('./features/products/products.component').then((m) => m.ProductsComponent),
      },
      {
        path: 'categorias',
        title: 'Categorias',
        loadComponent: () =>
          import('./features/categories/categories.component').then((m) => m.CategoriesComponent),
      },
      {
        path: 'inventario',
        title: 'Inventario',
        loadComponent: () =>
          import('./features/inventory/inventory.component').then((m) => m.InventoryComponent),
      },
      {
        path: 'clientes',
        title: 'Clientes',
        loadComponent: () => import('./features/clients/clients.component').then((m) => m.ClientsComponent),
      },
      {
        path: 'proveedores',
        title: 'Proveedores',
        loadComponent: () =>
          import('./features/suppliers/suppliers.component').then((m) => m.SuppliersComponent),
      },
      {
        path: 'empleados',
        title: 'Empleados',
        canActivate: [roleGuard],
        data: { roles: ['ADMINISTRADOR'] },
        loadComponent: () =>
          import('./features/employees/employees.component').then((m) => m.EmployeesComponent),
      },
      {
        path: 'empresa',
        title: 'Empresa y sucursales',
        canActivate: [roleGuard],
        data: { roles: ['ADMINISTRADOR'] },
        loadComponent: () => import('./features/company/company.component').then((m) => m.CompanyComponent),
      },
    ],
  },
  {
    path: 'authentication',
    component: BlankComponent,
    children: [
      {
        path: 'login',
        title: 'Iniciar sesion',
        canActivate: [guestGuard],
        loadComponent: () => import('./features/auth/login.component').then((m) => m.LoginComponent),
      },
    ],
  },
  { path: '**', redirectTo: '' },
];
