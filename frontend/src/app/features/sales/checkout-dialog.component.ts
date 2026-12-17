import { Component, ElementRef, HostListener, computed, inject, signal, viewChild } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { MAT_DIALOG_DATA, MatDialogRef } from '@angular/material/dialog';
import { TablerIconsModule } from 'angular-tabler-icons';
import { MaterialModule } from 'src/app/material.module';
import { errorMessage } from 'src/app/core/api/api-error';
import { NotificationService } from 'src/app/services/notification.service';
import { Client } from '../clients/client.service';
import { BankAccount, BankAccountService } from '../company/bank-account.service';
import { TicketService } from './ticket/ticket.service';
import { loadTicketSettings } from './ticket/ticket-settings';
import { PAYMENT_LABELS, PaymentMethod, Sale, SaleLineRequest, SaleService, fromCents, toCents } from './sale.service';

export interface CheckoutData {
  branchId: number;
  /** null = consumidor final. */
  client: Client | null;
  totalCents: number;
  lines: SaleLineRequest[];
}

/** text es lo que escribe el usuario; se convierte a centavos al calcular. */
interface PaymentRow {
  method: PaymentMethod;
  text: string;
}

/** Vacio = 0; invalido = -1. */
function rowCents(row: PaymentRow): number {
  return row.text.trim() === '' ? 0 : parseMoney(row.text) ?? -1;
}

function moneyText(cents: number): string {
  return fromCents(cents).toFixed(2);
}

const BILLS = [1, 2, 5, 10, 20, 50, 100];

/** Cobro de la venta: efectivo con cambio, pagos mixtos y credito. Enter confirma. */
@Component({
  selector: 'app-checkout-dialog',
  imports: [MaterialModule, TablerIconsModule, DecimalPipe],
  templateUrl: './checkout-dialog.component.html',
  styles: [
    `
      .big { font-size: 36px; font-weight: 700; line-height: 1.1; }
      .change { font-size: 44px; font-weight: 700; color: #13deb9; line-height: 1.1; }
      .pay-row { display: flex; gap: 8px; align-items: center; }
      .pay-row mat-form-field { flex: 1; }
    `,
  ],
})
export class CheckoutDialogComponent {
  readonly data = inject<CheckoutData>(MAT_DIALOG_DATA);
  private readonly ref = inject(MatDialogRef<CheckoutDialogComponent>);
  private readonly service = inject(SaleService);
  private readonly notify = inject(NotificationService);
  private readonly tickets = inject(TicketService);
  private readonly receivedInput = viewChild<ElementRef<HTMLInputElement>>('receivedInput');

  readonly methods = Object.keys(PAYMENT_LABELS) as PaymentMethod[];
  readonly labels = PAYMENT_LABELS;
  readonly fromCents = fromCents;
  readonly total = this.data.totalCents;
  readonly isConsumidorFinal = this.data.client == null;

  readonly payments = signal<PaymentRow[]>([{ method: 'EFECTIVO', text: moneyText(this.total) }]);
  readonly receivedText = signal('');
  readonly credit = signal(false);
  readonly creditDays = signal(30);
  readonly saving = signal(false);
  readonly done = signal<Sale | null>(null);
  /** Cuentas de la empresa; con una sola, queda elegida. */
  readonly accounts = signal<BankAccount[]>([]);
  readonly bankAccountId = signal<number | null>(null);

  readonly paid = computed(() => this.payments().reduce((sum, p) => sum + Math.max(rowCents(p), 0), 0));
  readonly remaining = computed(() => this.total - this.paid());
  readonly cash = computed(() =>
    this.payments().filter((p) => p.method === 'EFECTIVO').reduce((sum, p) => sum + Math.max(rowCents(p), 0), 0)
  );
  readonly received = computed(() => parseMoney(this.receivedText()));
  readonly usesTransfer = computed(() =>
    this.payments().some((p) => p.method === 'TRANSFERENCIA' && (rowCents(p) > 0 || this.payments().length === 1))
  );
  readonly change = computed(() => {
    const received = this.received();
    return received != null ? received - this.cash() : null;
  });
  /** Billetes sugeridos para el efectivo recibido. */
  readonly quickCash = computed(() => {
    const cash = this.cash();
    return BILLS.map((b) => b * 100).filter((b) => b > cash).slice(0, 4);
  });

  readonly problem = computed<string | null>(() => {
    if (this.payments().some((p) => rowCents(p) < 0)) {
      return 'Hay un monto invalido';
    }
    if (this.remaining() < 0) {
      return 'Los pagos superan el total. El cambio se calcula con el efectivo recibido';
    }
    const received = this.received();
    if (this.receivedText().trim() && received == null) {
      return 'El efectivo recibido no es un numero valido';
    }
    if (received != null && received < this.cash()) {
      return 'El efectivo recibido no alcanza';
    }
    if (this.remaining() > 0 && !this.credit()) {
      return `Faltan $${fromCents(this.remaining()).toFixed(2)} por cobrar`;
    }
    if (this.credit() && this.isConsumidorFinal) {
      return 'Para vender a credito elija un cliente';
    }
    if (this.usesTransfer() && this.accounts().length && this.bankAccountId() == null) {
      return 'Elija la cuenta que recibe la transferencia';
    }
    return null;
  });

