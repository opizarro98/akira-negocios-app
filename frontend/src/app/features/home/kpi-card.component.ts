import { Component, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TablerIconsModule } from 'angular-tabler-icons';
import { MaterialModule } from 'src/app/material.module';

export type KpiTone = 'primary' | 'secondary' | 'success' | 'warning' | 'error';

/**
 * Indicador del tablero: icono en circulo de color, valor grande y una linea de contexto.
 * delta muestra la variacion porcentual contra el periodo anterior (deltaLabel dice contra cual);
 * deltaGoodWhenDown invierte el color para indicadores donde bajar es bueno.
 */
@Component({
  selector: 'app-kpi-card',
  imports: [MaterialModule, TablerIconsModule, RouterLink],
  template: `
    <mat-card class="cardWithShadow dash-card">
      <mat-card-content class="p-24">
        <div class="d-flex align-items-start">
          <div class="flex-1-auto" style="min-width: 0">
            <span class="f-s-14 text-muted">{{ label() }}</span>
            <h4 class="f-s-24 f-w-600 m-t-8 m-b-0 text-truncate">{{ value() }}</h4>
          </div>
          <span class="dash-kpi-icon rounded-circle d-flex align-items-center justify-content-center bg-light-{{ tone() }} text-{{ tone() }}">
            <i-tabler [name]="icon()" class="icon-22 d-flex"></i-tabler>
          </span>
        </div>
        <div class="d-flex align-items-center flex-wrap gap-6 m-t-12 f-s-14">
          @if (delta() !== null && delta() !== undefined) {
            @let up = delta()! >= 0;
            @let good = deltaGoodWhenDown() ? !up : up;
            <span class="dash-kpi-delta rounded d-inline-flex align-items-center f-w-600 {{ good ? 'bg-light-success text-success' : 'bg-light-error text-error' }}">
              <i-tabler [name]="up ? 'arrow-up-right' : 'arrow-down-right'" class="icon-14 d-flex"></i-tabler>
              {{ up ? '+' : '' }}{{ delta() }}%
            </span>
            <span class="text-muted">{{ deltaLabel() }}</span>
          } @else if (hint()) {
            <span class="text-muted">{{ hint() }}</span>
          }
          @if (link()) {
            <a [routerLink]="link()" class="m-l-auto text-primary text-decoration-none f-w-600">{{ linkText() }}</a>
          }
        </div>
      </mat-card-content>
    </mat-card>
  `,
})
export class KpiCardComponent {
  readonly label = input.required<string>();
  readonly value = input.required<string>();
  readonly icon = input.required<string>();
  readonly tone = input<KpiTone>('primary');
  readonly hint = input<string>('');
  readonly delta = input<number | null>(null);
  readonly deltaLabel = input<string>('');
  readonly deltaGoodWhenDown = input(false);
  readonly link = input<string>('');
  readonly linkText = input<string>('Ver');
}
