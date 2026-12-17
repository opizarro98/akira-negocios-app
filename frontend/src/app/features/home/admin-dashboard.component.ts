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
import { RecentSalesComponent } from './recent-sales.component';
import { TopProductsComponent } from './top-products.component';
import { CHART_COLORS, dailyBars, donut, money, rankingBars, shortDay, sparkArea } from './dashboard-charts';
import { AdminDashboard, DashboardService, paymentLabel, percentChange } from './dashboard.service';

/** Tablero del administrador: ventas, clientes, cobros, cajas abiertas y stock bajo. */
@Component({
  selector: 'app-admin-dashboard',
  imports: [MaterialModule, TablerIconsModule, RouterLink, DatePipe, ChartComponent, KpiCardComponent,
    RecentSalesComponent, TopProductsComponent],
  templateUrl: './admin-dashboard.component.html',
})
export class AdminDashboardComponent implements OnInit {
  private readonly service = inject(DashboardService);
  private readonly companyService = inject(CompanyService);
  private readonly notify = inject(NotificationService);

  readonly money = money;
  readonly paymentLabel = paymentLabel;
  readonly colors = CHART_COLORS;

  readonly branches = signal<Branch[]>([]);
  readonly branchId = signal<number | null>(null);
  readonly data = signal<AdminDashboard | null>(null);
  readonly loading = signal(false);

  readonly todayDelta = computed(() => this.delta((d) => [d.today.total, d.yesterday.total]));
  readonly monthDelta = computed(() => this.delta((d) => [d.month.total, d.previousMonth.total]));
  readonly averageTicket = computed(() => {
    const t = this.data()?.today;
    return t && t.count ? t.total / t.count : 0;
  });

  readonly salesChart = computed(() => {
    const days = this.data()?.last14Days ?? [];
    return dailyBars(days.map((d) => shortDay(d.day)), [
      { name: 'Cobrado', data: days.map((d) => round(d.total - d.credit)) },
      { name: 'A credito', data: days.map((d) => d.credit) },
    ], { stacked: true, height: 460 });
  });

  readonly paymentsChart = computed(() => {
    const rows = this.data()?.paymentMethods ?? [];
    return donut(rows.map((r) => paymentLabel(r.label)), rows.map((r) => r.amount), 'Este mes');
  });

  readonly monthChart = computed(() => {
    const days = this.data()?.monthDays ?? [];
    return sparkArea(days.map((d) => shortDay(d.day)), days.map((d) => d.total));
  });

  readonly sellersChart = computed(() => {
    const rows = this.data()?.sellers ?? [];
    return rankingBars(rows.map((r) => r.label), rows.map((r) => r.amount));
  });

  ngOnInit(): void {
    this.companyService.branches().subscribe({
      next: (branches) => this.branches.set(branches),
      error: () => this.branches.set([]),
    });
    this.load();
  }

  selectBranch(id: number | null): void {
    this.branchId.set(id);
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.service.admin(this.branchId()).subscribe({
      next: (data) => {
        this.data.set(data);
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        this.notify.error(errorMessage(err, 'No se pudo cargar el tablero'));
      },
    });
  }

  private delta(pick: (d: AdminDashboard) => [number, number]): number | null {
    const d = this.data();
    return d ? percentChange(...pick(d)) : null;
  }
}

function round(value: number): number {
  return Math.round(value * 100) / 100;
}
