import { Component, inject, signal } from '@angular/core';
import { AbstractControl, FormBuilder, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
import { MAT_DIALOG_DATA, MatDialogRef } from '@angular/material/dialog';
import { Observable } from 'rxjs';
import { MaterialModule } from 'src/app/material.module';
import { errorMessage } from 'src/app/core/api/api-error';
import { NotificationService } from 'src/app/services/notification.service';

export interface PasswordDialogData {
  title: string;
  /** Pide la contrasena actual (cambio propio) o no (restablecer por el admin). */
  askCurrent: boolean;
  submit: (currentPassword: string, newPassword: string) => Observable<unknown>;
}

function matchPasswords(group: AbstractControl): ValidationErrors | null {
  const { newPassword, confirm } = group.value as { newPassword: string; confirm: string };
  return newPassword && confirm && newPassword !== confirm ? { mismatch: true } : null;
}

/** Dialogo reutilizable para cambiar o restablecer contrasenas. */
@Component({
  selector: 'app-password-dialog',
  imports: [ReactiveFormsModule, MaterialModule],
  template: `
    <h2 mat-dialog-title>{{ data.title }}</h2>
    <form [formGroup]="form" (ngSubmit)="save()">
      <mat-dialog-content>
        @if (data.askCurrent) {
        <mat-form-field appearance="outline" class="w-100" color="primary">
          <mat-label>Contrasena actual</mat-label>
          <input matInput type="password" formControlName="currentPassword" autocomplete="current-password" />
        </mat-form-field>
        }
        <mat-form-field appearance="outline" class="w-100" color="primary">
          <mat-label>Nueva contrasena</mat-label>
          <input matInput type="password" formControlName="newPassword" autocomplete="new-password" />
          @if (form.controls.newPassword.hasError('minlength')) { <mat-error>Minimo 8 caracteres</mat-error> }
        </mat-form-field>
        <mat-form-field appearance="outline" class="w-100" color="primary">
          <mat-label>Repita la nueva contrasena</mat-label>
          <input matInput type="password" formControlName="confirm" autocomplete="new-password" />
        </mat-form-field>
        @if (form.hasError('mismatch')) { <p class="text-error f-s-12 m-t-0">Las contrasenas no coinciden</p> }
      </mat-dialog-content>
      <mat-dialog-actions align="end">
        <button mat-button type="button" mat-dialog-close>Cancelar</button>
        <button mat-flat-button color="primary" type="submit" [disabled]="saving()">Guardar</button>
      </mat-dialog-actions>
    </form>
  `,
})
export class PasswordDialogComponent {
  readonly data = inject<PasswordDialogData>(MAT_DIALOG_DATA);
  private readonly ref = inject(MatDialogRef<PasswordDialogComponent>);
  private readonly notify = inject(NotificationService);
  readonly saving = signal(false);

  readonly form = inject(FormBuilder).nonNullable.group(
    {
      currentPassword: ['', this.data.askCurrent ? Validators.required : []],
      newPassword: ['', [Validators.required, Validators.minLength(8)]],
      confirm: ['', Validators.required],
    },
    { validators: matchPasswords }
  );

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const v = this.form.getRawValue();
    this.saving.set(true);
    this.data.submit(v.currentPassword, v.newPassword).subscribe({
      next: () => {
        this.notify.success('Contrasena actualizada');
        this.ref.close(true);
      },
      error: (err) => {
        this.saving.set(false);
        this.notify.error(errorMessage(err, 'No se pudo cambiar la contrasena'));
      },
    });
  }
}
