import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from 'src/environments/environment';
import { Page } from 'src/app/core/api/page';
import { PersonRequest, PersonResponse } from 'src/app/shared/person/person.models';

/** Identificacion del cliente generico para ventas sin datos. */
export const CONSUMIDOR_FINAL = '9999999999999';

export interface Client {
  clientId: number;
  creditLimit: number | null;
  active: boolean;
  person: PersonResponse;
}

export interface ClientRequest {
  person: PersonRequest;
  creditLimit: number | null;
}

@Injectable({ providedIn: 'root' })
export class ClientService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/clients`;

  search(q: string, includeInactive: boolean, page: number, size: number): Observable<Page<Client>> {
    let params = new HttpParams().set('includeInactive', includeInactive).set('page', page).set('size', size);
    if (q.trim()) {
      params = params.set('q', q.trim());
    }
    return this.http.get<Page<Client>>(this.url, { params });
  }

  byIdentification(identification: string): Observable<Client> {
    return this.http.get<Client>(`${this.url}/by-identification/${encodeURIComponent(identification)}`);
  }

  create(request: ClientRequest): Observable<Client> {
    return this.http.post<Client>(this.url, request);
  }

  update(id: number, request: ClientRequest): Observable<Client> {
    return this.http.put<Client>(`${this.url}/${id}`, request);
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`);
  }
}
