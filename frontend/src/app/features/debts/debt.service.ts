import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from 'src/environments/environment';
import { Page } from 'src/app/core/api/page';
import { PaymentMethod } from '../sales/sale.service';

export type DebtStatus = 'PENDIENTE' | 'PAGADO' | 'ANULADA';

export interface ClientPayment {
  clientPaymentId: number;
  amount: number;
  method: PaymentMethod;
  bankAccountLabel: string | null;
  date: string;
  username: string;
  cashSessionId: number;
  notes: string | null;
}

/** Deuda de un cliente. payments solo viene en el detalle (en el listado es null). */
export interface ClientDebt {
  clientDebtId: number;
  clientId: number;
  clientIdentification: string;
  clientName: string;
  saleId: number | null;
  saleDate: string | null;
  branchId: number | null;
  branchName: string | null;
  originalAmount: number;
  paidAmount: number;
  pendingAmount: number;
  dueDate: string;
  overdue: boolean;
  status: DebtStatus;
  payments: ClientPayment[] | null;
}

export interface ClientPaymentRequest {
  amount: number;
  method: PaymentMethod;
  bankAccountId: number | null;
  notes: string | null;
}

@Injectable({ providedIn: 'root' })
export class DebtService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/client-debts`;

  search(q: string, onlyPending: boolean, page: number, size: number, clientId: number | null = null): Observable<Page<ClientDebt>> {
    let params = new HttpParams().set('onlyPending', onlyPending).set('page', page).set('size', size);
    if (q.trim()) {
      params = params.set('q', q.trim());
    }
    if (clientId != null) {
      params = params.set('clientId', clientId);
    }
    return this.http.get<Page<ClientDebt>>(this.url, { params });
  }

  findById(id: number): Observable<ClientDebt> {
    return this.http.get<ClientDebt>(`${this.url}/${id}`);
  }

  pay(id: number, request: ClientPaymentRequest): Observable<ClientDebt> {
    return this.http.post<ClientDebt>(`${this.url}/${id}/payments`, request);
  }
}
