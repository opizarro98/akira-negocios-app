import { Component, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { MAT_DIALOG_DATA, MatDialog, MatDialogRef } from '@angular/material/dialog';
import { MaterialModule } from 'src/app/material.module';
import { AuthService } from 'src/app/core/auth/auth.service';
import { errorMessage } from 'src/app/core/api/api-error';
import { NotificationService } from 'src/app/services/notification.service';
import { PAYMENT_LABELS } from '../sales/sale.service';
import { LOW_MARGIN, Purchase, PurchaseService, purchaseStatusChip } from './purchase.service';
import { PurchasePaymentDialogComponent } from './purchase-payment-dialog.component';

/** Detalle de una compra con sus lineas y pagos. Devuelve true si se registro un pago. */
@Component({
  selector: 'app-purchase-detail-dialog',
  imports: [MaterialModule, DatePipe, DecimalPipe],
  template: `
    <h2 mat-dialog-title>Compra #{{ id }}</h2>
    <mat-dialog-content>
      @if (purchase(); as p) {
      <div class="d-flex justify-content-between flex-wrap gap-12 f-s-14 m-b-16">
        <div>
          <strong>{{ p.supplierName }}</strong> · {{ p.supplierIdentification }}<br />
          Factura {{ p.invoiceNumber || 'sin numero' }} del {{ p.invoiceDate | date: 'dd/MM/yyyy' }}<br />
          <span class="text-muted">Ingreso a {{ p.branchName }} · {{ p.username }} · {{ p.registeredAt | date: 'dd/MM/yyyy HH:mm' }}</span>
        </div>
        <div class="text-right">
          @let chip = statusChip(p);
          <span class="dash-status" [class]="chip.css">{{ chip.label }}</span>
          @if (p.dueDate) { <div class="m-t-4">vence el {{ p.dueDate | date: 'dd/MM/yyyy' }}</div> }
        </div>
      </div>

      <div class="table-responsive">
        <table class="w-100 f-s-14 detail-table">
          <thead>
            <tr class="text-muted">
              <th class="text-left">Producto</th>
              <th class="text-right">Cant.</th>
              <th class="text-right">Costo</th>
              <th class="text-right">Total</th>
              <th class="text-right">Margen</th>
            </tr>
          </thead>
          <tbody>
            @for (l of p.lines; track $index) {
            <tr>
              <td>{{ l.productName }}
                <div class="f-s-12 text-muted">
                  @if (l.barcode) { {{ l.barcode }} · } IVA {{ l.taxRate | number: '1.0-0' }}%
                  @if (l.previousCost != null && l.previousCost !== l.unitCost) {
                  · antes \${{ l.previousCost | number: '1.2-2' }}
                  }
                </div>
              </td>
              <td class="text-right">{{ l.quantity }}</td>
              <td class="text-right">\${{ l.unitCost | number: '1.2-2' }}</td>
              <td class="text-right">\${{ l.total | number: '1.2-2' }}</td>
              <td class="text-right" [class.text-error]="l.margin != null && l.margin < lowMargin">
                {{ l.margin != null ? (l.margin | number: '1.1-1') + '%' : '-' }}
              </td>
            </tr>
            }
          </tbody>
        </table>
      </div>

      <div class="d-flex justify-content-end m-t-16">
        <div class="f-s-14" style="min-width: 240px">
          <div class="d-flex justify-content-between"><span>Subtotal</span><span>\${{ p.subtotal | number: '1.2-2' }}</span></div>
          <div class="d-flex justify-content-between"><span>IVA</span><span>\${{ p.taxTotal | number: '1.2-2' }}</span></div>
          <div class="d-flex justify-content-between f-w-600 f-s-16"><span>Total</span><span>\${{ p.total | number: '1.2-2' }}</span></div>
          <div class="d-flex justify-content-between m-t-8"><span>Pagado</span><span>\${{ p.paidAmount | number: '1.2-2' }}</span></div>
          <div class="d-flex justify-content-between f-w-600" [class.text-error]="p.overdue">
            <span>Por pagar</span><span>\${{ p.pendingAmount | number: '1.2-2' }}</span>
          </div>
        </div>
      </div>
      @if (p.remarks) { <p class="f-s-14 m-t-12"><strong>Observaciones:</strong> {{ p.remarks }}</p> }

      <h6 class="f-s-14 f-w-600 m-t-16 m-b-8">Pagos al proveedor</h6>
      @if (p.payments?.length) {
      <table class="w-100 f-s-14">
        @for (pay of p.payments; track pay.supplierPaymentId) {
        <tr>
          <td class="p-y-4">{{ pay.date | date: 'dd/MM/yyyy HH:mm' }}<div class="f-s-12 text-muted">{{ pay.username }}</div></td>
          <td>{{ labels[pay.method] }}
            @if (pay.cashSessionId) { <div class="f-s-12 text-muted">De la caja #{{ pay.cashSessionId }}</div> }
            @if (pay.bankAccountLabel) { <div class="f-s-12 text-muted">{{ pay.bankAccountLabel }}</div> }
            @if (pay.notes) { <div class="f-s-12 text-muted">{{ pay.notes }}</div> }
          </td>
          <td class="text-right f-w-600">\${{ pay.amount | number: '1.2-2' }}</td>
        </tr>
        }
      </table>
      } @else {
      <p class="f-s-14 text-muted m-t-0">Sin pagos.</p>
      }
      } @else {
      <mat-progress-bar mode="indeterminate"></mat-progress-bar>
      }
    </mat-dialog-content>
    <mat-dialog-actions align="end">
      @if (purchase()?.status === 'PENDIENTE' && canPay) {
      <button mat-flat-button color="primary" (click)="pay()">Pagar</button>
      }
      <button mat-button (click)="ref.close(changed)">Cerrar</button>
    </mat-dialog-actions>
  `,
  styles: `
    .detail-table th { font-weight: 500; padding: 6px 4px; border-bottom: 1px solid #e5eaef; }
    .detail-table td { padding: 8px 4px; border-bottom: 1px solid #f2f4f7; vertical-align: top; }
  `,
})
export class PurchaseDetailDialogComponent {
  readonly id = inject<number>(MAT_DIALOG_DATA);
  readonly ref = inject(MatDialogRef<PurchaseDetailDialogComponent, boolean>);
  private readonly service = inject(PurchaseService);
  private readonly dialog = inject(MatDialog);
  private readonly notify = inject(NotificationService);
  readonly canPay = inject(AuthService).hasAnyRole(['ADMINISTRADOR']);
  readonly labels = PAYMENT_LABELS;
  readonly statusChip = purchaseStatusChip;
  readonly lowMargin = LOW_MARGIN;
  readonly purchase = signal<Purchase | null>(null);
  changed = false;

  constructor() {
    this.service.findById(this.id).subscribe({
      next: (p) => this.purchase.set(p),
      error: (err) => {
        this.notify.error(errorMessage(err, 'No se pudo cargar la compra'));
        this.ref.close();
      },
    });
  }

  pay(): void {
    this.dialog
      .open(PurchasePaymentDialogComponent, { data: this.purchase(), width: '520px', maxWidth: '95vw' })
      .afterClosed()
      .subscribe((p?: Purchase) => {
        if (p) {
          this.purchase.set(p);
          this.changed = true;
        }
      });
  }
}
