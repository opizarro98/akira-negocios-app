import { Component, computed, inject, signal } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { toSignal } from '@angular/core/rxjs-interop';
import { MAT_DIALOG_DATA, MatDialogRef } from '@angular/material/dialog';
import { MaterialModule } from 'src/app/material.module';
import { errorMessage } from 'src/app/core/api/api-error';
import { NotificationService } from 'src/app/services/notification.service';
import { blankToNull } from 'src/app/shared/forms';
import { CashService, CashSession } from './cash.service';

/** Cierre con arqueo: el usuario ve el esperado, cuenta el efectivo y se guarda la diferencia. */
@Component({
  selector: 'app-close-cash-dialog',
  imports: [ReactiveFormsModule, MaterialModule, DecimalPipe],
  template: `
    <h2 mat-dialog-title>Cerrar caja</h2>
    <form [formGroup]="form" (ngSubmit)="save()">
      <mat-dialog-content>
        <p class="f-s-14 m-t-0">
          Caja de <strong>{{ data.userFullName }}</strong> en {{ data.branchName }}.
        </p>
        <table class="w-100 f-s-14 m-b-16 arqueo">
          <tr><td>Fondo inicial</td><td class="text-right">\${{ data.openingAmount | number: '1.2-2' }}</td></tr>
          <tr><td>+ Ventas en efectivo</td><td class="text-right">\${{ data.cashSales | number: '1.2-2' }}</td></tr>
          <tr><td>+ Abonos en efectivo</td><td class="text-right">\${{ data.debtPaymentsCash | number: '1.2-2' }}</td></tr>
          <tr><td>+ Ingresos</td><td class="text-right">\${{ data.cashIncome | number: '1.2-2' }}</td></tr>
          <tr><td>- Retiros</td><td class="text-right">\${{ data.cashWithdrawals | number: '1.2-2' }}</td></tr>
          <tr class="f-w-600"><td>Efectivo esperado</td><td class="text-right">\${{ data.expectedCash | number: '1.2-2' }}</td></tr>
        </table>
        <mat-form-field appearance="outline" class="w-100" color="primary">
          <mat-label>Efectivo contado</mat-label>
          <span matTextPrefix>$&nbsp;</span>
          <input matInput type="number" formControlName="countedCash" min="0" step="0.01" cdkFocusInitial />
          @if (form.controls.countedCash.invalid) { <mat-error>Ingrese el efectivo contado</mat-error> }
        </mat-form-field>
        @if (difference(); as d) {
        <p class="f-s-14 m-t-0" [class.text-error]="d < 0" [class.text-success]="d > 0">
          {{ d < 0 ? 'Faltante' : 'Sobrante' }}: <strong>\${{ (d < 0 ? -d : d) | number: '1.2-2' }}</strong>
        </p>
        } @else if (difference() === 0) {
        <p class="f-s-14 m-t-0 text-success"><strong>La caja cuadra.</strong></p>
        }
        <mat-form-field appearance="outline" class="w-100" color="primary">
          <mat-label>Observaciones</mat-label>
          <textarea matInput formControlName="notes" rows="2" maxlength="255"
            placeholder="Por ejemplo, el motivo de un faltante"></textarea>
        </mat-form-field>
        <p class="f-s-12 text-muted m-0">
          Tarjeta, transferencias y QR no se cuentan en el arqueo; se ven en el resumen de la caja.
        </p>
      </mat-dialog-content>
      <mat-dialog-actions align="end">
        <button mat-button type="button" mat-dialog-close>Cancelar</button>
        <button mat-flat-button color="warn" type="submit" [disabled]="saving()">Cerrar caja</button>
      </mat-dialog-actions>
    </form>
  `,
  styles: `.arqueo td { padding: 4px 0; } .arqueo tr:last-child td { border-top: 1px solid rgba(0,0,0,.12); padding-top: 8px; }`,
})
export class CloseCashDialogComponent {
  readonly data = inject<CashSession>(MAT_DIALOG_DATA);
  private readonly ref = inject(MatDialogRef<CloseCashDialogComponent, CashSession>);
  private readonly service = inject(CashService);
  private readonly notify = inject(NotificationService);
  readonly saving = signal(false);

  readonly form = inject(FormBuilder).group({
    countedCash: [null as number | null, [Validators.required, Validators.min(0)]],
    notes: ['', Validators.maxLength(255)],
  });

  private readonly counted = toSignal(this.form.controls.countedCash.valueChanges, { initialValue: null });

  /** Contado menos esperado, en dolares con 2 decimales; null mientras no se ingresa el conteo. */
  readonly difference = computed(() => {
    const counted = this.counted();
    if (counted == null || (counted as unknown) === '') {
      return null;
    }
    return Math.round((Number(counted) - this.data.expectedCash) * 100) / 100;
  });

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const v = this.form.getRawValue();
    const d = this.difference() ?? 0;
    if (d !== 0 && !v.notes?.trim()
      && !confirm(`Hay un ${d < 0 ? 'faltante' : 'sobrante'} de $${Math.abs(d).toFixed(2)}. Cerrar la caja de todas formas?`)) {
      return;
    }
    this.saving.set(true);
    this.service.close(this.data.cashSessionId, Number(v.countedCash), blankToNull(v.notes)).subscribe({
      next: (session) => {
        this.notify.success('Caja cerrada');
        this.ref.close(session);
      },
      error: (err) => {
        this.saving.set(false);
        this.notify.error(errorMessage(err, 'No se pudo cerrar la caja'));
      },
    });
  }
}
