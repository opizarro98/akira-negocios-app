import { Component, inject, input } from '@angular/core';
import { DatePipe } from '@angular/common';
import { MatDialog } from '@angular/material/dialog';
import { MaterialModule } from 'src/app/material.module';
import { SaleDetailDialogComponent } from '../sales/sale-detail-dialog.component';
import { money } from './dashboard-charts';
import { RecentSale, SALE_STATUS_LABELS } from './dashboard.service';

/** Ultimas ventas como linea de tiempo (estilo "Recent Transactions" de la plantilla). */
@Component({
  selector: 'app-recent-sales',
  imports: [MaterialModule, DatePipe],
  template: `
    <mat-card class="cardWithShadow dash-card">
      <mat-card-content>
        <mat-card-title>{{ title() }}</mat-card-title>
        @if (sales().length) {
          <div class="timeline m-t-24">
            @for (s of sales(); track s.saleId) {
              <div class="timeline-item d-flex overflow-hidden">
                <div class="time text-right f-s-14">{{ s.date | date: (isToday(s.date) ? 'HH:mm' : 'dd/MM HH:mm') }}</div>
                <div class="point d-flex align-items-center">
                  <span class="timeline-badge m-y-8" [class]="badge(s.status)"></span>
                  <span class="timeline-border d-block"></span>
                </div>
                <div class="desc" style="min-width: 0">
                  <button type="button" class="sale-link f-s-14 f-w-600 lh-20" (click)="open(s.saleId)">
                    Venta #{{ s.saleId }} ·
                    <span [class.text-decoration-line-through]="s.status === 'ANULADA'">{{ money(s.total) }}</span>
                  </button>
                  <span class="d-block f-s-12 text-muted text-truncate">
                    {{ s.clientName ?? 'Consumidor final' }}@if (showSeller()) { · {{ s.seller }} }
                    @if (s.status !== 'PAID') { · {{ labels[s.status] }} }
                  </span>
                </div>
              </div>
            }
          </div>
        } @else {
          <div class="dash-empty">Todavia no hay ventas</div>
        }
      </mat-card-content>
    </mat-card>
  `,
  styles: `
    .sale-link { background: none; border: 0; padding: 0; cursor: pointer; color: var(--mat-sys-primary); font-family: inherit; text-align: left; }
    .sale-link:hover { text-decoration: underline; }
  `,
})
export class RecentSalesComponent {
  private readonly dialog = inject(MatDialog);

  readonly sales = input.required<RecentSale[]>();
  readonly title = input('Ultimas ventas');
  readonly showSeller = input(false);

  readonly money = money;
  readonly labels = SALE_STATUS_LABELS;

  badge(status: RecentSale['status']): string {
    return 'timeline-badge m-y-8 ' + (status === 'ANULADA' ? 'border-error' : status === 'CREDIT' ? 'border-warning' : 'border-primary');
  }

  isToday(iso: string): boolean {
    return iso.slice(0, 10) === new Date().toLocaleDateString('en-CA');
  }

  open(saleId: number): void {
    this.dialog.open(SaleDetailDialogComponent, { data: saleId, width: '720px', maxWidth: '95vw' });
  }
}
