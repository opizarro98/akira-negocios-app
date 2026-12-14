import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from 'src/environments/environment';
import { Page } from 'src/app/core/api/page';

export type ProductType = 'NORMAL' | 'SUBPRODUCTO' | 'COMBO';

/** Precios sin IVA; retailPriceWithTax es el precio final al publico. */
export interface Product {
  productId: number;
  name: string;
  description: string | null;
  purchasePrice: number | null;
  retailPrice: number;
  retailPriceWithTax: number;
  wholesalePrice: number | null;
  taxRate: number;
  expirationDate: string | null;
  image: string | null;
  barcode: string | null;
  type: ProductType;
  minimumStock: number;
  categoryId: number;
  categoryName: string;
  supplierId: number | null;
  supplierName: string | null;
  active: boolean;
}

export interface ProductRequest {
  name: string;
  description: string | null;
  purchasePrice: number | null;
  retailPrice: number;
  wholesalePrice: number | null;
  taxRate: number;
  expirationDate: string | null;
  barcode: string | null;
  type: ProductType;
  minimumStock: number;
  categoryId: number;
  supplierId: number | null;
}

export interface ProductFilter {
  q: string;
  categoryId: number | null;
  includeInactive: boolean;
}

@Injectable({ providedIn: 'root' })
export class ProductService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/products`;

  search(filter: ProductFilter, page: number, size: number): Observable<Page<Product>> {
    let params = new HttpParams()
      .set('includeInactive', filter.includeInactive)
      .set('page', page)
      .set('size', size);
    if (filter.q.trim()) {
      params = params.set('q', filter.q.trim());
    }
    if (filter.categoryId != null) {
      params = params.set('categoryId', filter.categoryId);
    }
    return this.http.get<Page<Product>>(this.url, { params });
  }

  byBarcode(barcode: string): Observable<Product> {
    return this.http.get<Product>(`${this.url}/barcode/${encodeURIComponent(barcode)}`);
  }

  create(request: ProductRequest): Observable<Product> {
    return this.http.post<Product>(this.url, request);
  }

  update(id: number, request: ProductRequest): Observable<Product> {
    return this.http.put<Product>(`${this.url}/${id}`, request);
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`);
  }
}
