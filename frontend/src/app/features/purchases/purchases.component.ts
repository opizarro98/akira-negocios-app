import { Component, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { MatDialog } from '@angular/material/dialog';
import { PageEvent } from '@angular/material/paginator';
import { Subject, debounceTime } from 'rxjs';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { TablerIconsModule } from 'angular-tabler-icons';
import { MaterialModule } from 'src/app/material.module';
import { AuthService } from 'src/app/core/auth/auth.service';
import { errorMessage } from 'src/app/core/api/api-error';
import { NotificationService } from 'src/app/services/notification.service';
import { Branch, CompanyService } from '../company/company.service';
import { PayableSummary, Purchase, PurchaseService, purchaseStatusChip } from './purchase.service';
import { PurchaseDetailDialogComponent } from './purchase-detail-dialog.component';
import { PurchasePaymentDialogComponent } from './purchase-payment-dialog.component';

/** Compras a proveedor y cuentas por pagar. */
@Component({
  selector: 'app-purchases',
  imports: [MaterialModule, TablerIconsModule, RouterLink, DatePipe, DecimalPipe],
  template: `
    <div class="row">
      <div class="col-sm-6 col-lg-4">
        <button type="button" class="payable-card bg-light-warning" (click)="showPending()">
          <span class="f-s-14">Por pagar a proveedores</span>
          <span class="f-s-24 f-w-600">\${{ (payable()?.amount ?? 0) | number: '1.2-2' }}</span>
          <span class="f-s-14 text-muted">{{ plural(payable()?.count ?? 0, 'compra', 'compras') }} con saldo</span>
        </button>
      </div>
      <div class="col-sm-6 col-lg-4">
        <button type="button" class="payable-card" [class.bg-light-error]="(payable()?.overdueCount ?? 0) > 0"
          [class.bg-light-success]="(payable()?.overdueCount ?? 0) === 0" (click)="showPending()">
          <span class="f-s-14">Vencidas</span>
          <span class="f-s-24 f-w-600" [class.dash-text-bad]="(payable()?.overdueCount ?? 0) > 0">
            \${{ (payable()?.overdueAmount ?? 0) | number: '1.2-2' }}
          </span>
          <span class="f-s-14 text-muted">
            {{ (payable()?.overdueCount ?? 0) ? plural(payable()!.overdueCount, 'compra vencida', 'compras vencidas') : 'Nada vencido' }}
          </span>
        </button>
      </div>
    </div>

    <mat-card class="cardWithShadow">
      <mat-card-content class="p-24">
        <div class="d-flex align-items-center justify-content-between flex-wrap gap-12 m-b-16">
          <h5 class="f-s-16 f-w-600 m-0">Compras a proveedor</h5>
          <a mat-flat-button color="primary" routerLink="/compras/nueva">
            <span class="d-flex align-items-center"><i-tabler name="plus" class="icon-18 m-r-4"></i-tabler>Nueva compra</span>
          </a>
        </div>
        <div class="row align-items-center">
          <div class="col-12 col-md-5">
            <mat-form-field appearance="outline" class="w-100" color="primary">
              <mat-label>Buscar por proveedor, RUC o factura</mat-label>
              <input matInput (input)="search$.next($any($event.target).value)" autocomplete="off" />
            </mat-form-field>
          </div>
          <div class="col-12 col-md-4">
            @if (fixedBranch) {
            <p class="f-s-14 m-b-16">Sucursal: <strong>{{ auth.session()?.branchName }}</strong></p>
            } @else {
            <mat-form-field appearance="outline" class="w-100" color="primary">
              <mat-label>Sucursal</mat-label>
              <mat-select [value]="branchId() ?? 0" (selectionChange)="changeBranch($event.value)">
                <mat-option [value]="0">Todas las sucursales</mat-option>
                @for (b of branches(); track b.branchId) { <mat-option [value]="b.branchId">{{ b.name }}</mat-option> }
              </mat-select>
            </mat-form-field>
            }
          </div>
          <div class="col-12 col-md-3 m-b-16">
            <mat-slide-toggle [checked]="onlyPending()" (change)="onlyPending.set($event.checked); reload()">
              Solo por pagar
            </mat-slide-toggle>
          </div>
        </div>
        @if (loading()) { <mat-progress-bar mode="indeterminate"></mat-progress-bar> }
        <div class="table-responsive">
          <table mat-table [dataSource]="purchases()" class="w-100">
            <ng-container matColumnDef="invoice">
              <th mat-header-cell *matHeaderCellDef>Factura</th>
              <td mat-cell *matCellDef="let p">
                {{ p.invoiceNumber || 'Sin numero' }}
                <div class="f-s-12 text-muted">#{{ p.purchaseId }} · {{ p.invoiceDate | date: 'dd/MM/yyyy' }}</div>
              </td>
            </ng-container>
            <ng-container matColumnDef="supplier">
              <th mat-header-cell *matHeaderCellDef>Proveedor</th>
              <td mat-cell *matCellDef="let p">
                {{ p.supplierName }}
                <div class="f-s-12 text-muted">{{ p.branchName }} · {{ plural(p.itemCount, 'producto', 'productos') }}</div>
              </td>
            </ng-container>
            <ng-container matColumnDef="total">
              <th mat-header-cell *matHeaderCellDef class="text-right">Total</th>
              <td mat-cell *matCellDef="let p" class="text-right">\${{ p.total | number: '1.2-2' }}</td>
            </ng-container>
            <ng-container matColumnDef="pending">
              <th mat-header-cell *matHeaderCellDef class="text-right">Saldo</th>
              <td mat-cell *matCellDef="let p" class="text-right f-w-600">
                {{ p.pendingAmount > 0 ? '$' + (p.pendingAmount | number: '1.2-2') : '-' }}
              </td>
            </ng-container>
            <ng-container matColumnDef="status">
              <th mat-header-cell *matHeaderCellDef>Estado</th>
              <td mat-cell *matCellDef="let p">
                @let chip = statusChip(p);
                <span class="dash-status" [class]="chip.css">{{ chip.label }}</span>
                @if (p.status === 'PENDIENTE' && p.dueDate) {
                <div class="f-s-12 m-t-4" [class.text-error]="p.overdue" [class.text-muted]="!p.overdue">
                  vence {{ p.dueDate | date: 'dd/MM/yyyy' }}
                </div>
                }
              </td>
            </ng-container>
            <ng-container matColumnDef="actions">
              <th mat-header-cell *matHeaderCellDef></th>
              <td mat-cell *matCellDef="let p" class="text-right">
                @if (p.status === 'PENDIENTE' && canPay) {
                <button mat-stroked-button color="primary" (click)="$event.stopPropagation(); pay(p)">Pagar</button>
                }
              </td>
            </ng-container>
            <tr mat-header-row *matHeaderRowDef="columns"></tr>
            <tr mat-row *matRowDef="let row; columns: columns" class="cursor-pointer" (click)="detail(row)"></tr>
            <tr class="mat-row" *matNoDataRow>
              <td class="mat-cell p-16 text-muted" [attr.colspan]="columns.length">
                {{ loading() ? 'Cargando...' : onlyPending() ? 'No hay compras por pagar' : 'No hay compras registradas' }}
              </td>
            </tr>
          </table>
        </div>
        <mat-paginator [length]="total()" [pageIndex]="pageIndex()" [pageSize]="pageSize()"
          [pageSizeOptions]="[20, 50, 100]" (page)="changePage($event)"></mat-paginator>
      </mat-card-content>
    </mat-card>
  `,
  styles: `
    .payable-card {
      display: flex; flex-direction: column; gap: 2px; width: 100%; text-align: left;
      border: 0; border-radius: 12px; padding: 16px 20px; margin-bottom: 24px; cursor: pointer;
      font: inherit; color: inherit;
    }
    .payable-card:focus-visible { outline: 2px solid var(--mat-sys-primary, #5d87ff); outline-offset: 2px; }
  `,
})
export class PurchasesComponent {
  readonly auth = inject(AuthService);
  private readonly service = inject(PurchaseService);
  private readonly dialog = inject(MatDialog);
  private readonly notify = inject(NotificationService);
  readonly columns = ['invoice', 'supplier', 'total', 'pending', 'status', 'actions'];
  readonly statusChip = purchaseStatusChip;
  readonly canPay = this.auth.hasAnyRole(['ADMINISTRADOR']);
  readonly fixedBranch = this.auth.session()?.branchId != null && !this.canPay;
  readonly branches = signal<Branch[]>([]);
  readonly branchId = signal<number | null>(this.fixedBranch ? this.auth.session()!.branchId : null);
  readonly purchases = signal<Purchase[]>([]);
  readonly payable = signal<PayableSummary | null>(null);
  readonly total = signal(0);
  readonly pageIndex = signal(0);
  readonly pageSize = signal(20);
  readonly onlyPending = signal(false);
  readonly loading = signal(false);
  readonly search$ = new Subject<string>();
  private q = '';

  constructor() {
    this.search$.pipe(debounceTime(300), takeUntilDestroyed()).subscribe((q) => {
      this.q = q;
      this.reload();
    });
    if (!this.fixedBranch) {
      inject(CompanyService).branches().subscribe((list) => this.branches.set(list));
    }
    this.load();
  }

  plural(n: number, one: string, many: string): string {
    return `${n} ${n === 1 ? one : many}`;
  }

  changeBranch(id: number): void {
    this.branchId.set(id || null);
    this.reload();
  }

  showPending(): void {
    this.onlyPending.set(true);
    this.reload();
  }

  reload(): void {
    this.pageIndex.set(0);
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.service.payable(this.branchId()).subscribe({ next: (s) => this.payable.set(s), error: () => this.payable.set(null) });
    this.service
      .search({ q: this.q, branchId: this.branchId(), onlyPending: this.onlyPending() }, this.pageIndex(), this.pageSize())
      .subscribe({
        next: (page) => {
          this.purchases.set(page.content);
          this.total.set(page.totalElements);
          this.loading.set(false);
        },
        error: (err) => {
          this.loading.set(false);
          this.notify.error(errorMessage(err, 'No se pudieron cargar las compras'));
        },
      });
  }

  changePage(event: PageEvent): void {
    this.pageIndex.set(event.pageIndex);
    this.pageSize.set(event.pageSize);
    this.load();
  }

  pay(purchase: Purchase): void {
    this.dialog
      .open(PurchasePaymentDialogComponent, { data: purchase, width: '520px', maxWidth: '95vw' })
      .afterClosed()
      .subscribe((p?: Purchase) => p && this.load());
  }

  detail(purchase: Purchase): void {
    this.dialog
      .open(PurchaseDetailDialogComponent, { data: purchase.purchaseId, width: '760px', maxWidth: '95vw' })
      .afterClosed()
      .subscribe((changed?: boolean) => changed && this.load());
  }
}
