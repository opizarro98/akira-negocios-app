import { Component, computed, input } from '@angular/core';
import { MaterialModule } from 'src/app/material.module';
import { CHART_COLORS, money } from './dashboard-charts';
import { TopProduct } from './dashboard.service';

/** Ranking de productos (estilo "Product Performance" de la plantilla), con barra de participacion. */
@Component({
  selector: 'app-top-products',
  imports: [MaterialModule],
  template: `
    <mat-card class="cardWithShadow dash-card">
      <mat-card-content>
        <mat-card-title>{{ title() }}</mat-card-title>
        <mat-card-subtitle class="m-t-4">{{ subtitle() }}</mat-card-subtitle>
        @if (products().length) {
          <div class="table-responsive m-t-16">
            <table mat-table [dataSource]="products()" class="w-100">
              <ng-container matColumnDef="product">
                <th mat-header-cell *matHeaderCellDef class="f-w-600 f-s-14 p-l-0">Producto</th>
                <td mat-cell *matCellDef="let p; let i = index" class="p-l-0">
                  <div class="d-flex align-items-center gap-12">
                    <span class="rank rounded-circle d-flex align-items-center justify-content-center f-s-14 f-w-600 bg-light-primary text-primary">{{ i + 1 }}</span>
                    <div style="min-width: 0">
                      <h6 class="f-s-14 f-w-600 m-0 text-truncate">{{ p.name }}</h6>
                      <span class="f-s-12 text-muted">{{ p.category }}</span>
                    </div>
                  </div>
                </td>
              </ng-container>
              <ng-container matColumnDef="quantity">
                <th mat-header-cell *matHeaderCellDef class="f-w-600 f-s-14">Unidades</th>
                <td mat-cell *matCellDef="let p" class="f-s-14">{{ p.quantity }}</td>
              </ng-container>
              <ng-container matColumnDef="share">
                <th mat-header-cell *matHeaderCellDef class="f-w-600 f-s-14">Participacion</th>
                <td mat-cell *matCellDef="let p">
                  <div class="dash-bar"><span [style.width.%]="share(p)" [style.background-color]="color"></span></div>
                </td>
              </ng-container>
              <ng-container matColumnDef="total">
                <th mat-header-cell *matHeaderCellDef class="f-w-600 f-s-14 text-right">Vendido</th>
                <td mat-cell *matCellDef="let p" class="f-s-14 f-w-600 text-right">{{ money(p.total) }}</td>
              </ng-container>
              <tr mat-header-row *matHeaderRowDef="columns"></tr>
              <tr mat-row *matRowDef="let row; columns: columns"></tr>
            </table>
          </div>
        } @else {
          <div class="dash-empty">Aun no hay ventas este mes</div>
        }
      </mat-card-content>
    </mat-card>
  `,
  styles: `.rank { width: 32px; height: 32px; flex-shrink: 0; }`,
})
export class TopProductsComponent {
  readonly products = input.required<TopProduct[]>();
  readonly title = input('Productos mas vendidos');
  readonly subtitle = input('Este mes');

  readonly columns = ['product', 'quantity', 'share', 'total'];
  readonly color = CHART_COLORS[0];
  readonly money = money;

  private readonly sum = computed(() => this.products().reduce((acc, p) => acc + p.total, 0));

  /** Porcentaje del total vendido entre los productos del ranking. */
  share(p: TopProduct): number {
    return this.sum() ? Math.round((p.total / this.sum()) * 100) : 0;
  }
}
