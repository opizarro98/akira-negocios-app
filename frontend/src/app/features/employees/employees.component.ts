import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { MatDialog } from '@angular/material/dialog';
import { TablerIconsModule } from 'angular-tabler-icons';
import { MaterialModule } from 'src/app/material.module';
import { AuthService } from 'src/app/core/auth/auth.service';
import { ROLE_LABELS, Role } from 'src/app/core/auth/auth.models';
import { errorMessage } from 'src/app/core/api/api-error';
import { NotificationService } from 'src/app/services/notification.service';
import { PasswordDialogComponent, PasswordDialogData } from 'src/app/shared/password/password-dialog.component';
import { fullName } from 'src/app/shared/person/person.models';
import { Employee, EmployeeService } from './employee.service';
import { EmployeeDialogComponent } from './employee-dialog.component';

@Component({
  selector: 'app-employees',
  imports: [MaterialModule, TablerIconsModule],
  template: `
    <mat-card class="cardWithShadow">
      <mat-card-content class="p-24">
        <div class="d-flex align-items-center justify-content-between flex-wrap gap-12 m-b-16">
          <h5 class="f-s-16 f-w-600 m-0">Empleados</h5>
          <div class="d-flex align-items-center gap-12 flex-wrap">
            <mat-slide-toggle [checked]="showInactive()" (change)="showInactive.set($event.checked)">
              Mostrar inactivos
            </mat-slide-toggle>
            <button mat-flat-button color="primary" (click)="open()">Registrar empleado</button>
          </div>
        </div>
        @if (loading()) { <mat-progress-bar mode="indeterminate"></mat-progress-bar> }
        <div class="table-responsive">
          <table mat-table [dataSource]="visible()" class="w-100">
            <ng-container matColumnDef="name">
              <th mat-header-cell *matHeaderCellDef>Empleado</th>
              <td mat-cell *matCellDef="let e">
                {{ fullName(e.person) }}
                <div class="f-s-12 text-muted">{{ e.person.identification }}{{ e.position ? ' · ' + e.position : '' }}</div>
              </td>
            </ng-container>
            <ng-container matColumnDef="user">
              <th mat-header-cell *matHeaderCellDef>Usuario</th>
              <td mat-cell *matCellDef="let e">
                {{ e.username || '-' }}
                <div class="f-s-12 text-muted">{{ roleText(e.roles) }}</div>
              </td>
            </ng-container>
            <ng-container matColumnDef="branch">
              <th mat-header-cell *matHeaderCellDef>Sucursal</th>
              <td mat-cell *matCellDef="let e">{{ e.branchName || '-' }}</td>
            </ng-container>
            <ng-container matColumnDef="status">
              <th mat-header-cell *matHeaderCellDef>Estado</th>
              <td mat-cell *matCellDef="let e">{{ e.active && e.status === 'ACTIVO' ? 'Activo' : 'Inactivo' }}</td>
            </ng-container>
            <ng-container matColumnDef="actions">
              <th mat-header-cell *matHeaderCellDef class="text-right">Acciones</th>
              <td mat-cell *matCellDef="let e" class="text-right">
                <button mat-icon-button matTooltip="Editar" (click)="open(e)">
                  <i-tabler name="edit" class="icon-18 d-flex"></i-tabler>
                </button>
                @if (e.username) {
                <button mat-icon-button matTooltip="Restablecer contrasena" (click)="resetPassword(e)">
                  <i-tabler name="key" class="icon-18 d-flex"></i-tabler>
                </button>
                }
                @if (e.active && e.username !== me) {
                <button mat-icon-button matTooltip="Desactivar" (click)="deactivate(e)">
                  <i-tabler name="trash" class="icon-18 d-flex"></i-tabler>
                </button>
                }
              </td>
            </ng-container>
            <tr mat-header-row *matHeaderRowDef="columns"></tr>
            <tr mat-row *matRowDef="let row; columns: columns"></tr>
            <tr class="mat-row" *matNoDataRow>
              <td class="mat-cell p-16 text-muted" [attr.colspan]="columns.length">
                {{ loading() ? 'Cargando...' : 'No hay empleados registrados' }}
              </td>
            </tr>
          </table>
        </div>
      </mat-card-content>
    </mat-card>
  `,
})
export class EmployeesComponent implements OnInit {
  private readonly service = inject(EmployeeService);
  private readonly dialog = inject(MatDialog);
  private readonly notify = inject(NotificationService);

  readonly me = inject(AuthService).session()?.username;
  readonly columns = ['name', 'user', 'branch', 'status', 'actions'];
  readonly fullName = fullName;

  readonly employees = signal<Employee[]>([]);
  readonly showInactive = signal(false);
  readonly loading = signal(false);
  readonly visible = computed(() =>
    this.showInactive() ? this.employees() : this.employees().filter((e) => e.active)
  );

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.service.findAll().subscribe({
      next: (data) => {
        this.employees.set(data);
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        this.notify.error(errorMessage(err, 'No se pudieron cargar los empleados'));
      },
    });
  }

  roleText(roles: Role[]): string {
    return roles.map((r) => ROLE_LABELS[r]).join(', ');
  }

  open(employee: Employee | null = null): void {
    this.dialog
      .open(EmployeeDialogComponent, { data: employee, width: '820px', maxWidth: '95vw' })
      .afterClosed()
      .subscribe((saved) => saved && this.load());
  }

  resetPassword(employee: Employee): void {
    const data: PasswordDialogData = {
      title: `Nueva contrasena para ${employee.username}`,
      askCurrent: false,
      submit: (_current, newPassword) => this.service.resetPassword(employee.employeeId, newPassword),
    };
    this.dialog.open(PasswordDialogComponent, { data, width: '420px', maxWidth: '95vw' });
  }

  deactivate(employee: Employee): void {
    if (!confirm(`Desactivar a ${fullName(employee.person)}? Ya no podra iniciar sesion.`)) {
      return;
    }
    this.service.deactivate(employee.employeeId).subscribe({
      next: () => {
        this.notify.success('Empleado desactivado');
        this.load();
      },
      error: (err) => this.notify.error(errorMessage(err, 'No se pudo desactivar el empleado')),
    });
  }
}
