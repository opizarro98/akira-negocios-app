import { Component, input } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { MaterialModule } from 'src/app/material.module';
import { CashSession } from './cash.service';

/** Resumen de un turno de caja: arqueo de efectivo, otras formas de pago y movimientos. */
@Component({
  selector: 'app-cash-summary',
  imports: [MaterialModule, DatePipe, DecimalPipe],
  template: `
    @let s = session();
    <div class="row">
      <div class="col-12 col-md-6 m-b-16">
        <h6 class="f-s-14 f-w-600 m-t-0 m-b-8">Efectivo</h6>
        <table class="w-100 f-s-14 resumen">
          <tr><td>Fondo inicial</td><td class="text-right">\${{ s.openingAmount | number: '1.2-2' }}</td></tr>
          <tr><td>+ Ventas en efectivo</td><td class="text-right">\${{ s.cashSales | number: '1.2-2' }}</td></tr>
          <tr><td>+ Abonos en efectivo</td><td class="text-right">\${{ s.debtPaymentsCash | number: '1.2-2' }}</td></tr>
          <tr><td>+ Ingresos</td><td class="text-right">\${{ s.cashIncome | number: '1.2-2' }}</td></tr>
          <tr><td>- Retiros</td><td class="text-right">\${{ s.cashWithdrawals | number: '1.2-2' }}</td></tr>
          <tr class="f-w-600 total"><td>Esperado en caja</td><td class="text-right">\${{ s.expectedCash | number: '1.2-2' }}</td></tr>
          @if (s.status === 'CERRADA') {
          <tr><td>Contado</td><td class="text-right">\${{ s.countedCash | number: '1.2-2' }}</td></tr>
          <tr class="f-w-600" [class.text-error]="(s.difference ?? 0) < 0" [class.text-success]="(s.difference ?? 0) > 0">
            <td>{{ (s.difference ?? 0) < 0 ? 'Faltante' : (s.difference ?? 0) > 0 ? 'Sobrante' : 'Diferencia' }}</td>
            <td class="text-right">\${{ (s.difference ?? 0) | number: '1.2-2' }}</td>
          </tr>
          }
        </table>
      </div>
      <div class="col-12 col-md-6 m-b-16">
        <h6 class="f-s-14 f-w-600 m-t-0 m-b-8">Ventas del turno ({{ s.salesCount }})</h6>
        <table class="w-100 f-s-14 resumen">
          <tr><td>Efectivo</td><td class="text-right">\${{ s.cashSales | number: '1.2-2' }}</td></tr>
          <tr><td>Tarjeta</td><td class="text-right">\${{ s.cardSales | number: '1.2-2' }}</td></tr>
          <tr><td>Transferencia</td><td class="text-right">\${{ s.transferSales | number: '1.2-2' }}</td></tr>
          <tr><td>QR</td><td class="text-right">\${{ s.qrSales | number: '1.2-2' }}</td></tr>
          <tr><td>A credito</td><td class="text-right">\${{ s.creditSales | number: '1.2-2' }}</td></tr>
          <tr class="f-w-600 total"><td>Total vendido</td><td class="text-right">\${{ s.salesTotal | number: '1.2-2' }}</td></tr>
          @if (s.voidedCount) {
          <tr class="text-muted"><td>Ventas anuladas (no cuentan)</td><td class="text-right">{{ s.voidedCount }}</td></tr>
          }
          @if (s.debtPaymentsOther) {
          <tr class="text-muted"><td>Abonos con tarjeta, transferencia o QR</td><td class="text-right">\${{ s.debtPaymentsOther | number: '1.2-2' }}</td></tr>
          }
        </table>
      </div>
    </div>
    @if (s.closingNotes) {
    <p class="f-s-14"><strong>Observaciones:</strong> {{ s.closingNotes }}</p>
    }
    <h6 class="f-s-14 f-w-600 m-t-0 m-b-8">Ingresos y retiros</h6>
    @if (s.movements.length) {
    <table class="w-100 f-s-14 resumen">
      @for (m of s.movements; track m.cashMovementId) {
      <tr>
        <td class="text-muted">{{ m.date | date: 'HH:mm' }}</td>
        <td>{{ m.reason }}</td>
        <td class="text-right" [class.text-success]="m.type === 'INGRESO'" [class.text-error]="m.type === 'RETIRO'">
          {{ m.type === 'INGRESO' ? '+' : '-' }}\${{ m.amount | number: '1.2-2' }}
        </td>
      </tr>
      }
    </table>
    } @else {
    <p class="f-s-14 text-muted m-t-0">Sin movimientos.</p>
    }
  `,
  styles: `.resumen td { padding: 4px 0; } .resumen tr.total td { border-top: 1px solid rgba(0,0,0,.12); padding-top: 8px; }`,
})
export class CashSummaryComponent {
  readonly session = input.required<CashSession>();
}
