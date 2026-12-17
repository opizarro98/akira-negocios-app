import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { TablerIconsModule } from 'angular-tabler-icons';
import { ChartComponent } from 'ng-apexcharts';
import { MaterialModule } from 'src/app/material.module';
import { errorMessage } from 'src/app/core/api/api-error';
import { NotificationService } from 'src/app/services/notification.service';
import { CashService, CashSession } from '../cash/cash.service';
import { KpiCardComponent } from './kpi-card.component';
import { RecentSalesComponent } from './recent-sales.component';
import { TopProductsComponent } from './top-products.component';
import { CHART_COLORS, dailyBars, donut, money, shortDay, weekday } from './dashboard-charts';
import { DashboardService, SellerDashboard, paymentLabel, percentChange } from './dashboard.service';

/** Tablero del vendedor: sus ventas, su caja y lo que le deben de sus ventas a credito. */
@Component({
  selector: 'app-seller-dashboard',
  imports: [MaterialModule, TablerIconsModule, RouterLink, DatePipe, ChartComponent, KpiCardComponent,
    RecentSalesComponent, TopProductsComponent],
  templateUrl: './seller-dashboard.component.html',
})
export class SellerDashboardComponent implements OnInit {
  private readonly service = inject(DashboardService);
  private readonly cashService = inject(CashService);
  private readonly notify = inject(NotificationService);

  readonly money = money;
  readonly paymentLabel = paymentLabel;
  readonly colors = CHART_COLORS;

  readonly data = signal<SellerDashboard | null>(null);
  readonly cash = signal<CashSession | null>(null);
  readonly loading = signal(false);

  readonly todayDelta = computed(() => {
    const d = this.data();
    return d ? percentChange(d.today.total, d.yesterday.total) : null;
  });
  readonly monthDelta = computed(() => {
    const d = this.data();
    return d ? percentChange(d.month.total, d.previousMonth.total) : null;
  });
  readonly averageTicket = computed(() => {
    const t = this.data()?.today;
    return t && t.count ? t.total / t.count : 0;
  });

  readonly weekChart = computed(() => {
    const days = this.data()?.last7Days ?? [];
    return dailyBars(days.map((d) => `${weekday(d.day)} ${shortDay(d.day)}`), [
      { name: 'Mis ventas', data: days.map((d) => d.total) },
    ], { height: 300 });
  });

  readonly paymentsChart = computed(() => {
    const rows = this.data()?.todayPayments ?? [];
    return donut(rows.map((r) => paymentLabel(r.label)), rows.map((r) => r.amount), 'Hoy');
  });

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    forkJoin({ data: this.service.seller(), cash: this.cashService.current() }).subscribe({
      next: ({ data, cash }) => {
        this.data.set(data);
        this.cash.set(cash);
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        this.notify.error(errorMessage(err, 'No se pudo cargar el tablero'));
      },
    });
  }
}
