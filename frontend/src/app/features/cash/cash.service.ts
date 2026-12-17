import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import { environment } from 'src/environments/environment';
import { Page } from 'src/app/core/api/page';

export type CashStatus = 'ABIERTA' | 'CERRADA';
export type CashMovementType = 'INGRESO' | 'RETIRO';

export interface CashMovement {
  cashMovementId: number;
  type: CashMovementType;
  amount: number;
  reason: string;
  date: string;
  createdBy: string | null;
}

/**
 * Turno de caja. expectedCash = openingAmount + cashSales + debtPaymentsCash + cashIncome - cashWithdrawals.
 * Con la caja abierta se calcula al momento; cerrada, es el valor guardado al cierre.
 */
export interface CashSession {
  cashSessionId: number;
  branchId: number;
  branchName: string;
  username: string;
  userFullName: string;
  status: CashStatus;
  openedAt: string;
  openingAmount: number;
  closedAt: string | null;
  closedBy: string | null;
  salesCount: number;
  salesTotal: number;
  cashSales: number;
  cardSales: number;
  transferSales: number;
  qrSales: number;
  creditSales: number;
  /** Ventas anuladas con la caja abierta (no cuentan en los totales). */
  voidedCount: number;
  /** Abonos de clientes cobrados en el turno. */
  debtPaymentsCash: number;
  debtPaymentsOther: number;
  cashIncome: number;
  cashWithdrawals: number;
  expectedCash: number;
  countedCash: number | null;
  difference: number | null;
  closingNotes: string | null;
  movements: CashMovement[];
}

export interface CashSessionSummary {
  cashSessionId: number;
  branchName: string;
  username: string;
  userFullName: string;
  status: CashStatus;
  openedAt: string;
  closedAt: string | null;
  openingAmount: number;
  expectedCash: number | null;
  countedCash: number | null;
  difference: number | null;
}

@Injectable({ providedIn: 'root' })
export class CashService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/cash-sessions`;

  /** Caja abierta del usuario, o null si no tiene una (el backend responde 204). */
  current(): Observable<CashSession | null> {
    return this.http.get<CashSession | null>(`${this.url}/current`).pipe(map((s) => s ?? null));
  }

  open(branchId: number, openingAmount: number): Observable<CashSession> {
    return this.http.post<CashSession>(this.url, { branchId, openingAmount });
  }

  addMovement(id: number, type: CashMovementType, amount: number, reason: string): Observable<CashSession> {
    return this.http.post<CashSession>(`${this.url}/${id}/movements`, { type, amount, reason });
  }

  close(id: number, countedCash: number, notes: string | null): Observable<CashSession> {
    return this.http.post<CashSession>(`${this.url}/${id}/close`, { countedCash, notes });
  }

  findById(id: number): Observable<CashSession> {
    return this.http.get<CashSession>(`${this.url}/${id}`);
  }

  search(branchId: number | null, from: string | null, to: string | null, page: number, size: number): Observable<Page<CashSessionSummary>> {
    let params = new HttpParams().set('page', page).set('size', size);
    if (branchId != null) {
      params = params.set('branchId', branchId);
    }
    if (from) {
      params = params.set('from', from);
    }
    if (to) {
      params = params.set('to', to);
    }
    return this.http.get<Page<CashSessionSummary>>(this.url, { params });
  }
}
