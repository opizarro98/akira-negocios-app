import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MAT_DIALOG_DATA, MatDialogRef } from '@angular/material/dialog';
import { MaterialModule } from 'src/app/material.module';
import { errorMessage } from 'src/app/core/api/api-error';
import { NotificationService } from 'src/app/services/notification.service';
import { InventoryService, MovementType, StockItem } from './inventory.service';

export interface MovementDialogData {
  branchId: number;
  branchName: string;
  item: StockItem;
  type: MovementType;
}

const REASONS: Record<MovementType, string[]> = {
  ENTRADA: ['Compra a proveedor', 'Devolucion de cliente', 'Ajuste por conteo', 'Stock inicial'],
  SALIDA: ['Producto danado', 'Producto vencido', 'Ajuste por conteo', 'Consumo interno'],
};

/** Registra una entrada o salida manual de stock en una sucursal. */
@Component({
  selector: 'app-movement-dialog',
  imports: [ReactiveFormsModule, MaterialModule],
  template: `
    <h2 mat-dialog-title>{{ form.controls.type.value === 'ENTRADA' ? 'Entrada' : 'Salida' }} de stock</h2>
    <form [formGroup]="form" (ngSubmit)="save()">
      <mat-dialog-content>
        <p class="f-s-14 m-t-0">
          <strong>{{ data.item.productName }}</strong> en {{ data.branchName }}.
          Stock actual: <strong>{{ data.item.stock }}</strong>
        </p>
        <mat-button-toggle-group formControlName="type" class="m-b-16">
          <mat-button-toggle value="ENTRADA">Entrada</mat-button-toggle>
          <mat-button-toggle value="SALIDA">Salida</mat-button-toggle>
        </mat-button-toggle-group>
        <mat-form-field appearance="outline" class="w-100" color="primary">
          <mat-label>Cantidad</mat-label>
          <input matInput type="number" formControlName="quantity" min="1" step="1" />
          @if (form.controls.quantity.invalid) { <mat-error>Entero mayor a 0</mat-error> }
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
        @if (form.controls.type.value === 'SALIDA' && (form.controls.quantity.value ?? 0) > data.item.stock) {
        <p class="text-error f-s-12 m-t-0">La cantidad supera el stock disponible</p>
        }
      </mat-dialog-content>
      <mat-dialog-actions align="end">
        <button mat-button type="button" mat-dialog-close>Cancelar</button>
        <button mat-flat-button color="primary" type="submit" [disabled]="saving()">Registrar</button>
      </mat-dialog-actions>
    </form>
  `,
})
export class MovementDialogComponent {
  readonly data = inject<MovementDialogData>(MAT_DIALOG_DATA);
  private readonly ref = inject(MatDialogRef<MovementDialogComponent>);
  private readonly service = inject(InventoryService);
  private readonly notify = inject(NotificationService);
  readonly saving = signal(false);
  readonly reasonOptions = signal(REASONS[this.data.type]);

  readonly form = inject(FormBuilder).group({
    type: [this.data.type, Validators.required],
    quantity: [null as number | null, [Validators.required, Validators.min(1), Validators.pattern(/^\d+$/)]],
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
    this.service
      .register({
        branchId: this.data.branchId,
        productId: this.data.item.productId,
        type: v.type!,
        quantity: v.quantity!,
        reason: v.reason!.trim(),
      })
      .subscribe({
        next: (movement) => {
          this.notify.success(`Movimiento registrado. Stock: ${movement.stockAfter}`);
          this.ref.close(movement);
        },
        error: (err) => {
          this.saving.set(false);
          this.notify.error(errorMessage(err, 'No se pudo registrar el movimiento'));
        },
      });
  }
}
