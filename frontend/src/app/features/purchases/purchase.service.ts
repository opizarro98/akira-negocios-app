import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from 'src/environments/environment';
import { Page } from 'src/app/core/api/page';
import { PaymentMethod } from '../sales/sale.service';

export type PurchaseStatus = 'PAGADA' | 'PENDIENTE';

/** Linea de una compra. retailPrice y margin (en %) son los actuales del producto. */
export interface PurchaseLine {
  productId: number;
  productName: string;
  barcode: string | null;
  quantity: number;
  unitCost: number;
  previousCost: number | null;
  taxRate: number;
  subtotal: number;
  taxAmount: number;
  total: number;
  retailPrice: number | null;
  margin: number | null;
}

export interface SupplierPayment {
  supplierPaymentId: number;
  amount: number;
  method: PaymentMethod;
  bankAccountLabel: string | null;
  date: string;
  username: string;
  /** Caja de la que salio el efectivo, si se pago desde la caja. */
  cashSessionId: number | null;
  notes: string | null;
}

/** Compra a proveedor. lines y payments solo vienen en el detalle. */
export interface Purchase {
  purchaseId: number;
  supplierId: number;
  supplierName: string;
  supplierIdentification: string;
  branchId: number;
  branchName: string;
  username: string;
  registeredAt: string;
  invoiceNumber: string | null;
  invoiceDate: string;
  itemCount: number;
  subtotal: number;
  taxTotal: number;
  total: number;
  paidAmount: number;
  pendingAmount: number;
  status: PurchaseStatus;
  dueDate: string | null;
  overdue: boolean;
  remarks: string | null;
  lines: PurchaseLine[] | null;
  payments: SupplierPayment[] | null;
}

export interface PurchasePaymentRequest {
  amount: number | null;
  method: PaymentMethod;
  bankAccountId: number | null;
  fromCash: boolean;
  notes: string | null;
}

export interface PurchaseRequest {
  supplierId: number;
  branchId: number;
  invoiceNumber: string | null;
  invoiceDate: string;
  lines: { productId: number; quantity: number; unitCost: number }[];
  credit: boolean;
  dueDate: string | null;
  payment: PurchasePaymentRequest | null;
  remarks: string | null;
}

export interface PayableSummary {
  count: number;
  amount: number;
  overdueCount: number;
  overdueAmount: number;
}

export interface PurchaseFilter {
  q: string;
  branchId: number | null;
  onlyPending: boolean;
}

export const PURCHASE_STATUS_LABELS: Record<PurchaseStatus, string> = { PAGADA: 'Pagada', PENDIENTE: 'Por pagar' };

/** Margen sobre el precio de venta sin IVA, en %. null si no hay precio de venta. */
export function marginPercent(retailPrice: number | null | undefined, cost: number): number | null {
  return retailPrice && retailPrice > 0 ? ((retailPrice - cost) / retailPrice) * 100 : null;
}

/** Margen por debajo del cual se avisa. */
export const LOW_MARGIN = 15;

@Injectable({ providedIn: 'root' })
export class PurchaseService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/purchases`;

  search(filter: PurchaseFilter, page: number, size: number): Observable<Page<Purchase>> {
    let params = new HttpParams().set('onlyPending', filter.onlyPending).set('page', page).set('size', size);
    if (filter.q.trim()) {
      params = params.set('q', filter.q.trim());
    }
    if (filter.branchId != null) {
      params = params.set('branchId', filter.branchId);
    }
    return this.http.get<Page<Purchase>>(this.url, { params });
  }

  findById(id: number): Observable<Purchase> {
    return this.http.get<Purchase>(`${this.url}/${id}`);
  }

  create(request: PurchaseRequest): Observable<Purchase> {
    return this.http.post<Purchase>(this.url, request);
  }

  pay(id: number, request: PurchasePaymentRequest): Observable<Purchase> {
    return this.http.post<Purchase>(`${this.url}/${id}/payments`, request);
  }

  payable(branchId: number | null): Observable<PayableSummary> {
    let params = new HttpParams();
    if (branchId != null) {
      params = params.set('branchId', branchId);
    }
    return this.http.get<PayableSummary>(`${this.url}/payable`, { params });
  }
}

/** Etiqueta y clases del estado de pago para mostrarlo como chip (.dash-status). */
export function purchaseStatusChip(p: Pick<Purchase, 'status' | 'overdue'>): { label: string; css: string } {
  if (p.status === 'PAGADA') {
    return { label: 'Pagada', css: 'bg-light-success dash-text-good' };
  }
  return p.overdue
    ? { label: 'Vencida', css: 'bg-light-error dash-text-bad' }
    : { label: 'Por pagar', css: 'bg-light-warning' };
}
