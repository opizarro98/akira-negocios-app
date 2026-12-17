import { Component, computed, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { toSignal } from '@angular/core/rxjs-interop';
import { MAT_DIALOG_DATA, MatDialog, MatDialogRef } from '@angular/material/dialog';
import { TablerIconsModule } from 'angular-tabler-icons';
import { MaterialModule } from 'src/app/material.module';
import { errorMessage } from 'src/app/core/api/api-error';
import { NotificationService } from 'src/app/services/notification.service';
import { blankToNull } from 'src/app/shared/forms';
import { BankAccount, BankAccountService } from '../company/bank-account.service';
import { CashService, CashSession } from '../cash/cash.service';
import { OpenCashDialogComponent } from '../cash/open-cash-dialog.component';
import { PAYMENT_LABELS, PaymentMethod } from '../sales/sale.service';
import { TicketService } from '../sales/ticket/ticket.service';
import { ClientDebt, DebtService } from './debt.service';

/** Cobra un abono a una deuda con la caja abierta del usuario. Devuelve la deuda actualizada. */
@Component({
  selector: 'app-debt-payment-dialog',
  imports: [ReactiveFormsModule, MaterialModule, TablerIconsModule, DatePipe, DecimalPipe],
  template: `
    @if (done(); as d) {
    <h2 mat-dialog-title>Abono registrado</h2>
    <mat-dialog-content>
      <div class="text-center p-y-16">
        <div class="f-s-16">Abono de {{ d.clientName }}</div>
        <div class="f-s-30 f-w-600">\${{ lastAmount() | number: '1.2-2' }}</div>
        @if (d.status === 'PAGADO') {
        <p class="f-s-16 text-success f-w-600 m-t-12">Deuda cancelada</p>
        } @else {
        <p class="f-s-14 m-t-12">Saldo pendiente: <strong>\${{ d.pendingAmount | number: '1.2-2' }}</strong></p>
        }
      </div>
    </mat-dialog-content>
    <mat-dialog-actions align="end">
      <button mat-stroked-button color="primary" (click)="print()">
        <i-tabler name="printer" class="icon-18 m-r-4"></i-tabler> Imprimir comprobante
      </button>
      <button mat-flat-button color="primary" (click)="ref.close(d)">Listo</button>
    </mat-dialog-actions>
    } @else {
    <h2 mat-dialog-title>Abonar a la deuda</h2>
    <form [formGroup]="form" (ngSubmit)="save()">
      <mat-dialog-content>
        <p class="f-s-14 m-t-0">
          <strong>{{ debt.clientName }}</strong> ({{ debt.clientIdentification }})<br />
          @if (debt.saleId) { Venta #{{ debt.saleId }} del {{ debt.saleDate | date: 'dd/MM/yyyy' }} · }
          vence el {{ debt.dueDate | date: 'dd/MM/yyyy' }}
          @if (debt.overdue) { <strong class="text-error">(vencida)</strong> }<br />
          Saldo pendiente: <strong>\${{ debt.pendingAmount | number: '1.2-2' }}</strong>
        </p>
        @if (cash() === null) {
        <div class="bg-light-warning rounded p-16 m-b-16 d-flex align-items-center justify-content-between gap-12 flex-wrap">
          <span class="f-s-14">Para cobrar necesita su caja abierta.</span>
          <button mat-flat-button color="primary" type="button" (click)="openCash()">Abrir caja</button>
        </div>
        }
        <mat-form-field appearance="outline" class="w-100" color="primary">
          <mat-label>Monto del abono</mat-label>
          <span matTextPrefix>$&nbsp;</span>
          <input matInput type="number" formControlName="amount" min="0.01" step="0.01" cdkFocusInitial />
          <mat-hint>Maximo \${{ debt.pendingAmount | number: '1.2-2' }}</mat-hint>
          @if (form.controls.amount.invalid) { <mat-error>Entre $0.01 y el saldo pendiente</mat-error> }
        </mat-form-field>
        <mat-button-toggle-group formControlName="method" class="m-y-16 w-100">
          @for (m of methods; track m) { <mat-button-toggle class="flex-1" [value]="m">{{ labels[m] }}</mat-button-toggle> }
        </mat-button-toggle-group>
        @if (method() === 'TRANSFERENCIA' && accounts().length) {
        <mat-form-field appearance="outline" class="w-100" color="primary">
          <mat-label>Cuenta que recibe la transferencia</mat-label>
          <mat-select formControlName="bankAccountId">
            @for (a of accounts(); track a.bankAccountId) { <mat-option [value]="a.bankAccountId">{{ a.label }}</mat-option> }
          </mat-select>
        </mat-form-field>
        }
        <mat-form-field appearance="outline" class="w-100" color="primary">
          <mat-label>Observaciones (opcional)</mat-label>
          <input matInput formControlName="notes" maxlength="255" />
        </mat-form-field>
        @if (problem(); as p) { <p class="text-error f-s-13 m-0">{{ p }}</p> }
      </mat-dialog-content>
      <mat-dialog-actions align="end">
        <button mat-button type="button" mat-dialog-close>Cancelar</button>
        <button mat-flat-button color="primary" type="submit" [disabled]="saving() || !!problem()">Registrar abono</button>
      </mat-dialog-actions>
    </form>
    }
  `,
})
export class DebtPaymentDialogComponent {
  readonly debt = inject<ClientDebt>(MAT_DIALOG_DATA);
  readonly ref = inject(MatDialogRef<DebtPaymentDialogComponent, ClientDebt>);
  private readonly service = inject(DebtService);
  private readonly cashService = inject(CashService);
  private readonly tickets = inject(TicketService);
  private readonly dialog = inject(MatDialog);
  private readonly notify = inject(NotificationService);

  readonly methods = Object.keys(PAYMENT_LABELS) as PaymentMethod[];
  readonly labels = PAYMENT_LABELS;
  readonly saving = signal(false);
  readonly accounts = signal<BankAccount[]>([]);
  /** undefined mientras carga; null si no tiene caja abierta. */
  readonly cash = signal<CashSession | null | undefined>(undefined);
  readonly done = signal<ClientDebt | null>(null);
  readonly lastAmount = signal(0);

  readonly form = inject(FormBuilder).group({
    amount: [this.debt.pendingAmount as number | null, [Validators.required, Validators.min(0.01), Validators.max(this.debt.pendingAmount)]],
    method: ['EFECTIVO' as PaymentMethod, Validators.required],
    bankAccountId: [null as number | null],
    notes: ['', Validators.maxLength(255)],
  });
  readonly method = toSignal(this.form.controls.method.valueChanges, { initialValue: 'EFECTIVO' as PaymentMethod | null });
  private readonly accountId = toSignal(this.form.controls.bankAccountId.valueChanges, { initialValue: null as number | null });

  readonly problem = computed(() => {
    if (this.cash() === null) {
      return 'Abra su caja para cobrar el abono';
    }
    if (this.method() === 'TRANSFERENCIA' && this.accounts().length && this.accountId() == null) {
      return 'Elija la cuenta que recibe la transferencia';
    }
    return null;
  });

  constructor() {
    this.cashService.current().subscribe({ next: (s) => this.cash.set(s), error: () => this.cash.set(null) });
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

  openCash(): void {
    this.dialog
      .open(OpenCashDialogComponent, { width: '440px', maxWidth: '95vw' })
      .afterClosed()
      .subscribe((s?: CashSession) => s && this.cash.set(s));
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
      .pay(this.debt.clientDebtId, {
        amount: Number(v.amount),
        method: v.method!,
        bankAccountId: v.method === 'TRANSFERENCIA' ? v.bankAccountId : null,
        notes: blankToNull(v.notes),
      })
      .subscribe({
        next: (debt) => {
          this.saving.set(false);
          this.lastAmount.set(Number(v.amount));
          this.done.set(debt);
          this.ref.disableClose = true;
        },
        error: (err) => {
          this.saving.set(false);
          this.notify.error(errorMessage(err, 'No se pudo registrar el abono'), 6000);
        },
      });
  }

  print(): void {
    const debt = this.done();
    const payment = debt?.payments?.at(-1);
    if (debt && payment) {
      this.tickets.printDebtPayment(debt, payment);
    }
  }
}
