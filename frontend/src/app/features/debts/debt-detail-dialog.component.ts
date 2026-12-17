import { Component, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { MAT_DIALOG_DATA, MatDialog, MatDialogRef } from '@angular/material/dialog';
import { TablerIconsModule } from 'angular-tabler-icons';
import { MaterialModule } from 'src/app/material.module';
import { errorMessage } from 'src/app/core/api/api-error';
import { NotificationService } from 'src/app/services/notification.service';
import { PAYMENT_LABELS } from '../sales/sale.service';
import { SaleDetailDialogComponent } from '../sales/sale-detail-dialog.component';
import { TicketService } from '../sales/ticket/ticket.service';
import { ClientDebt, ClientPayment, DebtService } from './debt.service';
import { DebtPaymentDialogComponent } from './debt-payment-dialog.component';

export const DEBT_STATUS_LABELS = { PENDIENTE: 'Pendiente', PAGADO: 'Pagada', ANULADA: 'Anulada' } as const;

/** Detalle de una deuda con sus abonos. Devuelve true si se registro un abono. */
@Component({
  selector: 'app-debt-detail-dialog',
  imports: [MaterialModule, TablerIconsModule, DatePipe, DecimalPipe],
  template: `
    <h2 mat-dialog-title>Deuda #{{ id }}</h2>
    <mat-dialog-content>
      @if (debt(); as d) {
      <div class="d-flex justify-content-between flex-wrap gap-12 f-s-14 m-b-16">
        <div>
          <strong>{{ d.clientName }}</strong> · {{ d.clientIdentification }}<br />
          @if (d.saleId) {
          <a href="" (click)="$event.preventDefault(); openSale(d.saleId)">Venta #{{ d.saleId }}</a>
          del {{ d.saleDate | date: 'dd/MM/yyyy' }} · {{ d.branchName }}
          }
        </div>
        <div class="text-right">
          <span [class.text-error]="d.overdue" [class.text-success]="d.status === 'PAGADO'">{{ statusLabels[d.status] }}</span>
          <br />vence el {{ d.dueDate | date: 'dd/MM/yyyy' }} @if (d.overdue) { <strong class="text-error">(vencida)</strong> }
        </div>
      </div>
      <div class="f-s-14" style="max-width: 280px">
        <div class="d-flex justify-content-between"><span>Deuda original</span><span>\${{ d.originalAmount | number: '1.2-2' }}</span></div>
        <div class="d-flex justify-content-between"><span>Abonado</span><span>\${{ d.paidAmount | number: '1.2-2' }}</span></div>
        <div class="d-flex justify-content-between f-w-600"><span>Pendiente</span><span>\${{ d.pendingAmount | number: '1.2-2' }}</span></div>
      </div>
      <h6 class="f-s-14 f-w-600 m-t-16 m-b-8">Abonos</h6>
      @if (d.payments?.length) {
      <table class="w-100 f-s-14">
        @for (p of d.payments; track p.clientPaymentId) {
        <tr>
          <td>{{ p.date | date: 'dd/MM/yyyy HH:mm' }}<div class="f-s-12 text-muted">{{ p.username }}</div></td>
          <td>{{ labels[p.method] }}
            @if (p.bankAccountLabel) { <div class="f-s-12 text-muted">{{ p.bankAccountLabel }}</div> }
            @if (p.notes) { <div class="f-s-12 text-muted">{{ p.notes }}</div> }
          </td>
          <td class="text-right f-w-600">\${{ p.amount | number: '1.2-2' }}</td>
          <td class="text-right">
            <button mat-icon-button matTooltip="Reimprimir comprobante" (click)="print(d, p)">
              <i-tabler name="printer" class="icon-18 d-flex"></i-tabler>
            </button>
          </td>
        </tr>
        }
      </table>
      } @else {
      <p class="f-s-14 text-muted m-t-0">Sin abonos.</p>
      }
      } @else {
      <mat-progress-bar mode="indeterminate"></mat-progress-bar>
      }
    </mat-dialog-content>
    <mat-dialog-actions align="end">
      @if (debt()?.status === 'PENDIENTE') {
      <button mat-flat-button color="primary" (click)="pay()">Abonar</button>
      }
      <button mat-button (click)="ref.close(changed)">Cerrar</button>
    </mat-dialog-actions>
  `,
})
export class DebtDetailDialogComponent {
  readonly id = inject<number>(MAT_DIALOG_DATA);
  readonly ref = inject(MatDialogRef<DebtDetailDialogComponent, boolean>);
  private readonly service = inject(DebtService);
  private readonly dialog = inject(MatDialog);
  private readonly tickets = inject(TicketService);
  private readonly notify = inject(NotificationService);
  readonly labels = PAYMENT_LABELS;
  readonly statusLabels = DEBT_STATUS_LABELS;
  readonly debt = signal<ClientDebt | null>(null);
  changed = false;

  constructor() {
    this.service.findById(this.id).subscribe({
      next: (d) => this.debt.set(d),
      error: (err) => {
        this.notify.error(errorMessage(err, 'No se pudo cargar la deuda'));
        this.ref.close();
      },
    });
  }

  pay(): void {
    this.dialog
      .open(DebtPaymentDialogComponent, { data: this.debt(), width: '520px', maxWidth: '95vw' })
      .afterClosed()
      .subscribe((d?: ClientDebt) => {
        if (d) {
          this.debt.set(d);
          this.changed = true;
        }
      });
  }

  print(debt: ClientDebt, payment: ClientPayment): void {
    this.tickets.printDebtPayment(debt, payment);
  }

  openSale(saleId: number): void {
    this.dialog.open(SaleDetailDialogComponent, { data: saleId, width: '720px', maxWidth: '95vw' });
  }
}
