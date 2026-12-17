import { Component, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { MatDialog } from '@angular/material/dialog';
import { PageEvent } from '@angular/material/paginator';
import { Subject, debounceTime } from 'rxjs';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { MaterialModule } from 'src/app/material.module';
import { errorMessage } from 'src/app/core/api/api-error';
import { NotificationService } from 'src/app/services/notification.service';
import { ClientDebt, DebtService } from './debt.service';
import { DEBT_STATUS_LABELS, DebtDetailDialogComponent } from './debt-detail-dialog.component';
import { DebtPaymentDialogComponent } from './debt-payment-dialog.component';

/** Cuentas por cobrar: deudas de clientes por ventas a credito y sus abonos. */
@Component({
  selector: 'app-debts',
  imports: [MaterialModule, DatePipe, DecimalPipe],
  template: `
    <mat-card class="cardWithShadow">
      <mat-card-content class="p-24">
        <div class="d-flex align-items-center justify-content-between flex-wrap gap-12 m-b-16">
          <h5 class="f-s-16 f-w-600 m-0">Cuentas por cobrar</h5>
          <mat-slide-toggle [checked]="!onlyPending()" (change)="onlyPending.set(!$event.checked); reload()">
            Ver tambien pagadas y anuladas
          </mat-slide-toggle>
        </div>
        <mat-form-field appearance="outline" class="w-100" color="primary">
          <mat-label>Buscar por cliente o cedula/RUC</mat-label>
          <input matInput (input)="search$.next($any($event.target).value)" autocomplete="off" />
        </mat-form-field>
        @if (loading()) { <mat-progress-bar mode="indeterminate"></mat-progress-bar> }
        <div class="table-responsive">
          <table mat-table [dataSource]="debts()" class="w-100">
            <ng-container matColumnDef="client">
              <th mat-header-cell *matHeaderCellDef>Cliente</th>
              <td mat-cell *matCellDef="let d">{{ d.clientName }}<div class="f-s-12 text-muted">{{ d.clientIdentification }}</div></td>
            </ng-container>
            <ng-container matColumnDef="sale">
              <th mat-header-cell *matHeaderCellDef>Venta</th>
              <td mat-cell *matCellDef="let d">
                @if (d.saleId) { #{{ d.saleId }} <div class="f-s-12 text-muted">{{ d.saleDate | date: 'dd/MM/yyyy' }}</div> }
              </td>
            </ng-container>
            <ng-container matColumnDef="due">
              <th mat-header-cell *matHeaderCellDef>Vence</th>
              <td mat-cell *matCellDef="let d" [class.text-error]="d.overdue">
                {{ d.dueDate | date: 'dd/MM/yyyy' }}
                @if (d.overdue) { <div class="f-s-12 f-w-600">Vencida</div> }
                @else if (d.status !== 'PENDIENTE') { <div class="f-s-12 text-muted">{{ statusLabels[d.status] }}</div> }
              </td>
            </ng-container>
            <ng-container matColumnDef="original">
              <th mat-header-cell *matHeaderCellDef class="text-right">Deuda</th>
              <td mat-cell *matCellDef="let d" class="text-right">\${{ d.originalAmount | number: '1.2-2' }}</td>
            </ng-container>
            <ng-container matColumnDef="pending">
              <th mat-header-cell *matHeaderCellDef class="text-right">Pendiente</th>
              <td mat-cell *matCellDef="let d" class="text-right f-w-600">\${{ d.pendingAmount | number: '1.2-2' }}</td>
            </ng-container>
            <ng-container matColumnDef="actions">
              <th mat-header-cell *matHeaderCellDef class="text-right"></th>
              <td mat-cell *matCellDef="let d" class="text-right">
                @if (d.status === 'PENDIENTE') {
                <button mat-flat-button color="primary" (click)="$event.stopPropagation(); pay(d)">Abonar</button>
                }
              </td>
            </ng-container>
            <tr mat-header-row *matHeaderRowDef="columns"></tr>
            <tr mat-row *matRowDef="let row; columns: columns" class="cursor-pointer" (click)="detail(row)"></tr>
            <tr class="mat-row" *matNoDataRow>
              <td class="mat-cell p-16 text-muted" [attr.colspan]="columns.length">
                {{ loading() ? 'Cargando...' : onlyPending() ? 'No hay deudas pendientes' : 'No hay deudas' }}
              </td>
            </tr>
          </table>
        </div>
        <mat-paginator [length]="total()" [pageIndex]="pageIndex()" [pageSize]="pageSize()"
          [pageSizeOptions]="[20, 50, 100]" (page)="changePage($event)"></mat-paginator>
      </mat-card-content>
    </mat-card>
  `,
})
export class DebtsComponent {
  private readonly service = inject(DebtService);
  private readonly dialog = inject(MatDialog);
  private readonly notify = inject(NotificationService);
  readonly columns = ['client', 'sale', 'due', 'original', 'pending', 'actions'];
  readonly statusLabels: Record<string, string> = DEBT_STATUS_LABELS;
  readonly debts = signal<ClientDebt[]>([]);
  readonly total = signal(0);
  readonly pageIndex = signal(0);
  readonly pageSize = signal(20);
  readonly onlyPending = signal(true);
  readonly loading = signal(false);
  readonly search$ = new Subject<string>();
  private q = '';

  constructor() {
    this.search$.pipe(debounceTime(300), takeUntilDestroyed()).subscribe((q) => {
      this.q = q;
      this.reload();
    });
    this.load();
  }

  reload(): void {
    this.pageIndex.set(0);
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.service.search(this.q, this.onlyPending(), this.pageIndex(), this.pageSize()).subscribe({
      next: (page) => {
        this.debts.set(page.content);
        this.total.set(page.totalElements);
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        this.notify.error(errorMessage(err, 'No se pudieron cargar las deudas'));
      },
    });
  }

  changePage(event: PageEvent): void {
    this.pageIndex.set(event.pageIndex);
    this.pageSize.set(event.pageSize);
    this.load();
  }

  pay(debt: ClientDebt): void {
    this.dialog
      .open(DebtPaymentDialogComponent, { data: debt, width: '520px', maxWidth: '95vw' })
      .afterClosed()
      .subscribe((d?: ClientDebt) => d && this.load());
  }

  detail(debt: ClientDebt): void {
    this.dialog
      .open(DebtDetailDialogComponent, { data: debt.clientDebtId, width: '640px', maxWidth: '95vw' })
      .afterClosed()
      .subscribe((changed?: boolean) => changed && this.load());
  }
}
