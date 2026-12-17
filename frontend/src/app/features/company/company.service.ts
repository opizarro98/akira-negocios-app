import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from 'src/environments/environment';

export interface Company {
  companyId: number;
  name: string;
  ruc: string;
  address: string;
  conventionalPhone: string | null;
  mobilePhone: string | null;
  logo: string | null;
  ivaRate: number;
  /** Si la tienda controla fechas de vencimiento de los productos. */
  trackExpiration: boolean;
}

export type CompanyRequest = Omit<Company, 'companyId'>;

export interface Branch {
  branchId: number;
  name: string;
  address: string;
  conventionalPhone: string | null;
  mobilePhone: string | null;
  active: boolean;
}

export type BranchRequest = Omit<Branch, 'branchId' | 'active'>;

@Injectable({ providedIn: 'root' })
export class CompanyService {
  private readonly http = inject(HttpClient);
  private readonly api = environment.apiUrl;

  get(): Observable<Company> {
    return this.http.get<Company>(`${this.api}/company`);
  }

  save(request: CompanyRequest): Observable<Company> {
    return this.http.put<Company>(`${this.api}/company`, request);
  }

  branches(includeInactive = false): Observable<Branch[]> {
    const params = new HttpParams().set('includeInactive', includeInactive);
    return this.http.get<Branch[]>(`${this.api}/branches`, { params });
  }

  createBranch(request: BranchRequest): Observable<Branch> {
    return this.http.post<Branch>(`${this.api}/branches`, request);
  }

  updateBranch(id: number, request: BranchRequest): Observable<Branch> {
    return this.http.put<Branch>(`${this.api}/branches/${id}`, request);
  }

  deleteBranch(id: number): Observable<void> {
    return this.http.delete<void>(`${this.api}/branches/${id}`);
  }
}
