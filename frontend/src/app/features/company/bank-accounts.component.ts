import { Component, inject, signal } from '@angular/core';
import { MatDialog } from '@angular/material/dialog';
import { TablerIconsModule } from 'angular-tabler-icons';
import { MaterialModule } from 'src/app/material.module';
import { errorMessage } from 'src/app/core/api/api-error';
import { NotificationService } from 'src/app/services/notification.service';
import { BankAccount, BankAccountService } from './bank-account.service';
import { BankAccountDialogComponent } from './bank-account-dialog.component';

/** Cuentas bancarias de la empresa: se eligen al cobrar con transferencia. */
@Component({
  selector: 'app-bank-accounts',
  imports: [MaterialModule, TablerIconsModule],
  template: `
    <mat-card class="cardWithShadow">
      <mat-card-content class="p-24">
        <div class="d-flex align-items-center justify-content-between flex-wrap gap-12 m-b-8">
          <h5 class="f-s-16 f-w-600 m-0">Cuentas bancarias</h5>
          <div class="d-flex align-items-center gap-12">
            <mat-slide-toggle [checked]="includeInactive()" (change)="includeInactive.set($event.checked); load()">
              Mostrar desactivadas
            </mat-slide-toggle>
            <button mat-flat-button color="primary" (click)="open()">Nueva cuenta</button>
          </div>
        </div>
        <p class="f-s-14 text-muted m-t-0">Al cobrar con transferencia se elige a cual de estas cuentas llego el dinero.</p>
        <table mat-table [dataSource]="accounts()" class="w-100">
          <ng-container matColumnDef="bank">
            <th mat-header-cell *matHeaderCellDef>Banco</th>
            <td mat-cell *matCellDef="let a">{{ a.bankName }}</td>
          </ng-container>
          <ng-container matColumnDef="number">
            <th mat-header-cell *matHeaderCellDef>Cuenta</th>
            <td mat-cell *matCellDef="let a">
              {{ a.type === 'AHORROS' ? 'Ahorros' : 'Corriente' }} {{ a.accountNumber }}
              @if (a.holderName) { <div class="f-s-12 text-muted">{{ a.holderName }}</div> }
            </td>
          </ng-container>
          <ng-container matColumnDef="status">
            <th mat-header-cell *matHeaderCellDef>Estado</th>
            <td mat-cell *matCellDef="let a">{{ a.active ? 'Activa' : 'Desactivada' }}</td>
          </ng-container>
          <ng-container matColumnDef="actions">
            <th mat-header-cell *matHeaderCellDef class="text-right">Acciones</th>
            <td mat-cell *matCellDef="let a" class="text-right">
              <button mat-icon-button [matTooltip]="a.active ? 'Editar' : 'Editar y reactivar'" (click)="open(a)">
                <i-tabler name="edit" class="icon-18 d-flex"></i-tabler>
              </button>
              @if (a.active) {
              <button mat-icon-button matTooltip="Desactivar" (click)="deactivate(a)">
                <i-tabler name="trash" class="icon-18 d-flex"></i-tabler>
              </button>
              }
            </td>
          </ng-container>
          <tr mat-header-row *matHeaderRowDef="columns"></tr>
          <tr mat-row *matRowDef="let row; columns: columns"></tr>
          <tr class="mat-row" *matNoDataRow>
            <td class="mat-cell p-16 text-muted" [attr.colspan]="columns.length">No hay cuentas registradas</td>
          </tr>
        </table>
      </mat-card-content>
    </mat-card>
  `,
})
export class BankAccountsComponent {
  private readonly service = inject(BankAccountService);
  private readonly dialog = inject(MatDialog);
  private readonly notify = inject(NotificationService);
  readonly columns = ['bank', 'number', 'status', 'actions'];
  readonly accounts = signal<BankAccount[]>([]);
  readonly includeInactive = signal(false);

  constructor() {
    this.load();
  }

  load(): void {
    this.service.findAll(this.includeInactive()).subscribe({
      next: (list) => this.accounts.set(list),
      error: (err) => this.notify.error(errorMessage(err, 'No se pudieron cargar las cuentas')),
    });
  }

  open(account: BankAccount | null = null): void {
    this.dialog
      .open(BankAccountDialogComponent, { data: account, width: '460px', maxWidth: '95vw' })
      .afterClosed()
      .subscribe((saved) => saved && this.load());
  }

  deactivate(account: BankAccount): void {
    if (!confirm(`Desactivar la cuenta ${account.label}?`)) {
      return;
    }
    this.service.delete(account.bankAccountId).subscribe({
      next: () => {
        this.notify.success('Cuenta desactivada');
        this.load();
      },
      error: (err) => this.notify.error(errorMessage(err, 'No se pudo desactivar la cuenta')),
    });
  }
}
