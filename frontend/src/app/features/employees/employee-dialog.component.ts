import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MAT_DIALOG_DATA, MatDialogRef } from '@angular/material/dialog';
import { MaterialModule } from 'src/app/material.module';
import { ROLE_LABELS, Role } from 'src/app/core/auth/auth.models';
import { errorMessage } from 'src/app/core/api/api-error';
import { NotificationService } from 'src/app/services/notification.service';
import { blankToNull, fromIsoDate, toIsoDate } from 'src/app/shared/forms';
import { PersonFieldsComponent } from 'src/app/shared/person/person-fields.component';
import { buildPersonForm, patchPersonForm, toPersonRequest } from 'src/app/shared/person/person-form';
import { Branch, CompanyService } from '../company/company.service';
import { Employee, EmployeeService, EmployeeStatus } from './employee.service';

@Component({
  selector: 'app-employee-dialog',
  imports: [ReactiveFormsModule, MaterialModule, PersonFieldsComponent],
  templateUrl: './employee-dialog.component.html',
})
export class EmployeeDialogComponent {
  readonly employee = inject<Employee | null>(MAT_DIALOG_DATA);
  private readonly ref = inject(MatDialogRef<EmployeeDialogComponent>);
  private readonly service = inject(EmployeeService);
  private readonly notify = inject(NotificationService);
  private readonly fb = inject(FormBuilder);

  readonly roleOptions = Object.entries(ROLE_LABELS) as [Role, string][];
  readonly statusOptions: EmployeeStatus[] = ['ACTIVO', 'INACTIVO'];
  readonly branches = signal<Branch[]>([]);
  readonly saving = signal(false);

  readonly form = this.fb.group({
    person: buildPersonForm(this.fb),
    position: ['', Validators.maxLength(100)],
    salary: [null as number | null, Validators.min(0)],
    hireDate: [new Date() as Date | null, Validators.required],
    status: ['ACTIVO' as EmployeeStatus, Validators.required],
    branchId: [null as number | null],
    // Solo al crear: al editar se quitan los validadores.
    username: ['', [Validators.required, Validators.minLength(4), Validators.maxLength(50)]],
    password: ['', [Validators.required, Validators.minLength(8)]],
    roles: [['VENDEDOR'] as Role[], Validators.required],
  });

  constructor() {
    inject(CompanyService)
      .branches()
      .subscribe((data) => this.branches.set(data));
    const e = this.employee;
    if (e) {
      patchPersonForm(this.form.controls.person, e.person);
      this.form.patchValue({
        position: e.position ?? '',
        salary: e.salary,
        hireDate: fromIsoDate(e.hireDate),
        status: e.status,
        branchId: e.branchId,
        roles: e.roles,
      });
      for (const name of ['username', 'password'] as const) {
        this.form.controls[name].clearValidators();
        this.form.controls[name].updateValueAndValidity();
      }
    }
  }

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.notify.error('Revise los campos marcados');
      return;
    }
    const v = this.form.getRawValue();
    const data = {
      person: toPersonRequest(this.form.controls.person),
      position: blankToNull(v.position),
      salary: v.salary,
      hireDate: toIsoDate(v.hireDate)!,
      status: v.status!,
      branchId: v.branchId,
      roles: v.roles!,
    };
    const action = this.employee
      ? this.service.update(this.employee.employeeId, data)
      : this.service.create({ ...data, username: v.username!.trim(), password: v.password! });
    this.saving.set(true);
    action.subscribe({
      next: (saved) => {
        this.notify.success(this.employee ? 'Empleado actualizado' : `Empleado registrado. Usuario: ${saved.username}`);
        this.ref.close(saved);
      },
      error: (err) => {
        this.saving.set(false);
        this.notify.error(errorMessage(err, 'No se pudo guardar el empleado'));
      },
    });
  }
}
