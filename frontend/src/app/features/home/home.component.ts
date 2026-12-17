import { Component, computed, inject, signal } from '@angular/core';
import { RouterModule } from '@angular/router';
import { TablerIconsModule } from 'angular-tabler-icons';
import { MaterialModule } from 'src/app/material.module';
import { AuthService } from 'src/app/core/auth/auth.service';
import { ROLE_LABELS, Role } from 'src/app/core/auth/auth.models';
import { AdminDashboardComponent } from './admin-dashboard.component';
import { SellerDashboardComponent } from './seller-dashboard.component';
import { WarehouseDashboardComponent } from './warehouse-dashboard.component';

type DashboardView = 'admin' | 'seller' | 'warehouse';

interface ViewOption {
  value: DashboardView;
  label: string;
  icon: string;
}

interface QuickLink {
  label: string;
  icon: string;
  route: string;
}

/** Ultimo tablero elegido, para quien tiene mas de un rol. */
const VIEW_KEY = 'akira_dashboard_view';

/**
 * Inicio: saludo con accesos rapidos y el tablero del rol. Quien tiene varios roles (o el
 * administrador, que puede ver todos) cambia de tablero con el selector.
 */
@Component({
  selector: 'app-home',
  imports: [MaterialModule, RouterModule, TablerIconsModule, AdminDashboardComponent, SellerDashboardComponent,
    WarehouseDashboardComponent],
  template: `
    @if (session(); as s) {
    <mat-card class="cardWithShadow dash-card dash-hero">
      <mat-card-content>
        <div class="d-flex align-items-center flex-wrap gap-16">
          <span class="dash-hero-icon rounded-circle d-flex align-items-center justify-content-center f-s-24 f-w-600">
            {{ initials() }}
          </span>
          <div class="flex-1-auto">
            <h4 class="f-s-21 f-w-600 m-0">{{ greeting() }}, {{ firstName() }}</h4>
            <p class="f-s-14 text-muted m-t-4 m-b-0">
              {{ today }} · {{ rolesText() }}
              @if (s.branchName) { · Sucursal {{ s.branchName }} }
            </p>
          </div>
          <div class="d-flex gap-8 flex-wrap">
            @for (q of quickLinks(); track q.route; let first = $first) {
              @if (first) {
                <a mat-flat-button color="primary" [routerLink]="q.route">
                  <span class="d-flex align-items-center gap-6"><i-tabler [name]="q.icon" class="icon-18 d-flex"></i-tabler>{{ q.label }}</span>
                </a>
              } @else {
                <a mat-stroked-button [routerLink]="q.route" class="bg-white">
                  <span class="d-flex align-items-center gap-6"><i-tabler [name]="q.icon" class="icon-18 d-flex"></i-tabler>{{ q.label }}</span>
                </a>
              }
            }
          </div>
        </div>
      </mat-card-content>
    </mat-card>

    @if (views().length > 1) {
      <mat-button-toggle-group class="m-b-24" [value]="view()" (change)="selectView($event.value)" aria-label="Tablero">
        @for (v of views(); track v.value) {
          <mat-button-toggle [value]="v.value">
            <span class="d-flex align-items-center gap-6">
              <i-tabler [name]="v.icon" class="icon-18 d-flex"></i-tabler> {{ v.label }}
            </span>
          </mat-button-toggle>
        }
      </mat-button-toggle-group>
    }

    @switch (view()) {
      @case ('admin') { <app-admin-dashboard /> }
      @case ('seller') { <app-seller-dashboard /> }
      @case ('warehouse') { <app-warehouse-dashboard /> }
    }
    }
  `,
})
export class HomeComponent {
  private readonly auth = inject(AuthService);
  readonly session = this.auth.session;

  readonly today = new Date().toLocaleDateString('es-EC', { weekday: 'long', day: 'numeric', month: 'long' });

  private readonly roles = computed<Role[]>(() => this.session()?.roles ?? []);
  private readonly isAdmin = computed(() => this.roles().includes('ADMINISTRADOR'));

  /** El administrador puede ver los tres tableros; los demas, los de sus roles. */
  readonly views = computed<ViewOption[]>(() => {
    const roles = this.roles();
    const admin = this.isAdmin();
    const options: ViewOption[] = [];
    if (admin) {
      options.push({ value: 'admin', label: 'General', icon: 'layout-dashboard' });
    }
    if (admin || roles.includes('VENDEDOR')) {
      options.push({ value: 'seller', label: 'Mis ventas', icon: 'shopping-cart' });
    }
    if (admin || roles.includes('BODEGUERO')) {
      options.push({ value: 'warehouse', label: 'Bodega', icon: 'building-warehouse' });
    }
    return options;
  });

  private readonly chosen = signal<DashboardView | null>(localStorage.getItem(VIEW_KEY) as DashboardView | null);

  /** El elegido si sigue disponible; si no, el primero (el del rol mas alto). */
  readonly view = computed<DashboardView | null>(() => {
    const options = this.views();
    const chosen = this.chosen();
    return options.find((o) => o.value === chosen)?.value ?? options[0]?.value ?? null;
  });

  readonly quickLinks = computed<QuickLink[]>(() => {
    const roles = this.roles();
    const links: QuickLink[] = [];
    if (this.isAdmin() || roles.includes('VENDEDOR')) {
      links.push({ label: 'Vender', icon: 'shopping-cart', route: '/vender' });
      links.push({ label: 'Caja', icon: 'cash', route: '/caja' });
    }
    if (roles.includes('BODEGUERO') || this.isAdmin()) {
      links.push({ label: 'Inventario', icon: 'building-warehouse', route: '/inventario' });
    }
    if (!links.length) {
      links.push({ label: 'Productos', icon: 'package', route: '/productos' });
    }
    return links;
  });

  readonly firstName = computed(() => (this.session()?.fullName ?? '').split(' ')[0]);

  readonly initials = computed(() =>
    (this.session()?.fullName ?? '')
      .split(' ')
      .filter(Boolean)
      .slice(0, 2)
      .map((w) => w[0].toUpperCase())
      .join('')
  );

  greeting(): string {
    const hour = new Date().getHours();
    return hour < 12 ? 'Buenos dias' : hour < 19 ? 'Buenas tardes' : 'Buenas noches';
  }

  rolesText(): string {
    return this.roles().map((role) => ROLE_LABELS[role]).join(', ');
  }

  selectView(view: DashboardView): void {
    localStorage.setItem(VIEW_KEY, view);
    this.chosen.set(view);
  }
}