  constructor() {
    setTimeout(() => this.receivedInput()?.nativeElement.focus());
    inject(BankAccountService).findAll().subscribe({
      next: (list) => {
        this.accounts.set(list);
        if (list.length === 1) {
          this.bankAccountId.set(list[0].bankAccountId);
        }
      },
      // Sin cuentas (o sin permiso para verlas) se cobra igual, sin cuenta de destino.
      error: () => this.accounts.set([]),
    });
  }

  @HostListener('keydown', ['$event'])
  onKey(event: KeyboardEvent): void {
    if (this.done() && (event.key === 'p' || event.key === 'P')) {
      event.preventDefault();
      this.printTicket();
      return;
    }
    if (event.key !== 'Enter') {
      return;
    }
    event.preventDefault();
    if (this.done()) {
      this.finish();
    } else {
      this.confirm();
    }
  }

  /** Con un solo pago, elegir el metodo cambia ese pago. */
  setMethod(method: PaymentMethod): void {
    this.payments.update((rows) => rows.map((r, i) => (i === 0 ? { ...r, method } : r)));
    if (method !== 'EFECTIVO') {
      this.receivedText.set('');
    } else {
      setTimeout(() => this.receivedInput()?.nativeElement.focus());
    }
  }

  setRowMethod(index: number, method: PaymentMethod): void {
    this.payments.update((rows) => rows.map((r, i) => (i === index ? { ...r, method } : r)));
  }

  setRowAmount(index: number, text: string): void {
    this.payments.update((rows) => rows.map((r, i) => (i === index ? { ...r, text } : r)));
  }

  /** Agrega otro pago por lo que falta (o vacio si ya esta cubierto). */
  split(): void {
    const remaining = Math.max(this.remaining(), 0);
    const used = new Set(this.payments().map((p) => p.method));
    const method = this.methods.find((m) => !used.has(m)) ?? 'TARJETA';
    this.payments.update((rows) => [...rows, { method, text: remaining > 0 ? moneyText(remaining) : '' }]);
  }

  removeRow(index: number): void {
    this.payments.update((rows) => rows.filter((_, i) => i !== index));
    // Con un solo pago, ese pago cubre todo (o es el abono, si es a credito).
    if (this.payments().length <= 1) {
      const method = this.payments()[0]?.method ?? 'EFECTIVO';
      this.payments.set([{ method, text: this.credit() ? '' : moneyText(this.total) }]);
    }
  }

  toggleCredit(on: boolean): void {
    this.credit.set(on);
    // A credito el pago pasa a ser el abono inicial (puede ser 0); al quitarlo, se cobra todo.
    this.payments.set([{ method: this.payments()[0]?.method ?? 'EFECTIVO', text: on ? '' : moneyText(this.total) }]);
    this.receivedText.set('');
  }

  setReceived(cents: number): void {
    this.receivedText.set(moneyText(cents));
  }

  confirm(): void {
    if (this.problem() || this.saving()) {
      return;
    }
    this.saving.set(true);
    const payments = this.payments()
      .filter((p) => rowCents(p) > 0)
      .map((p) => ({
        method: p.method,
        amount: fromCents(rowCents(p)),
        bankAccountId: p.method === 'TRANSFERENCIA' ? this.bankAccountId() : null,
      }));
    const received = this.received();
    this.service
      .create({
        branchId: this.data.branchId,
        clientId: this.data.client?.clientId ?? null,
        lines: this.data.lines,
        payments,
        credit: this.credit() && this.remaining() > 0,
        creditDays: this.credit() ? this.creditDays() : null,
        cashReceived: received != null && this.cash() > 0 ? fromCents(received) : null,
      })
      .subscribe({
        next: (sale) => {
          this.saving.set(false);
          this.done.set(sale);
          this.ref.disableClose = true;
          if (loadTicketSettings().autoPrint) {
            this.printTicket();
          }
        },
        error: (err) => {
          this.saving.set(false);
          this.notify.error(errorMessage(err, 'No se pudo registrar la venta'), 6000);
        },
      });
  }

  printTicket(): void {
    const sale = this.done();
    if (sale) {
      this.tickets.print(sale);
    }
  }

  finish(): void {
    this.ref.close(this.done());
  }

}

/** "10", "10.5" o "10,50" -> centavos; vacio o invalido -> null. */
function parseMoney(text: string): number | null {
  const clean = text.trim().replace(',', '.');
  if (!clean) {
    return null;
  }
  if (!/^\d+(\.\d{0,2})?$/.test(clean)) {
    return null;
  }
  return toCents(Number(clean));
}
