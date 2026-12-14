import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from 'src/environments/environment';
import { Page } from 'src/app/core/api/page';

export type MovementType = 'ENTRADA' | 'SALIDA';

export interface StockItem {
  productId: number;
  productName: string;
  barcode: string | null;
  categoryName: string;
  stock: number;
  minimumStock: number;
  /** Stock en o bajo el minimo. */
  low: boolean;
}

export interface MovementRequest {
  branchId: number;
  productId: number;
  type: MovementType;
  quantity: number;
  reason: string;
}

export interface Movement {
  movementId: number;
  date: string;
  type: MovementType;
  quantity: number;
  stockAfter: number;
  reason: string;
  productId: number;
  productName: string;
  branchId: number;
  branchName: string;
  username: string;
}

@Injectable({ providedIn: 'root' })
export class InventoryService {
  private readonly http = inject(HttpClient);
  private readonly api = environment.apiUrl;

  stock(branchId: number, q: string, lowOnly: boolean, page: number, size: number): Observable<Page<StockItem>> {
    let params = new HttpParams()
      .set('branchId', branchId)
      .set('lowOnly', lowOnly)
      .set('page', page)
      .set('size', size);
    if (q.trim()) {
      params = params.set('q', q.trim());
    }
    return this.http.get<Page<StockItem>>(`${this.api}/stock`, { params });
  }

  register(request: MovementRequest): Observable<Movement> {
    return this.http.post<Movement>(`${this.api}/inventory-movements`, request);
  }

  movements(branchId: number, productId: number | null, page: number, size: number): Observable<Page<Movement>> {
    let params = new HttpParams().set('branchId', branchId).set('page', page).set('size', size);
    if (productId != null) {
      params = params.set('productId', productId);
    }
    return this.http.get<Page<Movement>>(`${this.api}/inventory-movements`, { params });
  }
}
