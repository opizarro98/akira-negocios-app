import { Component, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { MatDialog } from '@angular/material/dialog';
import { PageEvent } from '@angular/material/paginator';
import { TablerIconsModule } from 'angular-tabler-icons';
import { MaterialModule } from 'src/app/material.module';
import { AuthService } from 'src/app/core/auth/auth.service';
import { errorMessage } from 'src/app/core/api/api-error';
import { NotificationService } from 'src/app/services/notification.service';
import { toIsoDate } from 'src/app/shared/forms';
import { Branch, CompanyService } from '../company/company.service';
import { CashMovementType, CashService, CashSession, CashSessionSummary } from './cash.service';
import { CashSummaryComponent } from './cash-summary.component';
import { CashMovementDialogComponent } from './cash-movement-dialog.component';
import { CashDetailDialogComponent } from './cash-detail-dialog.component';
import { CloseCashDialogComponent } from './close-cash-dialog.component';
import { OpenCashDialogComponent } from './open-cash-dialog.component';
import { TicketService } from '../sales/ticket/ticket.service';
import { loadTicketSettings } from '../sales/ticket/ticket-settings';

/** Caja por turno: la caja abierta del usuario y el historial de cajas. */
@Component({
  selector: 'app-cash',
  imports: [MaterialModule, TablerIconsModule, RouterLink, DatePipe, DecimalPipe, CashSummaryComponent],
  templateUrl: './cash.component.html',
})
export class CashComponent {
  private readonly service = inject(CashService);
  private readonly dialog = inject(MatDialog);
  private readonly notify = inject(NotificationService);
  readonly tickets = inject(TicketService);
  readonly isAdmin = inject(AuthService).hasAnyRole(['ADMINISTRADOR']);

  /** undefined mientras carga; null si el usuario no tiene caja abierta. */
  readonly current = signal<CashSession | null | undefined>(undefined);

  // Historial
  readonly columns = ['cashSessionId', 'openedAt', 'user', 'branch', 'status', 'expected', 'difference'];
  readonly branches = signal<Branch[]>([]);
  readonly branchId = signal<number | null>(null);
  readonly from = signal<Date>(new Date());
  readonly to = signal<Date>(new Date());
  pendingFrom: Date | null = null;
  readonly history = signal<CashSessionSummary[]>([]);
  readonly total = signal(0);
  readonly pageIndex = signal(0);
  readonly pageSize = signal(20);
  readonly loading = signal(false);

  constructor() {
    this.loadCurrent();
    if (this.isAdmin) {
      inject(CompanyService).branches().subscribe((list) => this.branches.set(list));
    }
    this.loadHistory();
  }

  loadCurrent(): void {
    this.service.current().subscribe({
      next: (s) => this.current.set(s),
      error: (err) => {
        this.current.set(null);
        this.notify.error(errorMessage(err, 'No se pudo cargar la caja'));
      },
    });
  }

  open(): void {
    this.dialog
      .open(OpenCashDialogComponent, { width: '440px', maxWidth: '95vw' })
      .afterClosed()
      .subscribe((s?: CashSession) => {
        if (s) {
          this.current.set(s);
          this.loadHistory();
        }
      });
  }

  movement(type: CashMovementType): void {
    this.dialog
      .open(CashMovementDialogComponent, { data: { session: this.current(), type }, width: '440px', maxWidth: '95vw' })
      .afterClosed()
      .subscribe((s?: CashSession) => s && this.current.set(s));
  }

  close(): void {
    this.dialog
      .open(CloseCashDialogComponent, { data: this.current(), width: '480px', maxWidth: '95vw' })
      .afterClosed()
      .subscribe((closed?: CashSession) => {
        if (closed) {
          this.current.set(null);
          this.loadHistory();
          if (loadTicketSettings().autoPrint) {
            this.tickets.printCashClose(closed);
          }
          this.detail(closed.cashSessionId);
        }
      });
  }

  // ---- historial ----

  changeBranch(id: number | null): void {
    this.branchId.set(id);
    this.reloadHistory();
  }

  changeDates(from: Date | null, to: Date | null): void {
    if (!from || !to) {
      return;
    }
    this.from.set(from);
    this.to.set(to);
    this.pendingFrom = null;
    this.reloadHistory();
  }

  reloadHistory(): void {
    this.pageIndex.set(0);
    this.loadHistory();
  }

  loadHistory(): void {
    this.loading.set(true);
    this.service
      .search(this.branchId(), toIsoDate(this.from()), toIsoDate(this.to()), this.pageIndex(), this.pageSize())
      .subscribe({
        next: (page) => {
          this.history.set(page.content);
          this.total.set(page.totalElements);
          this.loading.set(false);
        },
        error: (err) => {
          this.loading.set(false);
          this.notify.error(errorMessage(err, 'No se pudo cargar el historial de cajas'));
        },
      });
  }

  changePage(event: PageEvent): void {
    this.pageIndex.set(event.pageIndex);
    this.pageSize.set(event.pageSize);
    this.loadHistory();
  }

  detail(id: number): void {
    this.dialog
      .open(CashDetailDialogComponent, { data: id, width: '720px', maxWidth: '95vw' })
      .afterClosed()
      .subscribe((changed?: boolean) => changed && this.loadHistory());
  }
}
