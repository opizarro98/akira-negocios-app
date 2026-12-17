import { Component, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { MAT_DIALOG_DATA, MatDialog, MatDialogRef } from '@angular/material/dialog';
import { MaterialModule } from 'src/app/material.module';
import { AuthService } from 'src/app/core/auth/auth.service';
import { errorMessage } from 'src/app/core/api/api-error';
import { NotificationService } from 'src/app/services/notification.service';
import { PAYMENT_LABELS, Sale, SaleService } from './sale.service';
import { TicketService } from './ticket/ticket.service';
import { VoidSaleDialogComponent } from './void-sale-dialog.component';

/** Detalle de una venta: productos, totales y pagos. Desde aqui se reimprime y se anula. Devuelve true si se anulo. */
@Component({
  selector: 'app-sale-detail-dialog',
  imports: [MaterialModule, DatePipe, DecimalPipe],
  template: `
    @if (sale(); as s) {
    <h2 mat-dialog-title>Venta #{{ s.saleId }}</h2>
    <mat-dialog-content>
      @if (s.status === 'ANULADA') {
      <div class="bg-light-error rounded p-16 m-b-16 f-s-14">
        <strong>Venta anulada</strong> el {{ s.voidedAt | date: 'dd/MM/yyyy HH:mm' }} por {{ s.voidedBy }}.
        Motivo: {{ s.voidReason }}
      </div>
      }
      <div class="d-flex justify-content-between flex-wrap gap-12 f-s-14 m-b-12">
        <div>
          <div><strong>{{ s.clientName }}</strong> · {{ s.clientIdentification }}</div>
          <div class="text-muted">{{ s.date | date: 'dd/MM/yyyy HH:mm' }} · {{ s.branchName }} · {{ s.sellerName }}</div>
        </div>
        <div class="text-right" [class.text-error]="s.status === 'ANULADA'">
          {{ s.status === 'ANULADA' ? 'Anulada' : s.status === 'CREDIT' ? 'Credito' : 'Contado' }}
        </div>
      </div>
      <table class="w-100 f-s-14">
        <tr class="text-muted"><td>Producto</td><td class="text-right">Cant.</td><td class="text-right">P. unit.</td><td class="text-right">Total</td></tr>
        @for (l of s.lines; track l.productId) {
        <tr>
          <td>{{ l.productName }}</td>
          <td class="text-right">{{ l.quantity }}</td>
          <td class="text-right">\${{ l.unitPriceWithTax | number: '1.2-2' }}</td>
          <td class="text-right">\${{ l.total | number: '1.2-2' }}</td>
        </tr>
        }
      </table>
      <mat-divider class="m-y-12"></mat-divider>
      <div class="f-s-14" style="max-width: 280px; margin-left: auto">
        <div class="d-flex justify-content-between"><span>Subtotal IVA</span><span>\${{ s.subtotalTaxed | number: '1.2-2' }}</span></div>
        <div class="d-flex justify-content-between"><span>Subtotal 0%</span><span>\${{ s.subtotalZero | number: '1.2-2' }}</span></div>
        @if (s.discountTotal > 0) {
        <div class="d-flex justify-content-between"><span>Descuento</span><span>-\${{ s.discountTotal | number: '1.2-2' }}</span></div>
        }
        <div class="d-flex justify-content-between"><span>IVA</span><span>\${{ s.taxTotal | number: '1.2-2' }}</span></div>
        <div class="d-flex justify-content-between f-w-600 f-s-16"><span>Total</span><span>\${{ s.total | number: '1.2-2' }}</span></div>
        @for (p of s.payments; track $index) {
        <div class="d-flex justify-content-between text-muted"><span>{{ labels[p.method] }}</span><span>\${{ p.amount | number: '1.2-2' }}</span></div>
        @if (p.bankAccountLabel) { <div class="f-s-12 text-muted text-right">{{ p.bankAccountLabel }}</div> }
        }
        @if (s.change != null) {
        <div class="d-flex justify-content-between text-muted"><span>Recibido / cambio</span>
          <span>\${{ s.cashReceived | number: '1.2-2' }} / \${{ s.change | number: '1.2-2' }}</span></div>
        }
        @if (s.creditAmount) {
        <div class="d-flex justify-content-between"><span>A credito (vence {{ s.dueDate }})</span><span>\${{ s.creditAmount | number: '1.2-2' }}</span></div>
        @if (s.creditPending != null && s.status !== 'ANULADA') {
        <div class="d-flex justify-content-between text-muted"><span>Saldo pendiente hoy</span><span>\${{ s.creditPending | number: '1.2-2' }}</span></div>
        }
        }
      </div>
      @if (s.remarks) { <p class="f-s-13 m-t-12">{{ s.remarks }}</p> }
    </mat-dialog-content>
    } @else {
    <mat-dialog-content><mat-progress-bar mode="indeterminate"></mat-progress-bar></mat-dialog-content>
    }
    <mat-dialog-actions align="end">
      @if (sale(); as s) {
      @if (canVoid(s)) {
      <button mat-stroked-button color="warn" (click)="voidSale(s)">Anular venta</button>
      }
      <button mat-stroked-button color="primary" (click)="tickets.print(s, true)">Reimprimir ticket</button>
      }
      <button mat-button mat-dialog-close>Cerrar</button>
    </mat-dialog-actions>
  `,
})
export class SaleDetailDialogComponent {
  readonly labels = PAYMENT_LABELS;
  readonly sale = signal<Sale | null>(null);
  readonly tickets = inject(TicketService);
  private readonly auth = inject(AuthService);
  private readonly dialog = inject(MatDialog);
  private readonly ref = inject(MatDialogRef<SaleDetailDialogComponent, boolean>);

  constructor() {
    const notify = inject(NotificationService);
    inject(SaleService)
      .findById(inject<number>(MAT_DIALOG_DATA))
      .subscribe({
        next: (s) => this.sale.set(s),
        error: (err) => notify.error(errorMessage(err, 'No se pudo cargar la venta')),
      });
  }

  /** El administrador anula cualquier venta; el vendedor, las suyas (el backend exige su caja abierta). */
  canVoid(s: Sale): boolean {
    return s.status !== 'ANULADA'
      && (this.auth.hasAnyRole(['ADMINISTRADOR']) || s.username === this.auth.session()?.username);
  }

  voidSale(s: Sale): void {
    this.dialog
      .open(VoidSaleDialogComponent, { data: s, width: '520px', maxWidth: '95vw' })
      .afterClosed()
      .subscribe((voided?: Sale) => {
        if (voided) {
          this.sale.set(voided);
          this.ref.close(true);
          if (confirm('Venta anulada. Imprimir el comprobante de anulacion?')) {
            this.tickets.print(voided, true);
          }
        }
      });
  }
}
