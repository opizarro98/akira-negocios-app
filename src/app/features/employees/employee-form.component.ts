import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MaterialModule } from 'src/app/material.module';
import { ROLE_LABELS, Role } from 'src/app/core/auth/auth.models';
import { errorMessage } from 'src/app/core/api/api-error';
import { NotificationService } from 'src/app/services/notification.service';
import { EmployeeRequest, EmployeeService, EmployeeStatus } from './employee.service';

/** Convierte una fecha del datepicker a yyyy-MM-dd sin desfase de zona horaria. */
function toIsoDate(value: Date | null): string | null {
  if (!value) {
    return null;
  }
  const month = String(value.getMonth() + 1).padStart(2, '0');
  const day = String(value.getDate()).padStart(2, '0');
  return `${value.getFullYear()}-${month}-${day}`;
}

/** Convierte cadenas vacias en null para no enviar "" al backend. */
function blankToNull(value: string | null | undefined): string | null {
  return value && value.trim() ? value.trim() : null;
}

@Component({
  selector: 'app-employee-form',
  imports: [ReactiveFormsModule, MaterialModule],
  templateUrl: './employee-form.component.html',
})
export class EmployeeFormComponent {
  private readonly fb = inject(FormBuilder);
  private readonly service = inject(EmployeeService);
  private readonly notify = inject(NotificationService);

  readonly roleOptions = Object.entries(ROLE_LABELS) as [Role, string][];
  readonly statusOptions: EmployeeStatus[] = ['ACTIVO', 'INACTIVO'];
  readonly saving = signal(false);

  readonly form = this.fb.group({
    identification: ['', [Validators.required, Validators.maxLength(15)]],
    firstName: ['', [Validators.required, Validators.maxLength(50)]],
    middleName: ['', Validators.maxLength(50)],
    lastName: ['', [Validators.required, Validators.maxLength(50)]],
    secondLastName: ['', Validators.maxLength(50)],
    landlinePhone: ['', Validators.pattern(/^\d{6,10}$/)],
    mobilePhone: ['', Validators.pattern(/^\d{10}$/)],
    email: ['', [Validators.email, Validators.maxLength(100)]],
    address: ['', Validators.maxLength(150)],
    birthDate: [null as Date | null],
    position: ['', Validators.maxLength(100)],
    salary: [null as number | null, Validators.min(0)],
    hireDate: [new Date() as Date | null, Validators.required],
    status: ['ACTIVO' as EmployeeStatus, Validators.required],
    username: ['', [Validators.required, Validators.minLength(4), Validators.maxLength(50)]],
    password: ['', [Validators.required, Validators.minLength(8)]],
    roles: [['VENDEDOR'] as Role[], Validators.required],
  });

  checkIdentification(): void {
    const control = this.form.controls.identification;
    const identification = control.value?.trim();
    if (!identification) {
      return;
    }
    this.service.personExists(identification).subscribe({
      next: (exists) => {
        if (exists) {
          control.setErrors({ alreadyExists: true });
          this.notify.warn('Ya existe una persona registrada con esa identificacion');
        }
      },
    });
  }

  submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.notify.error('Revise los campos marcados');
      return;
    }
    const v = this.form.getRawValue();
    const request: EmployeeRequest = {
      person: {
        identification: v.identification!.trim(),
        firstName: v.firstName!.trim(),
        middleName: blankToNull(v.middleName),
        lastName: v.lastName!.trim(),
        secondLastName: blankToNull(v.secondLastName),
        landlinePhone: blankToNull(v.landlinePhone),
        mobilePhone: blankToNull(v.mobilePhone),
        email: blankToNull(v.email),
        address: blankToNull(v.address),
        birthDate: toIsoDate(v.birthDate),
      },
      position: blankToNull(v.position),
      salary: v.salary,
      hireDate: toIsoDate(v.hireDate)!,
      status: v.status!,
      username: v.username!.trim(),
      password: v.password!,
      roles: v.roles!,
    };
    this.saving.set(true);
    this.service.create(request).subscribe({
      next: (employee) => {
        this.saving.set(false);
        this.notify.success(`Empleado registrado. Usuario: ${employee.username}`);
        this.form.reset({ hireDate: new Date(), status: 'ACTIVO', roles: ['VENDEDOR'] });
      },
      error: (err) => {
        this.saving.set(false);
        this.notify.error(errorMessage(err, 'No se pudo registrar el empleado'));
      },
    });
  }
}
