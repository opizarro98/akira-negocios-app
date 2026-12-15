import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from 'src/environments/environment';
import { PersonRequest, PersonResponse } from 'src/app/shared/person/person.models';

export interface Supplier {
  supplierId: number;
  companyName: string;
  paymentTerms: string | null;
  creditDays: number;
  active: boolean;
  person: PersonResponse;
  /** Datos que faltan completar (por ejemplo, proveedores creados al importar productos). */
  missingData: string[];
}

/** Prefijo de la identificacion temporal de un proveedor con datos pendientes. */
export const PENDING_IDENTIFICATION_PREFIX = 'PEND-';

export function hasTemporaryIdentification(supplier: Supplier): boolean {
  return supplier.person.identification.toUpperCase().startsWith(PENDING_IDENTIFICATION_PREFIX);
}

export interface SupplierRequest {
  person: PersonRequest;
  companyName: string;
  paymentTerms: string | null;
  creditDays: number;
}

@Injectable({ providedIn: 'root' })
export class SupplierService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/suppliers`;

  findAll(includeInactive = false): Observable<Supplier[]> {
    return this.http.get<Supplier[]>(this.url, { params: new HttpParams().set('includeInactive', includeInactive) });
  }

  create(request: SupplierRequest): Observable<Supplier> {
    return this.http.post<Supplier>(this.url, request);
  }

  update(id: number, request: SupplierRequest): Observable<Supplier> {
    return this.http.put<Supplier>(`${this.url}/${id}`, request);
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`);
  }
}
