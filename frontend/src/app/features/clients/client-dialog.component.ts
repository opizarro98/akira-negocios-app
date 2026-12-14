import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MAT_DIALOG_DATA, MatDialogRef } from '@angular/material/dialog';
import { MaterialModule } from 'src/app/material.module';
import { errorMessage } from 'src/app/core/api/api-error';
import { NotificationService } from 'src/app/services/notification.service';
import { PersonFieldsComponent } from 'src/app/shared/person/person-fields.component';
import { buildPersonForm, patchPersonForm, toPersonRequest } from 'src/app/shared/person/person-form';
import { Client, ClientService } from './client.service';

@Component({
  selector: 'app-client-dialog',
  imports: [ReactiveFormsModule, MaterialModule, PersonFieldsComponent],
  template: `
    <h2 mat-dialog-title>{{ client ? 'Editar cliente' : 'Nuevo cliente' }}</h2>
    <form [formGroup]="form" (ngSubmit)="save()">
      <mat-dialog-content>
        <app-person-fields [form]="form.controls.person" [lockIdentification]="!!client" />
        <div class="row">
          <div class="col-12 col-md-6">
            <mat-form-field appearance="outline" class="w-100" color="primary">
              <mat-label>Limite de credito (USD)</mat-label>
              <input matInput type="number" formControlName="creditLimit" min="0" />
              <mat-hint>Vacio si no compra a credito</mat-hint>
              @if (form.controls.creditLimit.hasError('min')) { <mat-error>No puede ser negativo</mat-error> }
            </mat-form-field>
          </div>
        </div>
      </mat-dialog-content>
      <mat-dialog-actions align="end">
        <button mat-button type="button" mat-dialog-close>Cancelar</button>
        <button mat-flat-button color="primary" type="submit" [disabled]="saving()">Guardar</button>
      </mat-dialog-actions>
    </form>
  `,
})
export class ClientDialogComponent {
  readonly client = inject<Client | null>(MAT_DIALOG_DATA);
  private readonly ref = inject(MatDialogRef<ClientDialogComponent>);
  private readonly service = inject(ClientService);
  private readonly notify = inject(NotificationService);
  private readonly fb = inject(FormBuilder);
  readonly saving = signal(false);

  readonly form = this.fb.group({
    person: buildPersonForm(this.fb),
    creditLimit: this.fb.control<number | null>(null, Validators.min(0)),
  });

  constructor() {
    if (this.client) {
      patchPersonForm(this.form.controls.person, this.client.person);
      this.form.controls.creditLimit.setValue(this.client.creditLimit);
    }
  }

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const request = {
      person: toPersonRequest(this.form.controls.person),
      creditLimit: this.form.controls.creditLimit.value,
    };
    const action = this.client
      ? this.service.update(this.client.clientId, request)
      : this.service.create(request);
    this.saving.set(true);
    action.subscribe({
      next: (saved) => {
        this.notify.success(this.client ? 'Cliente actualizado' : 'Cliente registrado');
        this.ref.close(saved);
      },
      error: (err) => {
        this.saving.set(false);
        this.notify.error(errorMessage(err, 'No se pudo guardar el cliente'));
      },
    });
  }
}
