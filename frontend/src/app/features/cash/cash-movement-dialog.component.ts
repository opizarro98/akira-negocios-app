import { Component, inject, signal } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MAT_DIALOG_DATA, MatDialogRef } from '@angular/material/dialog';
import { MaterialModule } from 'src/app/material.module';
import { errorMessage } from 'src/app/core/api/api-error';
import { NotificationService } from 'src/app/services/notification.service';
import { CashMovementType, CashService, CashSession } from './cash.service';

export interface CashMovementDialogData {
  session: CashSession;
  type: CashMovementType;
}

const REASONS: Record<CashMovementType, string[]> = {
  INGRESO: ['Sencillo para cambio', 'Reposicion de fondo', 'Otro ingreso'],
  RETIRO: ['Pago a proveedor', 'Retiro de billetes (deposito)', 'Gasto de la tienda', 'Otro retiro'],
};

/** Ingreso o retiro de efectivo de la caja abierta. Devuelve la caja actualizada. */
@Component({
  selector: 'app-cash-movement-dialog',
  imports: [ReactiveFormsModule, MaterialModule, DecimalPipe],
  template: `
    <h2 mat-dialog-title>{{ form.controls.type.value === 'INGRESO' ? 'Ingreso' : 'Retiro' }} de efectivo</h2>
    <form [formGroup]="form" (ngSubmit)="save()">
      <mat-dialog-content>
        <p class="f-s-14 m-t-0">
          Efectivo en caja ahora: <strong>\${{ data.session.expectedCash | number: '1.2-2' }}</strong>
        </p>
        <mat-button-toggle-group formControlName="type" class="m-b-16">
          <mat-button-toggle value="INGRESO">Ingreso</mat-button-toggle>
          <mat-button-toggle value="RETIRO">Retiro</mat-button-toggle>
        </mat-button-toggle-group>
        <mat-form-field appearance="outline" class="w-100" color="primary">
          <mat-label>Monto</mat-label>
          <span matTextPrefix>$&nbsp;</span>
          <input matInput type="number" formControlName="amount" min="0.01" step="0.01" />
          @if (form.controls.amount.invalid) { <mat-error>Ingrese un monto mayor a 0</mat-error> }
        </mat-form-field>
        <mat-form-field appearance="outline" class="w-100" color="primary">
          <mat-label>Motivo</mat-label>
          <input matInput formControlName="reason" [matAutocomplete]="reasons" maxlength="255" />
          <mat-autocomplete #reasons="matAutocomplete">
            @for (r of reasonOptions(); track r) {
            <mat-option [value]="r">{{ r }}</mat-option>
            }
          </mat-autocomplete>
          @if (form.controls.reason.hasError('required')) { <mat-error>Indique el motivo</mat-error> }
        </mat-form-field>
        @if (form.controls.type.value === 'RETIRO' && (form.controls.amount.value ?? 0) > data.session.expectedCash) {
        <p class="text-error f-s-12 m-t-0">El retiro supera el efectivo en caja</p>
        }
      </mat-dialog-content>
      <mat-dialog-actions align="end">
        <button mat-button type="button" mat-dialog-close>Cancelar</button>
        <button mat-flat-button color="primary" type="submit" [disabled]="saving()">Registrar</button>
      </mat-dialog-actions>
    </form>
  `,
})
export class CashMovementDialogComponent {
  readonly data = inject<CashMovementDialogData>(MAT_DIALOG_DATA);
  private readonly ref = inject(MatDialogRef<CashMovementDialogComponent, CashSession>);
  private readonly service = inject(CashService);
  private readonly notify = inject(NotificationService);
  readonly saving = signal(false);
  readonly reasonOptions = signal(REASONS[this.data.type]);

  readonly form = inject(FormBuilder).group({
    type: [this.data.type, Validators.required],
    amount: [null as number | null, [Validators.required, Validators.min(0.01)]],
    reason: ['', [Validators.required, Validators.maxLength(255)]],
  });

  constructor() {
    this.form.controls.type.valueChanges.subscribe((type) => type && this.reasonOptions.set(REASONS[type]));
  }

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const v = this.form.getRawValue();
    this.saving.set(true);
    this.service.addMovement(this.data.session.cashSessionId, v.type!, Number(v.amount), v.reason!.trim()).subscribe({
      next: (session) => {
        this.notify.success(v.type === 'INGRESO' ? 'Ingreso registrado' : 'Retiro registrado');
        this.ref.close(session);
      },
      error: (err) => {
        this.saving.set(false);
        this.notify.error(errorMessage(err, 'No se pudo registrar el movimiento'));
      },
    });
  }
}
