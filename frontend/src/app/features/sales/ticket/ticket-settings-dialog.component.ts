import { Component, inject, signal } from '@angular/core';
import { MatDialogRef } from '@angular/material/dialog';
import { MaterialModule } from 'src/app/material.module';
import { NotificationService } from 'src/app/services/notification.service';
import { Sale } from '../sale.service';
import { TicketService } from './ticket.service';
import { TicketSettings, loadTicketSettings, saveTicketSettings } from './ticket-settings';

/** Configuracion de la impresora de tickets de esta caja, con impresion de prueba. */
@Component({
  selector: 'app-ticket-settings-dialog',
  imports: [MaterialModule],
  template: `
    <h2 mat-dialog-title>Ticket de venta</h2>
    <mat-dialog-content>
      <p class="f-s-13 text-muted m-t-0">Esta configuracion se guarda solo en este equipo.</p>
      <div class="f-s-14 f-w-600 m-b-8">Ancho del papel</div>
      <mat-radio-group class="d-flex gap-16 m-b-16" [value]="settings().paper"
        (change)="update({ paper: $event.value })">
        <mat-radio-button [value]="80">80 mm</mat-radio-button>
        <mat-radio-button [value]="58">58 mm</mat-radio-button>
      </mat-radio-group>
      <mat-slide-toggle class="m-b-16 d-block" [checked]="settings().autoPrint"
        (change)="update({ autoPrint: $event.checked })">
        Imprimir automaticamente al confirmar cada venta
      </mat-slide-toggle>
      <mat-form-field appearance="outline" class="w-100" color="primary">
        <mat-label>Mensaje al pie</mat-label>
        <input matInput maxlength="120" [value]="settings().footer"
          (input)="update({ footer: $any($event.target).value })" />
      </mat-form-field>
      <p class="f-s-12 text-muted m-0">
        Para imprimir sin que aparezca el dialogo del navegador, deje la impresora termica como
        predeterminada y abra Chrome con la opcion <code>--kiosk-printing</code>.
      </p>
    </mat-dialog-content>
    <mat-dialog-actions align="end">
      <button mat-button type="button" (click)="test()">Imprimir prueba</button>
      <button mat-button type="button" mat-dialog-close>Cancelar</button>
      <button mat-flat-button color="primary" type="button" (click)="save()">Guardar</button>
    </mat-dialog-actions>
  `,
})
export class TicketSettingsDialogComponent {
  private readonly ref = inject(MatDialogRef<TicketSettingsDialogComponent>);
  private readonly tickets = inject(TicketService);
  private readonly notify = inject(NotificationService);
  readonly settings = signal<TicketSettings>(loadTicketSettings());

  update(change: Partial<TicketSettings>): void {
    this.settings.update((s) => ({ ...s, ...change }));
  }

  save(): void {
    saveTicketSettings(this.settings());
    this.notify.success('Configuracion del ticket guardada');
    this.ref.close(true);
  }

  /** Imprime un ticket de ejemplo con la configuracion actual, sin guardarla. */
  test(): void {
    this.tickets.print(sampleSale(), false, this.settings());
  }
}

function sampleSale(): Sale {
  const now = new Date();
  const pad = (n: number) => String(n).padStart(2, '0');
  const iso = `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}T${pad(now.getHours())}:${pad(now.getMinutes())}:00`;
  return {
    saleId: 0, date: iso, status: 'PAID', branchId: -1, branchName: '', clientId: null,
    clientIdentification: '9999999999999', clientName: 'CONSUMIDOR FINAL', username: 'prueba',
    sellerName: 'Impresion de prueba', subtotalTaxed: 2.0, subtotalZero: 2.5, subtotal: 4.5, discountTotal: 0,
    taxTotal: 0.3, total: 4.8, cashReceived: 5, change: 0.2, creditAmount: null, creditPending: null, dueDate: null, remarks: null,
    voidedAt: null, voidedBy: null, voidReason: null,
    lines: [
      { productId: 1, productName: 'Leche entera 1L', barcode: null, quantity: 2, unitPrice: 1, unitPriceWithTax: 1.15,
        discount: 0, subtotal: 2, taxRate: 15, taxAmount: 0.3, total: 2.3 },
      { productId: 2, productName: 'Arroz blanco 2kg con un nombre largo para probar el corte de linea', barcode: null,
        quantity: 1, unitPrice: 2.5, unitPriceWithTax: 2.5, discount: 0, subtotal: 2.5, taxRate: 0, taxAmount: 0, total: 2.5 },
    ],
    payments: [{ method: 'EFECTIVO', amount: 4.8, bankAccountId: null, bankAccountLabel: null }],
  };
}
