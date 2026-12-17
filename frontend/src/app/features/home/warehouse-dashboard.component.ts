import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { TablerIconsModule } from 'angular-tabler-icons';
import { ChartComponent } from 'ng-apexcharts';
import { MaterialModule } from 'src/app/material.module';
import { errorMessage } from 'src/app/core/api/api-error';
import { NotificationService } from 'src/app/services/notification.service';
import { Branch, CompanyService } from '../company/company.service';
import { KpiCardComponent } from './kpi-card.component';
import { CHART_COLORS, dailyBars, donut, shortDay } from './dashboard-charts';
import { DashboardService, LabelAmount, StockAlert, WarehouseDashboard } from './dashboard.service';

/** Misma clave que la pantalla de inventario: ambas recuerdan la sucursal elegida. */
const BRANCH_KEY = 'akira_branch';
/** La dona muestra las categorias con mas unidades; el resto se agrupa en "Otras". */
const MAX_CATEGORIES = 4;

/** Tablero de bodega: alertas de stock, entradas y salidas, vencimientos y ultimos movimientos. */
@Component({
  selector: 'app-warehouse-dashboard',
  imports: [MaterialModule, TablerIconsModule, RouterLink, DatePipe, ChartComponent, KpiCardComponent],
  templateUrl: './warehouse-dashboard.component.html',
})
export class WarehouseDashboardComponent implements OnInit {
  private readonly service = inject(DashboardService);
  private readonly companyService = inject(CompanyService);
  private readonly notify = inject(NotificationService);

  readonly colors = CHART_COLORS;
  readonly units = (v: number) => Math.round(v).toLocaleString('es-EC') + ' u.';

  readonly branches = signal<Branch[]>([]);
  readonly branchId = signal<number | null>(null);
  readonly data = signal<WarehouseDashboard | null>(null);
  readonly loading = signal(false);

  readonly movementsChart = computed(() => {
    const days = this.data()?.last14Days ?? [];
    return dailyBars(days.map((d) => shortDay(d.day)), [
      { name: 'Entradas', data: days.map((d) => d.entries) },
      { name: 'Salidas', data: days.map((d) => d.exits) },
    ], { formatter: this.units, height: 300 });
  });

  readonly categories = computed<LabelAmount[]>(() => {
    const rows = (this.data()?.stockByCategory ?? []).filter((r) => r.amount > 0);
    if (rows.length <= MAX_CATEGORIES + 1) {
      return rows;
    }
    const rest = rows.slice(MAX_CATEGORIES);
    return [
      ...rows.slice(0, MAX_CATEGORIES),
      { label: 'Otras', amount: rest.reduce((a, r) => a + r.amount, 0), count: rest.reduce((a, r) => a + r.count, 0) },
    ];
  });

  readonly categoryChart = computed(() => {
    const rows = this.categories();
    return donut(rows.map((r) => r.label), rows.map((r) => r.amount), 'Unidades', this.units);
  });

  ngOnInit(): void {
    this.companyService.branches().subscribe({
      next: (branches) => this.branches.set(branches),
      error: () => this.branches.set([]),
    });
    const saved = Number(localStorage.getItem(BRANCH_KEY));
    this.branchId.set(saved || null);
    this.load();
  }

  selectBranch(id: number): void {
    localStorage.setItem(BRANCH_KEY, String(id));
    this.branchId.set(id);
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.service.warehouse(this.branchId()).subscribe({
      next: (data) => {
        this.data.set(data);
        this.branchId.set(data.branchId);
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        // Una sucursal guardada que ya no existe o esta inactiva: se vuelve a la sucursal por defecto.
        if (this.branchId() != null && !this.data()) {
          localStorage.removeItem(BRANCH_KEY);
          this.branchId.set(null);
          this.load();
          return;
        }
        this.notify.error(errorMessage(err, 'No se pudo cargar el tablero'));
      },
    });
  }

  /** Cuanto del minimo cubre el stock, de 0 a 100. */
  coverage(item: StockAlert): number {
    return item.minimum > 0 ? Math.max(0, Math.min(100, Math.round((item.stock / item.minimum) * 100))) : 0;
  }

  daysLeft(iso: string): number {
    const [y, m, d] = iso.split('-').map(Number);
    const today = new Date();
    today.setHours(0, 0, 0, 0);
    return Math.round((new Date(y, m - 1, d).getTime() - today.getTime()) / 86_400_000);
  }
}
