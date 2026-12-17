import { Component, computed, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { MatDialog } from '@angular/material/dialog';
import { RouterLink } from '@angular/router';
import { PageEvent } from '@angular/material/paginator';
import { MaterialModule } from 'src/app/material.module';
import { AuthService } from 'src/app/core/auth/auth.service';
import { errorMessage } from 'src/app/core/api/api-error';
import { NotificationService } from 'src/app/services/notification.service';
import { toIsoDate } from 'src/app/shared/forms';
import { Branch, CompanyService } from '../company/company.service';
import { SaleDetailDialogComponent } from './sale-detail-dialog.component';
import { SaleService, SaleSummary } from './sale.service';

const BRANCH_KEY = 'akira_branch';

/** Ventas de una sucursal por rango de fechas (por defecto, hoy). */
@Component({
  selector: 'app-sales',
  imports: [MaterialModule, RouterLink, DatePipe, DecimalPipe],
  templateUrl: './sales.component.html',
})
export class SalesComponent {
  private readonly service = inject(SaleService);
  private readonly dialog = inject(MatDialog);
  private readonly notify = inject(NotificationService);
  private readonly auth = inject(AuthService);

  readonly columns = ['saleId', 'date', 'client', 'user', 'status', 'total'];
  readonly fixedBranch = this.auth.session()?.branchId != null && !this.auth.hasAnyRole(['ADMINISTRADOR']);
  readonly branches = signal<Branch[]>([]);
  readonly branchId = signal<number | null>(
    this.fixedBranch ? this.auth.session()!.branchId : Number(localStorage.getItem(BRANCH_KEY)) || this.auth.session()?.branchId || null
  );
  readonly branchName = computed(
    () => this.branches().find((b) => b.branchId === this.branchId())?.name ?? this.auth.session()?.branchName ?? ''
  );
  readonly from = signal<Date>(new Date());
  readonly to = signal<Date>(new Date());
  /** Fecha inicial elegida mientras falta la final. */
  pendingFrom: Date | null = null;
  readonly sales = signal<SaleSummary[]>([]);
  readonly total = signal(0);
  readonly pageIndex = signal(0);
  readonly pageSize = signal(20);
  readonly loading = signal(false);

  constructor() {
    inject(CompanyService)
      .branches()
      .subscribe((list) => {
        this.branches.set(list);
        if (this.branchId() == null && list.length) {
          this.branchId.set(list[0].branchId);
        }
        this.load();
      });
  }

  changeBranch(id: number): void {
    this.branchId.set(id);
    localStorage.setItem(BRANCH_KEY, String(id));
    this.reload();
  }

  changeDates(from: Date | null, to: Date | null): void {
    if (!from || !to) {
      return;
    }
    this.from.set(from);
    this.to.set(to);
    this.pendingFrom = null;
    this.reload();
  }

  reload(): void {
    this.pageIndex.set(0);
    this.load();
  }

  load(): void {
    const branchId = this.branchId();
    if (branchId == null) {
      return;
    }
    this.loading.set(true);
    this.service
      .search(branchId, toIsoDate(this.from()), toIsoDate(this.to()), this.pageIndex(), this.pageSize())
      .subscribe({
        next: (page) => {
          this.sales.set(page.content);
          this.total.set(page.totalElements);
          this.loading.set(false);
        },
        error: (err) => {
          this.loading.set(false);
          this.notify.error(errorMessage(err, 'No se pudieron cargar las ventas'));
        },
      });
  }

  changePage(event: PageEvent): void {
    this.pageIndex.set(event.pageIndex);
    this.pageSize.set(event.pageSize);
    this.load();
  }

  open(sale: SaleSummary): void {
    this.dialog
      .open(SaleDetailDialogComponent, { data: sale.saleId, width: '720px', maxWidth: '95vw' })
      .afterClosed()
      .subscribe((voided?: boolean) => voided && this.load());
  }
}
