import { Component, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { MAT_DIALOG_DATA, MatDialog, MatDialogRef } from '@angular/material/dialog';
import { MaterialModule } from 'src/app/material.module';
import { AuthService } from 'src/app/core/auth/auth.service';
import { errorMessage } from 'src/app/core/api/api-error';
import { NotificationService } from 'src/app/services/notification.service';
import { CashService, CashSession } from './cash.service';
import { CashSummaryComponent } from './cash-summary.component';
import { CloseCashDialogComponent } from './close-cash-dialog.component';
import { TicketService } from '../sales/ticket/ticket.service';
import { loadTicketSettings } from '../sales/ticket/ticket-settings';

/** Detalle de una caja del historial. El administrador puede cerrar la caja abierta de otro usuario. */
@Component({
  selector: 'app-cash-detail-dialog',
  imports: [MaterialModule, DatePipe, CashSummaryComponent],
  template: `
    <h2 mat-dialog-title>Caja #{{ id }}</h2>
    <mat-dialog-content>
      @if (session(); as s) {
      <p class="f-s-14 m-t-0">
        <strong>{{ s.userFullName }}</strong> ({{ s.username }}) en {{ s.branchName }}.<br />
        Abierta el {{ s.openedAt | date: 'dd/MM/yyyy HH:mm' }}
        @if (s.closedAt) { y cerrada el {{ s.closedAt | date: 'dd/MM/yyyy HH:mm' }} por {{ s.closedBy }} }
        @else { <strong class="text-warning">(sigue abierta)</strong> }
      </p>
      <app-cash-summary [session]="s" />
      } @else {
      <mat-progress-bar mode="indeterminate"></mat-progress-bar>
      }
    </mat-dialog-content>
    <mat-dialog-actions align="end">
      @if (session()?.status === 'ABIERTA' && isAdmin && session()?.username !== auth.session()?.username) {
      <button mat-stroked-button color="warn" (click)="close()">Cerrar esta caja</button>
      }
      @if (session(); as s) {
      <button mat-stroked-button color="primary" (click)="tickets.printCashClose(s)">Imprimir</button>
      }
      <button mat-button mat-dialog-close>Salir</button>
    </mat-dialog-actions>
  `,
})
export class CashDetailDialogComponent {
  readonly id = inject<number>(MAT_DIALOG_DATA);
  readonly auth = inject(AuthService);
  private readonly service = inject(CashService);
  private readonly dialog = inject(MatDialog);
  private readonly ref = inject(MatDialogRef<CashDetailDialogComponent, boolean>);
  private readonly notify = inject(NotificationService);
  readonly tickets = inject(TicketService);
  readonly isAdmin = this.auth.hasAnyRole(['ADMINISTRADOR']);
  readonly session = signal<CashSession | null>(null);

  constructor() {
    this.service.findById(this.id).subscribe({
      next: (s) => this.session.set(s),
      error: (err) => {
        this.notify.error(errorMessage(err, 'No se pudo cargar la caja'));
        this.ref.close();
      },
    });
  }

  close(): void {
    this.dialog
      .open(CloseCashDialogComponent, { data: this.session(), width: '480px', maxWidth: '95vw' })
      .afterClosed()
      .subscribe((closed?: CashSession) => {
        if (closed) {
          this.session.set(closed);
          if (loadTicketSettings().autoPrint) {
            this.tickets.printCashClose(closed);
          }
          this.ref.close(true);
        }
      });
  }
}
