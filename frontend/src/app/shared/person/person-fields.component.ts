import { Component, input } from '@angular/core';
import { ReactiveFormsModule } from '@angular/forms';
import { MaterialModule } from 'src/app/material.module';
import { PersonForm } from './person-form';

/**
 * Campos de datos personales, comunes a clientes, proveedores y empleados.
 * La identificacion queda bloqueada al editar (el backend no permite cambiarla).
 */
@Component({
  selector: 'app-person-fields',
  imports: [ReactiveFormsModule, MaterialModule],
  template: `
    <div class="row" [formGroup]="form()">
      <div class="col-12 col-md-6">
        <mat-form-field appearance="outline" class="w-100" color="primary">
          <mat-label>Cedula / RUC / Pasaporte</mat-label>
          <input matInput formControlName="identification" maxlength="15" [readonly]="lockIdentification()" />
          @if (lockIdentification()) { <mat-hint>No se puede modificar</mat-hint> }
          @if (form().controls.identification.hasError('required')) { <mat-error>Campo obligatorio</mat-error> }
        </mat-form-field>
      </div>
      <div class="col-12 col-md-6">
        <mat-form-field appearance="outline" class="w-100" color="primary">
          <mat-label>Correo electronico</mat-label>
          <input matInput type="email" formControlName="email" />
          @if (form().controls.email.hasError('email')) { <mat-error>Correo invalido</mat-error> }
        </mat-form-field>
      </div>
      <div class="col-12 col-md-6">
        <mat-form-field appearance="outline" class="w-100" color="primary">
          <mat-label>Primer nombre</mat-label>
          <input matInput formControlName="firstName" />
          @if (form().controls.firstName.hasError('required')) { <mat-error>Campo obligatorio</mat-error> }
        </mat-form-field>
      </div>
      <div class="col-12 col-md-6">
        <mat-form-field appearance="outline" class="w-100" color="primary">
          <mat-label>Segundo nombre</mat-label>
          <input matInput formControlName="middleName" />
        </mat-form-field>
      </div>
      <div class="col-12 col-md-6">
        <mat-form-field appearance="outline" class="w-100" color="primary">
          <mat-label>Primer apellido</mat-label>
          <input matInput formControlName="lastName" />
          @if (form().controls.lastName.hasError('required')) { <mat-error>Campo obligatorio</mat-error> }
        </mat-form-field>
      </div>
      <div class="col-12 col-md-6">
        <mat-form-field appearance="outline" class="w-100" color="primary">
          <mat-label>Segundo apellido</mat-label>
          <input matInput formControlName="secondLastName" />
        </mat-form-field>
      </div>
      <div class="col-12 col-md-6">
        <mat-form-field appearance="outline" class="w-100" color="primary">
          <mat-label>Celular</mat-label>
          <input matInput formControlName="mobilePhone" maxlength="10" />
          @if (form().controls.mobilePhone.hasError('pattern')) { <mat-error>Debe tener 10 digitos</mat-error> }
        </mat-form-field>
      </div>
      <div class="col-12 col-md-6">
        <mat-form-field appearance="outline" class="w-100" color="primary">
          <mat-label>Telefono convencional</mat-label>
          <input matInput formControlName="landlinePhone" maxlength="10" />
          @if (form().controls.landlinePhone.hasError('pattern')) { <mat-error>Telefono invalido</mat-error> }
        </mat-form-field>
      </div>
      <div class="col-12 col-md-6">
        <mat-form-field appearance="outline" class="w-100" color="primary">
          <mat-label>Direccion</mat-label>
          <input matInput formControlName="address" maxlength="150" />
        </mat-form-field>
      </div>
      @if (showBirthDate()) {
      <div class="col-12 col-md-6">
        <mat-form-field appearance="outline" class="w-100" color="primary">
          <mat-label>Fecha de nacimiento</mat-label>
          <input matInput [matDatepicker]="birthPicker" formControlName="birthDate" />
          <mat-datepicker-toggle matSuffix [for]="birthPicker"></mat-datepicker-toggle>
          <mat-datepicker #birthPicker></mat-datepicker>
        </mat-form-field>
      </div>
      }
    </div>
  `,
})
export class PersonFieldsComponent {
  readonly form = input.required<PersonForm>();
  readonly lockIdentification = input(false);
  readonly showBirthDate = input(true);
}
