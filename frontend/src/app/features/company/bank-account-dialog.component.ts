import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MAT_DIALOG_DATA, MatDialogRef } from '@angular/material/dialog';
import { MaterialModule } from 'src/app/material.module';
import { errorMessage } from 'src/app/core/api/api-error';
import { NotificationService } from 'src/app/services/notification.service';
import { blankToNull } from 'src/app/shared/forms';
import { Bank, BankAccount, BankAccountService, BankAccountType } from './bank-account.service';

@Component({
  selector: 'app-bank-account-dialog',
  imports: [ReactiveFormsModule, MaterialModule],
  template: `
    <h2 mat-dialog-title>{{ account ? 'Editar cuenta' : 'Nueva cuenta bancaria' }}</h2>
    <form [formGroup]="form" (ngSubmit)="save()">
      <mat-dialog-content>
        <mat-form-field appearance="outline" class="w-100" color="primary">
          <mat-label>Banco</mat-label>
          <mat-select formControlName="bankId">
            @for (b of banks(); track b.bankId) { <mat-option [value]="b.bankId">{{ b.name }}</mat-option> }
          </mat-select>
          @if (form.controls.bankId.hasError('required')) { <mat-error>Elija el banco</mat-error> }
        </mat-form-field>
        <mat-button-toggle-group formControlName="type" class="m-b-16">
          <mat-button-toggle value="AHORROS">Ahorros</mat-button-toggle>
          <mat-button-toggle value="CORRIENTE">Corriente</mat-button-toggle>
        </mat-button-toggle-group>
        <mat-form-field appearance="outline" class="w-100" color="primary">
          <mat-label>Numero de cuenta</mat-label>
          <input matInput formControlName="accountNumber" maxlength="25" inputmode="numeric" />
          @if (form.controls.accountNumber.invalid) { <mat-error>Solo numeros y guiones (4 a 25)</mat-error> }
        </mat-form-field>
        <mat-form-field appearance="outline" class="w-100" color="primary">
          <mat-label>Titular (opcional)</mat-label>
          <input matInput formControlName="holderName" maxlength="100" />
        </mat-form-field>
      </mat-dialog-content>
      <mat-dialog-actions align="end">
        <button mat-button type="button" mat-dialog-close>Cancelar</button>
        <button mat-flat-button color="primary" type="submit" [disabled]="saving()">Guardar</button>
      </mat-dialog-actions>
    </form>
  `,
})
export class BankAccountDialogComponent {
  readonly account = inject<BankAccount | null>(MAT_DIALOG_DATA);
  private readonly ref = inject(MatDialogRef<BankAccountDialogComponent>);
  private readonly service = inject(BankAccountService);
  private readonly notify = inject(NotificationService);
  readonly saving = signal(false);
  readonly banks = signal<Bank[]>([]);

  readonly form = inject(FormBuilder).nonNullable.group({
    bankId: [this.account?.bankId ?? (null as number | null), Validators.required],
    type: [this.account?.type ?? ('AHORROS' as BankAccountType), Validators.required],
    accountNumber: [this.account?.accountNumber ?? '', [Validators.required, Validators.pattern(/^[0-9-]{4,25}$/)]],
    holderName: [this.account?.holderName ?? '', Validators.maxLength(100)],
  });

  constructor() {
    this.service.banks().subscribe({
      next: (list) => this.banks.set(list),
      error: (err) => this.notify.error(errorMessage(err, 'No se pudieron cargar los bancos')),
    });
  }

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const v = this.form.getRawValue();
    const request = { bankId: v.bankId!, type: v.type, accountNumber: v.accountNumber.trim(), holderName: blankToNull(v.holderName) };
    const action = this.account ? this.service.update(this.account.bankAccountId, request) : this.service.create(request);
    this.saving.set(true);
    action.subscribe({
      next: (saved) => {
        this.notify.success('Cuenta guardada');
        this.ref.close(saved);
      },
      error: (err) => {
        this.saving.set(false);
        this.notify.error(errorMessage(err, 'No se pudo guardar la cuenta'));
      },
    });
  }
}
