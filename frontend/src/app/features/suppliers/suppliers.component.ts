import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { MatDialog } from '@angular/material/dialog';
import { TablerIconsModule } from 'angular-tabler-icons';
import { MaterialModule } from 'src/app/material.module';
import { AuthService } from 'src/app/core/auth/auth.service';
import { errorMessage } from 'src/app/core/api/api-error';
import { NotificationService } from 'src/app/services/notification.service';
import { fullName } from 'src/app/shared/person/person.models';
import { Supplier, SupplierService } from './supplier.service';
import { SupplierDialogComponent } from './supplier-dialog.component';

@Component({
  selector: 'app-suppliers',
  imports: [MaterialModule, TablerIconsModule],
  template: `
    <mat-card class="cardWithShadow">
      <mat-card-content class="p-24">
        <div class="d-flex align-items-center justify-content-between flex-wrap gap-12 m-b-16">
          <h5 class="f-s-16 f-w-600 m-0">Proveedores</h5>
          <div class="d-flex align-items-center gap-12 flex-wrap">
            <mat-slide-toggle [checked]="includeInactive()" (change)="toggleInactive($event.checked)">
              Mostrar inactivos
            </mat-slide-toggle>
            @if (canEdit) {
            <button mat-flat-button color="primary" (click)="open()">Nuevo proveedor</button>
            }
          </div>
        </div>
        <mat-form-field appearance="outline" class="w-100" color="primary">
          <mat-label>Filtrar por empresa, RUC o contacto</mat-label>
          <input matInput (input)="filter.set($any($event.target).value)" autocomplete="off" />
        </mat-form-field>
        @if (incomplete().length) {
        <div class="bg-light-warning rounded p-16 m-b-16 d-flex align-items-center gap-12 flex-wrap">
          <i-tabler name="alert-triangle" class="icon-20 d-flex text-warning"></i-tabler>
          <div class="f-s-14 flex-1">
            <strong>{{ incomplete().length }} {{ incomplete().length === 1 ? 'proveedor tiene' : 'proveedores tienen' }}
              datos incompletos.</strong>
            Se crearon al importar productos o les falta informacion de contacto. Complete sus datos con el boton editar.
          </div>
          <mat-slide-toggle [checked]="onlyIncomplete()" (change)="onlyIncomplete.set($event.checked)">
            Ver solo incompletos
          </mat-slide-toggle>
        </div>
        }
        @if (loading()) { <mat-progress-bar mode="indeterminate"></mat-progress-bar> }
        <div class="table-responsive">
          <table mat-table [dataSource]="filtered()" class="w-100">
            <ng-container matColumnDef="company">
              <th mat-header-cell *matHeaderCellDef>Empresa</th>
              <td mat-cell *matCellDef="let s">
                <div class="d-flex align-items-center gap-8">
                  {{ s.companyName }}
                  @if (s.missingData.length) {
                  <i-tabler name="alert-triangle" class="icon-18 d-flex text-warning"
                    [matTooltip]="'Faltan: ' + s.missingData.join(', ')"></i-tabler>
                  }
                </div>
                @if (s.missingData.length) {
                <div class="f-s-12 text-warning">Faltan: {{ s.missingData.join(', ') }}</div>
                } @else {
                <div class="f-s-12 text-muted">{{ s.person.identification }}</div>
                }
              </td>
            </ng-container>
            <ng-container matColumnDef="contact">
              <th mat-header-cell *matHeaderCellDef>Contacto</th>
              <td mat-cell *matCellDef="let s">
                {{ fullName(s.person) }}
                <div class="f-s-12 text-muted">{{ s.person.mobilePhone || s.person.landlinePhone || '' }}</div>
              </td>
            </ng-container>
            <ng-container matColumnDef="credit">
              <th mat-header-cell *matHeaderCellDef>Credito</th>
              <td mat-cell *matCellDef="let s">{{ s.creditDays ? s.creditDays + ' dias' : 'Contado' }}</td>
            </ng-container>
            <ng-container matColumnDef="status">
              <th mat-header-cell *matHeaderCellDef>Estado</th>
              <td mat-cell *matCellDef="let s">{{ s.active ? 'Activo' : 'Inactivo' }}</td>
            </ng-container>
            <ng-container matColumnDef="actions">
              <th mat-header-cell *matHeaderCellDef class="text-right">Acciones</th>
              <td mat-cell *matCellDef="let s" class="text-right">
                @if (canEdit) {
                <button mat-icon-button [matTooltip]="s.missingData.length ? 'Completar datos' : 'Editar'" (click)="open(s)">
                  <i-tabler name="edit" class="icon-18 d-flex"></i-tabler>
                </button>
                @if (s.active) {
                <button mat-icon-button matTooltip="Desactivar" (click)="deactivate(s)">
                  <i-tabler name="trash" class="icon-18 d-flex"></i-tabler>
                </button>
                }
                }
              </td>
            </ng-container>
            <tr mat-header-row *matHeaderRowDef="columns"></tr>
            <tr mat-row *matRowDef="let row; columns: columns"></tr>
            <tr class="mat-row" *matNoDataRow>
              <td class="mat-cell p-16 text-muted" [attr.colspan]="columns.length">
                {{ loading() ? 'Cargando...' : 'No hay proveedores' }}
              </td>
            </tr>
          </table>
        </div>
      </mat-card-content>
    </mat-card>
  `,
})
export class SuppliersComponent implements OnInit {
  private readonly service = inject(SupplierService);
  private readonly dialog = inject(MatDialog);
  private readonly notify = inject(NotificationService);

  readonly canEdit = inject(AuthService).hasAnyRole(['ADMINISTRADOR', 'BODEGUERO']);
  readonly columns = ['company', 'contact', 'credit', 'status', 'actions'];
  readonly fullName = fullName;

  readonly suppliers = signal<Supplier[]>([]);
  readonly filter = signal('');
  readonly includeInactive = signal(false);
  readonly loading = signal(false);
  readonly onlyIncomplete = signal(false);

  /** Proveedores activos con datos pendientes de completar. */
  readonly incomplete = computed(() => this.suppliers().filter((s) => s.active && s.missingData.length));

  readonly filtered = computed(() => {
    const term = this.filter().trim().toLowerCase();
    const base = this.onlyIncomplete() ? this.incomplete() : this.suppliers();
    if (!term) {
      return base;
    }
    return base.filter((s) =>
      [s.companyName, s.person.identification, fullName(s.person)].some((v) => v.toLowerCase().includes(term))
    );
  });

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.service.findAll(this.includeInactive()).subscribe({
      next: (data) => {
        this.suppliers.set(data);
        if (!data.some((s) => s.active && s.missingData.length)) {
          this.onlyIncomplete.set(false);
        }
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        this.notify.error(errorMessage(err, 'No se pudieron cargar los proveedores'));
      },
    });
  }

  toggleInactive(value: boolean): void {
    this.includeInactive.set(value);
    this.load();
  }

  open(supplier: Supplier | null = null): void {
    this.dialog
      .open(SupplierDialogComponent, { data: supplier, width: '760px', maxWidth: '95vw' })
      .afterClosed()
      .subscribe((saved) => saved && this.load());
  }

  deactivate(supplier: Supplier): void {
    if (!confirm(`Desactivar al proveedor ${supplier.companyName}?`)) {
      return;
    }
    this.service.delete(supplier.supplierId).subscribe({
      next: () => {
        this.notify.success('Proveedor desactivado');
        this.load();
      },
      error: (err) => this.notify.error(errorMessage(err, 'No se pudo desactivar el proveedor')),
    });
  }
}
