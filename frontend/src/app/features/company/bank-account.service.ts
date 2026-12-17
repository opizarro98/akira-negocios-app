import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from 'src/environments/environment';

export type BankAccountType = 'AHORROS' | 'CORRIENTE';

export interface Bank {
  bankId: number;
  name: string;
}

/** Cuenta bancaria de la empresa, donde transfieren los clientes. */
export interface BankAccount {
  bankAccountId: number;
  bankId: number;
  bankName: string;
  type: BankAccountType;
  accountNumber: string;
  holderName: string | null;
  active: boolean;
  /** "Banco Pichincha - Ahorros 2201234567" */
  label: string;
}

export interface BankAccountRequest {
  bankId: number;
  type: BankAccountType;
  accountNumber: string;
  holderName: string | null;
}

@Injectable({ providedIn: 'root' })
export class BankAccountService {
  private readonly http = inject(HttpClient);
  private readonly api = environment.apiUrl;

  banks(): Observable<Bank[]> {
    return this.http.get<Bank[]>(`${this.api}/banks`);
  }

  findAll(includeInactive = false): Observable<BankAccount[]> {
    return this.http.get<BankAccount[]>(`${this.api}/bank-accounts`, {
      params: new HttpParams().set('includeInactive', includeInactive),
    });
  }

  create(request: BankAccountRequest): Observable<BankAccount> {
    return this.http.post<BankAccount>(`${this.api}/bank-accounts`, request);
  }

  update(id: number, request: BankAccountRequest): Observable<BankAccount> {
    return this.http.put<BankAccount>(`${this.api}/bank-accounts/${id}`, request);
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.api}/bank-accounts/${id}`);
  }
}
