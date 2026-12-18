import { Component, computed, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { toSignal } from '@angular/core/rxjs-interop';
import { MAT_DIALOG_DATA, MatDialogRef } from '@angular/material/dialog';
import { MaterialModule } from 'src/app/material.module';
import { errorMessage } from 'src/app/core/api/api-error';
import { NotificationService } from 'src/app/services/notification.service';
import { blankToNull } from 'src/app/shared/forms';
import { BankAccount, BankAccountService } from '../company/bank-account.service';
import { CashService, CashSession } from '../cash/cash.service';
import { PAYMENT_LABELS, PaymentMethod } from '../sales/sale.service';
import { Purchase, PurchaseService } from './purchase.service';
import { PaymentSourceComponent } from './payment-source.component';

/** Pago (total o parcial) de una compra a credito. Devuelve la compra actualizada. */
@Component({
  selector: 'app-purchase-payment-dialog',
  imports: [ReactiveFormsModule, MaterialModule, DatePipe, DecimalPipe, PaymentSourceComponent],
  template: `
    <h2 mat-dialog-title>Pagar al proveedor</h2>
    <form [formGroup]="form" (ngSubmit)="save()">
      <mat-dialog-content>
        <p class="f-s-14 m-t-0">
          <strong>{{ purchase.supplierName }}</strong><br />
          Compra #{{ purchase.purchaseId }}
          @if (purchase.invoiceNumber) { · factura {{ purchase.invoiceNumber }} }
          @if (purchase.dueDate) { · vence el {{ purchase.dueDate | date: 'dd/MM/yyyy' }} }
          @if (purchase.overdue) { <strong class="text-error">(vencida)</strong> }<br />
          Saldo por pagar: <strong>\${{ purchase.pendingAmount | number: '1.2-2' }}</strong>
        </p>
        <mat-form-field appearance="outline" class="w-100" color="primary">
          <mat-label>Monto del pago</mat-label>
          <span matTextPrefix>$&nbsp;</span>
          <input matInput type="number" formControlName="amount" min="0.01" step="0.01" cdkFocusInitial />
          <mat-hint>Maximo \${{ purchase.pendingAmount | number: '1.2-2' }}</mat-hint>
          @if (form.controls.amount.invalid) { <mat-error>Entre $0.01 y el saldo por pagar</mat-error> }
        </mat-form-field>
        <app-payment-source class="d-block m-t-16" [form]="form" [accounts]="accounts()" [cash]="cash()"
          [amount]="amount() ?? 0" />
        <mat-form-field appearance="outline" class="w-100" color="primary">
          <mat-label>Observaciones (opcional)</mat-label>
          <input matInput formControlName="notes" maxlength="255" />
        </mat-form-field>
        @if (problem(); as p) { <p class="text-error f-s-14 m-0">{{ p }}</p> }
      </mat-dialog-content>
      <mat-dialog-actions align="end">
        <button mat-button type="button" mat-dialog-close>Cancelar</button>
        <button mat-flat-button color="primary" type="submit" [disabled]="saving() || !!problem()">Registrar pago</button>
      </mat-dialog-actions>
    </form>
  `,
})
export class PurchasePaymentDialogComponent {
  readonly purchase = inject<Purchase>(MAT_DIALOG_DATA);
  private readonly ref = inject(MatDialogRef<PurchasePaymentDialogComponent, Purchase>);
  private readonly service = inject(PurchaseService);
  private readonly notify = inject(NotificationService);
  readonly labels = PAYMENT_LABELS;
  readonly saving = signal(false);
  readonly accounts = signal<BankAccount[]>([]);
  readonly cash = signal<CashSession | null | undefined>(undefined);

  readonly form = inject(FormBuilder).group({
    amount: [this.purchase.pendingAmount as number | null, [Validators.required, Validators.min(0.01), Validators.max(this.purchase.pendingAmount)]],
    method: ['TRANSFERENCIA' as PaymentMethod, Validators.required],
    bankAccountId: [null as number | null],
    fromCash: [false],
    notes: ['', Validators.maxLength(255)],
  });
  readonly amount = toSignal(this.form.controls.amount.valueChanges, { initialValue: this.purchase.pendingAmount as number | null });
  private readonly method = toSignal(this.form.controls.method.valueChanges, { initialValue: 'TRANSFERENCIA' as PaymentMethod | null });
  private readonly fromCash = toSignal(this.form.controls.fromCash.valueChanges, { initialValue: false as boolean | null });

  readonly problem = computed(() =>
    this.method() === 'EFECTIVO' && this.fromCash() && this.cash() === null ? 'Abra su caja para pagar con su efectivo' : null
  );

  constructor() {
    inject(CashService).current().subscribe({ next: (s) => this.cash.set(s), error: () => this.cash.set(null) });
    inject(BankAccountService).findAll().subscribe({
      next: (list) => {
        this.accounts.set(list);
        if (list.length === 1) {
          this.form.controls.bankAccountId.setValue(list[0].bankAccountId);
        }
      },
      error: () => this.accounts.set([]),
    });
  }

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    if (this.problem() || this.saving()) {
      return;
    }
    const v = this.form.getRawValue();
    this.saving.set(true);
    this.service
      .pay(this.purchase.purchaseId, {
        amount: Number(v.amount),
        method: v.method!,
        bankAccountId: v.method !== 'EFECTIVO' ? v.bankAccountId : null,
        fromCash: v.method === 'EFECTIVO' && !!v.fromCash,
        notes: blankToNull(v.notes),
      })
      .subscribe({
        next: (p) => {
          this.notify.success(p.status === 'PAGADA' ? 'Compra pagada' : 'Pago registrado');
          this.ref.close(p);
        },
        error: (err) => {
          this.saving.set(false);
          this.notify.error(errorMessage(err, 'No se pudo registrar el pago'), 6000);
        },
      });
  }
}
