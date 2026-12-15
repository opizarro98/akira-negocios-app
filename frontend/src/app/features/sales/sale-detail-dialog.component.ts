import { Component, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { MAT_DIALOG_DATA } from '@angular/material/dialog';
import { MaterialModule } from 'src/app/material.module';
import { errorMessage } from 'src/app/core/api/api-error';
import { NotificationService } from 'src/app/services/notification.service';
import { PAYMENT_LABELS, Sale, SaleService } from './sale.service';
import { TicketService } from './ticket/ticket.service';

/** Detalle de una venta: productos, totales y pagos. */
@Component({
  selector: 'app-sale-detail-dialog',
  imports: [MaterialModule, DatePipe, DecimalPipe],
  template: `
    @if (sale(); as s) {
    <h2 mat-dialog-title>Venta #{{ s.saleId }}</h2>
    <mat-dialog-content>
      <div class="d-flex justify-content-between flex-wrap gap-12 f-s-14 m-b-12">
        <div>
          <div><strong>{{ s.clientName }}</strong> · {{ s.clientIdentification }}</div>
          <div class="text-muted">{{ s.date | date: 'dd/MM/yyyy HH:mm' }} · {{ s.branchName }} · {{ s.sellerName }}</div>
        </div>
        <div class="text-right">{{ s.status === 'CREDIT' ? 'Credito' : 'Contado' }}</div>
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
        }
        @if (s.change != null) {
        <div class="d-flex justify-content-between text-muted"><span>Recibido / cambio</span>
          <span>\${{ s.cashReceived | number: '1.2-2' }} / \${{ s.change | number: '1.2-2' }}</span></div>
        }
        @if (s.creditAmount) {
        <div class="d-flex justify-content-between"><span>A credito (vence {{ s.dueDate }})</span><span>\${{ s.creditAmount | number: '1.2-2' }}</span></div>
        }
      </div>
      @if (s.remarks) { <p class="f-s-13 m-t-12">{{ s.remarks }}</p> }
    </mat-dialog-content>
    } @else {
    <mat-dialog-content><mat-progress-bar mode="indeterminate"></mat-progress-bar></mat-dialog-content>
    }
    <mat-dialog-actions align="end">
      @if (sale(); as s) {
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

  constructor() {
    const notify = inject(NotificationService);
    inject(SaleService)
      .findById(inject<number>(MAT_DIALOG_DATA))
      .subscribe({
        next: (s) => this.sale.set(s),
        error: (err) => notify.error(errorMessage(err, 'No se pudo cargar la venta')),
      });
  }
}
