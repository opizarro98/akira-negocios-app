import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatDialogRef } from '@angular/material/dialog';
import { MaterialModule } from 'src/app/material.module';
import { AuthService } from 'src/app/core/auth/auth.service';
import { errorMessage } from 'src/app/core/api/api-error';
import { NotificationService } from 'src/app/services/notification.service';
import { Branch, CompanyService } from '../company/company.service';
import { CashService, CashSession } from './cash.service';

const BRANCH_KEY = 'akira_branch';

/** Abre la caja del usuario con un fondo inicial. Devuelve la caja abierta. */
@Component({
  selector: 'app-open-cash-dialog',
  imports: [ReactiveFormsModule, MaterialModule],
  template: `
    <h2 mat-dialog-title>Abrir caja</h2>
    <form [formGroup]="form" (ngSubmit)="save()">
      <mat-dialog-content>
        <p class="f-s-14 m-t-0">
          Cuente el efectivo con el que empieza el turno (el sencillo para dar cambio). Si no tiene, deje 0.
        </p>
        @if (fixedBranch) {
        <p class="f-s-14">Sucursal: <strong>{{ auth.session()?.branchName }}</strong></p>
        } @else {
        <mat-form-field appearance="outline" class="w-100" color="primary">
          <mat-label>Sucursal</mat-label>
          <mat-select formControlName="branchId">
            @for (b of branches(); track b.branchId) {
            <mat-option [value]="b.branchId">{{ b.name }}</mat-option>
            }
          </mat-select>
          @if (form.controls.branchId.hasError('required')) { <mat-error>Elija la sucursal</mat-error> }
        </mat-form-field>
        }
        <mat-form-field appearance="outline" class="w-100" color="primary">
          <mat-label>Fondo inicial</mat-label>
          <span matTextPrefix>$&nbsp;</span>
          <input matInput type="number" formControlName="openingAmount" min="0" step="0.01" />
          @if (form.controls.openingAmount.invalid) { <mat-error>Ingrese un valor de 0 o mas</mat-error> }
        </mat-form-field>
      </mat-dialog-content>
      <mat-dialog-actions align="end">
        <button mat-button type="button" mat-dialog-close>Cancelar</button>
        <button mat-flat-button color="primary" type="submit" [disabled]="saving()">Abrir caja</button>
      </mat-dialog-actions>
    </form>
  `,
})
export class OpenCashDialogComponent {
  readonly auth = inject(AuthService);
  private readonly ref = inject(MatDialogRef<OpenCashDialogComponent, CashSession>);
  private readonly service = inject(CashService);
  private readonly notify = inject(NotificationService);
  readonly saving = signal(false);
  readonly branches = signal<Branch[]>([]);
  readonly fixedBranch = this.auth.session()?.branchId != null && !this.auth.hasAnyRole(['ADMINISTRADOR']);

  readonly form = inject(FormBuilder).group({
    branchId: [this.initialBranch(), Validators.required],
    openingAmount: [0 as number | null, [Validators.required, Validators.min(0)]],
  });

  constructor() {
    if (!this.fixedBranch) {
      inject(CompanyService)
        .branches()
        .subscribe((list) => {
          this.branches.set(list);
          const current = this.form.controls.branchId.value;
          if (!list.some((b) => b.branchId === current)) {
            this.form.controls.branchId.setValue(list.length === 1 ? list[0].branchId : null);
          }
        });
    }
  }

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const { branchId, openingAmount } = this.form.getRawValue();
    this.saving.set(true);
    this.service.open(branchId!, Number(openingAmount)).subscribe({
      next: (session) => {
        localStorage.setItem(BRANCH_KEY, String(session.branchId));
        this.notify.success(`Caja abierta en ${session.branchName}`);
        this.ref.close(session);
      },
      error: (err) => {
        this.saving.set(false);
        this.notify.error(errorMessage(err, 'No se pudo abrir la caja'));
      },
    });
  }

  private initialBranch(): number | null {
    const session = this.auth.session();
    if (this.fixedBranch) {
      return session!.branchId;
    }
    const saved = Number(localStorage.getItem(BRANCH_KEY));
    return saved > 0 ? saved : session?.branchId ?? null;
  }
}
