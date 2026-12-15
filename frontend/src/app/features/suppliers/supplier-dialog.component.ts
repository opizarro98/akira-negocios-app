import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MAT_DIALOG_DATA, MatDialogRef } from '@angular/material/dialog';
import { TablerIconsModule } from 'angular-tabler-icons';
import { MaterialModule } from 'src/app/material.module';
import { errorMessage } from 'src/app/core/api/api-error';
import { NotificationService } from 'src/app/services/notification.service';
import { blankToNull } from 'src/app/shared/forms';
import { PersonFieldsComponent } from 'src/app/shared/person/person-fields.component';
import { buildPersonForm, patchPersonForm, toPersonRequest } from 'src/app/shared/person/person-form';
import { Supplier, SupplierService, hasTemporaryIdentification } from './supplier.service';

@Component({
  selector: 'app-supplier-dialog',
  imports: [ReactiveFormsModule, MaterialModule, TablerIconsModule, PersonFieldsComponent],
  template: `
    <h2 mat-dialog-title>{{ supplier ? 'Editar proveedor' : 'Nuevo proveedor' }}</h2>
    <form [formGroup]="form" (ngSubmit)="save()">
      <mat-dialog-content>
        @if (supplier?.missingData?.length) {
        <div class="bg-light-warning rounded p-16 m-b-16 d-flex align-items-center gap-12">
          <i-tabler name="alert-triangle" class="icon-20 d-flex text-warning"></i-tabler>
          <div class="f-s-14">
            <strong>Complete los datos del proveedor.</strong>
            Faltan: {{ supplier!.missingData.join(', ') }}.
          </div>
        </div>
        }
        <h5 class="f-s-16 f-w-600 m-b-12">Empresa</h5>
        <div class="row">
          <div class="col-12 col-md-6">
            <mat-form-field appearance="outline" class="w-100" color="primary">
              <mat-label>Nombre de la empresa</mat-label>
              <input matInput formControlName="companyName" maxlength="150" />
              @if (form.controls.companyName.hasError('required')) { <mat-error>Campo obligatorio</mat-error> }
            </mat-form-field>
          </div>
          <div class="col-6 col-md-3">
            <mat-form-field appearance="outline" class="w-100" color="primary">
              <mat-label>Dias de credito</mat-label>
              <input matInput type="number" formControlName="creditDays" min="0" />
              @if (form.controls.creditDays.hasError('min')) { <mat-error>No puede ser negativo</mat-error> }
            </mat-form-field>
          </div>
          <div class="col-6 col-md-3">
            <mat-form-field appearance="outline" class="w-100" color="primary">
              <mat-label>Condiciones de pago</mat-label>
              <input matInput formControlName="paymentTerms" maxlength="255" />
            </mat-form-field>
          </div>
        </div>
        <h5 class="f-s-16 f-w-600 m-b-12">Contacto (RUC o cedula)</h5>
        <app-person-fields [form]="form.controls.person" [lockIdentification]="!!supplier && !pendingIdentification" [showBirthDate]="false" />
      </mat-dialog-content>
      <mat-dialog-actions align="end">
        <button mat-button type="button" mat-dialog-close>Cancelar</button>
        <button mat-flat-button color="primary" type="submit" [disabled]="saving()">Guardar</button>
      </mat-dialog-actions>
    </form>
  `,
})
export class SupplierDialogComponent {
  readonly supplier = inject<Supplier | null>(MAT_DIALOG_DATA);
  private readonly ref = inject(MatDialogRef<SupplierDialogComponent>);
  private readonly service = inject(SupplierService);
  private readonly notify = inject(NotificationService);
  private readonly fb = inject(FormBuilder);
  readonly saving = signal(false);
  /** Proveedor creado con identificacion temporal: se debe ingresar el RUC o cedula real. */
  readonly pendingIdentification = !!this.supplier && hasTemporaryIdentification(this.supplier);

  readonly form = this.fb.nonNullable.group({
    person: buildPersonForm(this.fb),
    companyName: ['', [Validators.required, Validators.maxLength(150)]],
    paymentTerms: ['', Validators.maxLength(255)],
    creditDays: [0, [Validators.required, Validators.min(0)]],
  });

  constructor() {
    if (this.supplier) {
      patchPersonForm(this.form.controls.person, this.supplier.person);
      // Los marcadores provisionales no son datos reales: se dejan vacios para que el formulario los pida.
      if (this.pendingIdentification) {
        this.form.controls.person.controls.identification.setValue('');
      }
      if (this.supplier.missingData.includes('Nombre del contacto')) {
        this.form.controls.person.patchValue({ firstName: '', lastName: '' });
      }
      this.form.patchValue({
        companyName: this.supplier.companyName,
        paymentTerms: this.supplier.paymentTerms ?? '',
        creditDays: this.supplier.creditDays,
      });
    }
  }

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const v = this.form.getRawValue();
    const request = {
      person: toPersonRequest(this.form.controls.person),
      companyName: v.companyName.trim(),
      paymentTerms: blankToNull(v.paymentTerms),
      creditDays: v.creditDays,
    };
    const action = this.supplier
      ? this.service.update(this.supplier.supplierId, request)
      : this.service.create(request);
    this.saving.set(true);
    action.subscribe({
      next: (saved) => {
        this.notify.success(this.supplier ? 'Proveedor actualizado' : 'Proveedor registrado');
        this.ref.close(saved);
      },
      error: (err) => {
        this.saving.set(false);
        this.notify.error(errorMessage(err, 'No se pudo guardar el proveedor'));
      },
    });
  }
}
