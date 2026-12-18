import { Component, DestroyRef, OnInit, computed, inject, input, signal } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { FormGroup, ReactiveFormsModule } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { MaterialModule } from 'src/app/material.module';
import { BankAccount } from '../company/bank-account.service';
import { CashSession } from '../cash/cash.service';
import { PAYMENT_LABELS, PaymentMethod } from '../sales/sale.service';

/**
 * De donde sale el pago al proveedor: forma de pago, cuenta de la empresa (si no es efectivo) y,
 * en efectivo, si sale de la caja abierta. Usa los controles method, bankAccountId y fromCash del form.
 */
@Component({
  selector: 'app-payment-source',
  imports: [ReactiveFormsModule, MaterialModule, DecimalPipe],
  template: `
    <ng-container [formGroup]="form()">
      <mat-button-toggle-group formControlName="method" class="methods m-b-16" aria-label="Forma de pago">
        @for (m of methods; track m) { <mat-button-toggle [value]="m">{{ labels[m] }}</mat-button-toggle> }
      </mat-button-toggle-group>
      @if (method() === 'EFECTIVO') {
      <mat-checkbox formControlName="fromCash" color="primary">Sale del efectivo de mi caja</mat-checkbox>
      @if (fromCash()) {
      <div class="f-s-14 m-b-16 p-x-8" [class.text-error]="cash() === null || short()">
        @if (cash() === undefined) { Revisando su caja... }
        @else if (cash() === null) { No tiene una caja abierta. Abra su caja en Caja o desmarque esta opcion. }
        @else {
        Se registra como retiro de su caja en {{ cash()!.branchName }}
        (disponible \${{ cash()!.expectedCash | number: '1.2-2' }}).
        @if (short()) { No alcanza el efectivo. }
        }
      </div>
      } @else {
      <p class="f-s-14 text-muted m-t-0 p-x-8">Pagado con efectivo de otro lado (no toca la caja).</p>
      }
      } @else if (accounts().length) {
      <mat-form-field appearance="outline" class="w-100" color="primary">
        <mat-label>Cuenta de donde sale el pago (opcional)</mat-label>
        <mat-select formControlName="bankAccountId">
          <mat-option [value]="null">Sin indicar</mat-option>
          @for (a of accounts(); track a.bankAccountId) { <mat-option [value]="a.bankAccountId">{{ a.label }}</mat-option> }
        </mat-select>
      </mat-form-field>
      }
    </ng-container>
  `,
  styles: `
    :host { display: block; }
    .methods { display: grid; grid-template-columns: repeat(auto-fit, minmax(118px, 1fr)); width: 100%; }
  `,
})
export class PaymentSourceComponent implements OnInit {
  private readonly destroyRef = inject(DestroyRef);
  readonly form = input.required<FormGroup>();
  readonly accounts = input<BankAccount[]>([]);
  /** undefined mientras carga; null si no tiene caja abierta. */
  readonly cash = input<CashSession | null | undefined>(undefined);
  readonly amount = input(0);
  readonly methods = Object.keys(PAYMENT_LABELS) as PaymentMethod[];
  readonly labels = PAYMENT_LABELS;

  readonly method = signal<PaymentMethod | null>(null);
  readonly fromCash = signal(false);
  readonly short = computed(() => {
    const c = this.cash();
    return !!c && this.amount() > c.expectedCash + 0.0001;
  });

  ngOnInit(): void {
    const form = this.form();
    const sync = () => {
      this.method.set(form.controls['method'].value);
      this.fromCash.set(!!form.controls['fromCash'].value);
    };
    sync();
    form.valueChanges.pipe(takeUntilDestroyed(this.destroyRef)).subscribe(sync);
  }
}
