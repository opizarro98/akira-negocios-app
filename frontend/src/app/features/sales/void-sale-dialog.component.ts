import { Component, inject, signal } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { MAT_DIALOG_DATA, MatDialogRef } from '@angular/material/dialog';
import { MaterialModule } from 'src/app/material.module';
import { errorMessage } from 'src/app/core/api/api-error';
import { NotificationService } from 'src/app/services/notification.service';
import { Sale, SaleService } from './sale.service';

const REASONS = ['Error al cobrar', 'Producto equivocado', 'El cliente se arrepintio', 'Devolucion del producto'];

/** Pide el motivo y anula la venta. Devuelve la venta anulada. */
@Component({
  selector: 'app-void-sale-dialog',
  imports: [ReactiveFormsModule, MaterialModule, DecimalPipe],
  template: `
    <h2 mat-dialog-title>Anular venta #{{ sale.saleId }}</h2>
    <mat-dialog-content>
      <p class="f-s-14 m-t-0">
        Total <strong>\${{ sale.total | number: '1.2-2' }}</strong>. Al anular:
      </p>
      <ul class="f-s-14 m-t-0">
        <li>Los productos vuelven al stock de {{ sale.branchName }}.</li>
        @if (cash > 0) {
        <li>Devuelva al cliente <strong>\${{ cash | number: '1.2-2' }}</strong> en efectivo de la caja.</li>
        }
        @if (others > 0) {
        <li>Los pagos con tarjeta, transferencia o QR (\${{ others | number: '1.2-2' }}) se devuelven por fuera del sistema.</li>
        }
        @if (sale.creditAmount) {
        <li>Se anula la deuda del cliente por \${{ sale.creditAmount | number: '1.2-2' }}.</li>
        }
      </ul>
      <mat-form-field appearance="outline" class="w-100" color="primary">
        <mat-label>Motivo</mat-label>
        <input matInput [formControl]="reason" [matAutocomplete]="reasons" maxlength="255" cdkFocusInitial />
        <mat-autocomplete #reasons="matAutocomplete">
          @for (r of reasonOptions; track r) { <mat-option [value]="r">{{ r }}</mat-option> }
        </mat-autocomplete>
        @if (reason.invalid && reason.touched) { <mat-error>Indique el motivo</mat-error> }
      </mat-form-field>
    </mat-dialog-content>
    <mat-dialog-actions align="end">
      <button mat-button mat-dialog-close>Volver</button>
      <button mat-flat-button color="warn" [disabled]="saving()" (click)="confirm()">Anular venta</button>
    </mat-dialog-actions>
  `,
})
export class VoidSaleDialogComponent {
  readonly sale = inject<Sale>(MAT_DIALOG_DATA);
  private readonly ref = inject(MatDialogRef<VoidSaleDialogComponent, Sale>);
  private readonly service = inject(SaleService);
  private readonly notify = inject(NotificationService);
  readonly saving = signal(false);
  readonly reasonOptions = REASONS;
  readonly reason = new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(255)] });
  readonly cash = this.sale.payments.filter((p) => p.method === 'EFECTIVO').reduce((s, p) => s + p.amount, 0);
  readonly others = this.sale.payments.filter((p) => p.method !== 'EFECTIVO').reduce((s, p) => s + p.amount, 0);

  confirm(): void {
    if (this.reason.invalid || !this.reason.value.trim()) {
      this.reason.markAsTouched();
      return;
    }
    this.saving.set(true);
    this.service.voidSale(this.sale.saleId, this.reason.value.trim()).subscribe({
      next: (voided) => {
        this.notify.success(`Venta #${voided.saleId} anulada`);
        this.ref.close(voided);
      },
      error: (err) => {
        this.saving.set(false);
        this.notify.error(errorMessage(err, 'No se pudo anular la venta'), 6000);
      },
    });
  }
}
