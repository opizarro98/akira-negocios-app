import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from 'src/environments/environment';
import { Page } from 'src/app/core/api/page';

export type PaymentMethod = 'EFECTIVO' | 'TARJETA' | 'TRANSFERENCIA' | 'QR';
export type SaleStatus = 'PAID' | 'CREDIT' | 'ANULADA';

export const PAYMENT_LABELS: Record<PaymentMethod, string> = {
  EFECTIVO: 'Efectivo',
  TARJETA: 'Tarjeta',
  TRANSFERENCIA: 'Transferencia',
  QR: 'QR',
};

export interface SaleLineRequest {
  productId: number;
  quantity: number;
  discount?: number;
}

export interface SalePaymentRequest {
  method: PaymentMethod;
  amount: number;
  bankAccountId?: number | null;
}

/** clientId null = consumidor final. */
export interface SaleRequest {
  branchId: number;
  clientId: number | null;
  lines: SaleLineRequest[];
  payments: SalePaymentRequest[];
  credit: boolean;
  creditDays?: number | null;
  cashReceived?: number | null;
  remarks?: string | null;
}

export interface SaleLine {
  productId: number;
  productName: string;
  barcode: string | null;
  quantity: number;
  unitPrice: number;
  unitPriceWithTax: number;
  discount: number;
  subtotal: number;
  taxRate: number;
  taxAmount: number;
  total: number;
}

export interface Sale {
  saleId: number;
  date: string;
  status: SaleStatus;
  branchId: number;
  branchName: string;
  clientId: number | null;
  clientIdentification: string | null;
  clientName: string | null;
  username: string;
  sellerName: string;
  subtotalTaxed: number;
  subtotalZero: number;
  subtotal: number;
  discountTotal: number;
  taxTotal: number;
  total: number;
  cashReceived: number | null;
  change: number | null;
  /** Monto que quedo a credito al vender. */
  creditAmount: number | null;
  /** Saldo pendiente de esa deuda hoy (null si no hay deuda o esta anulada). */
  creditPending: number | null;
  dueDate: string | null;
  remarks: string | null;
  voidedAt: string | null;
  voidedBy: string | null;
  voidReason: string | null;
  lines: SaleLine[];
  payments: { method: PaymentMethod; amount: number; bankAccountId: number | null; bankAccountLabel: string | null }[];
}

export interface SaleSummary {
  saleId: number;
  date: string;
  status: SaleStatus;
  clientName: string | null;
  username: string;
  total: number;
}

/** Totales de la venta, en centavos (enteros) para no arrastrar errores de punto flotante. */
export interface CartTotals {
  subtotalTaxed: number;
  subtotalZero: number;
  tax: number;
  total: number;
  items: number;
}

/** Dolares -> centavos enteros. */
export function toCents(value: number): number {
  return Math.round(value * 100);
}

/** Centavos -> dolares. */
export function fromCents(cents: number): number {
  return cents / 100;
}

/**
 * Mismo calculo que el backend: por linea, base = cantidad x precio sin IVA; IVA = base x tarifa,
 * redondeado al centavo (mitad hacia arriba); total = suma de bases + suma de IVA.
 */
export function cartTotals(lines: { unitPrice: number; taxRate: number; quantity: number }[]): CartTotals {
  const t: CartTotals = { subtotalTaxed: 0, subtotalZero: 0, tax: 0, total: 0, items: 0 };
  for (const line of lines) {
    const base = toCents(line.unitPrice) * line.quantity;
    const tax = Math.round((base * line.taxRate) / 100);
    if (line.taxRate > 0) {
      t.subtotalTaxed += base;
    } else {
      t.subtotalZero += base;
    }
    t.tax += tax;
    t.total += base + tax;
    t.items += line.quantity;
  }
  return t;
}

@Injectable({ providedIn: 'root' })
export class SaleService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/sales`;

  create(request: SaleRequest): Observable<Sale> {
    return this.http.post<Sale>(this.url, request);
  }

  voidSale(id: number, reason: string): Observable<Sale> {
    return this.http.post<Sale>(`${this.url}/${id}/void`, { reason });
  }

  findById(id: number): Observable<Sale> {
    return this.http.get<Sale>(`${this.url}/${id}`);
  }

  /** Fechas en formato yyyy-MM-dd; sin fechas, las ventas de hoy. */
  search(branchId: number, from: string | null, to: string | null, page: number, size: number): Observable<Page<SaleSummary>> {
    let params = new HttpParams().set('branchId', branchId).set('page', page).set('size', size);
    if (from) {
      params = params.set('from', from);
    }
    if (to) {
      params = params.set('to', to);
    }
    return this.http.get<Page<SaleSummary>>(this.url, { params });
  }
}
