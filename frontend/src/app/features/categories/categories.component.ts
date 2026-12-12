import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { TablerIconsModule } from 'angular-tabler-icons';
import { MaterialModule } from 'src/app/material.module';
import { AuthService } from 'src/app/core/auth/auth.service';
import { errorMessage } from 'src/app/core/api/api-error';
import { NotificationService } from 'src/app/services/notification.service';
import { Category, CategoryService } from './category.service';

/**
 * Pantalla de referencia para los CRUD: listado, alta, edicion y
 * desactivacion, con permisos por rol iguales a los del backend.
 */
@Component({
  selector: 'app-categories',
  imports: [ReactiveFormsModule, MaterialModule, TablerIconsModule],
  templateUrl: './categories.component.html',
})
export class CategoriesComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly service = inject(CategoryService);
  private readonly auth = inject(AuthService);
  private readonly notify = inject(NotificationService);

  readonly canEdit = this.auth.hasAnyRole(['ADMINISTRADOR', 'BODEGUERO']);
  readonly columns = this.canEdit ? ['name', 'status', 'actions'] : ['name', 'status'];

  readonly categories = signal<Category[]>([]);
  readonly loading = signal(false);
  readonly saving = signal(false);
  readonly includeInactive = signal(false);
  readonly editing = signal<Category | null>(null);

  readonly form = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.maxLength(100)]],
  });

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.service.findAll(this.includeInactive()).subscribe({
      next: (data) => {
        this.categories.set(data);
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        this.notify.error(errorMessage(err, 'No se pudieron cargar las categorias'));
      },
    });
  }

  toggleInactive(value: boolean): void {
    this.includeInactive.set(value);
    this.load();
  }

  edit(category: Category): void {
    this.editing.set(category);
    this.form.setValue({ name: category.name });
  }

  cancel(): void {
    this.editing.set(null);
    this.form.reset();
  }

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const current = this.editing();
    const request = this.form.getRawValue();
    const action = current ? this.service.update(current.categoryId, request) : this.service.create(request);
    this.saving.set(true);
    action.subscribe({
      next: () => {
        this.saving.set(false);
        this.notify.success(current ? 'Categoria actualizada' : 'Categoria creada');
        this.cancel();
        this.load();
      },
      error: (err) => {
        this.saving.set(false);
        this.notify.error(errorMessage(err, 'No se pudo guardar la categoria'));
      },
    });
  }

  deactivate(category: Category): void {
    if (!confirm(`Desactivar la categoria "${category.name}"?`)) {
      return;
    }
    this.service.delete(category.categoryId).subscribe({
      next: () => {
        this.notify.success('Categoria desactivada');
        this.load();
      },
      error: (err) => this.notify.error(errorMessage(err, 'No se pudo desactivar la categoria')),
    });
  }
}
