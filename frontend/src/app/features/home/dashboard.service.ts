import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from 'src/environments/environment';
import { PAYMENT_LABELS, PaymentMethod, SaleStatus } from '../sales/sale.service';

export interface SalesTotals {
  total: number;
  count: number;
}

/** credit es la parte vendida a credito del total del dia. */
export interface DaySales {
  day: string;
  total: number;
  credit: number;
  count: number;
}

export interface LabelAmount {
  label: string;
  amount: number;
  count: number;
}

export interface TopProduct {
  productId: number;
  name: string;
  category: string;
  quantity: number;
  total: number;
}

export interface RecentSale {
  saleId: number;
  date: string;
  clientName: string | null;
  seller: string;
  total: number;
  status: SaleStatus;
}

export interface OpenCash {
  cashSessionId: number;
  username: string;
  fullName: string;
  branchName: string;
  openedAt: string;
}

export interface Receivable {
  count: number;
  amount: number;
  overdueCount: number;
  overdueAmount: number;
}

export interface AdminDashboard {
  branchId: number | null;
  today: SalesTotals;
  yesterday: SalesTotals;
  month: SalesTotals;
  previousMonth: SalesTotals;
  clients: number;
  newClientsThisMonth: number;
  receivable: Receivable;
  lowStock: number;
  last14Days: DaySales[];
  monthDays: DaySales[];
  paymentMethods: LabelAmount[];
  sellers: LabelAmount[];
  topProducts: TopProduct[];
  recentSales: RecentSale[];
  openCash: OpenCash[];
}

export interface SellerDashboard {
  today: SalesTotals;
  yesterday: SalesTotals;
  month: SalesTotals;
  previousMonth: SalesTotals;
  receivable: Receivable;
  last7Days: DaySales[];
  todayPayments: LabelAmount[];
  topProducts: TopProduct[];
  recentSales: RecentSale[];
}

export interface DayMovements {
  day: string;
  entries: number;
  exits: number;
}

export interface StockAlert {
  productId: number;
  name: string;
  category: string;
  stock: number;
  minimum: number;
}

export interface ExpiringProduct {
  productId: number;
  name: string;
  expirationDate: string;
  stock: number;
}

export interface RecentMovement {
  movementId: number;
  date: string;
  type: 'ENTRADA' | 'SALIDA';
  product: string;
  quantity: number;
  reason: string;
  username: string;
}

/** stockByCategory: amount = unidades en stock, count = productos de la categoria. */
export interface WarehouseDashboard {
  branchId: number;
  branchName: string;
  /** false: la tienda no controla vencimientos (expiringSoon en 0 y expiring vacio). */
  trackExpiration: boolean;
  activeProducts: number;
  lowStock: number;
  outOfStock: number;
  expiringSoon: number;
  totalUnits: number;
  incompleteSuppliers: number;
  movementsToday: number;
  unitsInToday: number;
  unitsOutToday: number;
  last14Days: DayMovements[];
  stockByCategory: LabelAmount[];
  lowStockItems: StockAlert[];
  expiring: ExpiringProduct[];
  recentMovements: RecentMovement[];
}

/** Etiquetas de forma de pago; CREDITO es la parte vendida a credito. */
export function paymentLabel(code: string): string {
  return code === 'CREDITO' ? 'Credito' : (PAYMENT_LABELS[code as PaymentMethod] ?? code);
}

export const SALE_STATUS_LABELS: Record<SaleStatus, string> = {
  PAID: 'Contado',
  CREDIT: 'Credito',
  ANULADA: 'Anulada',
};

/** Variacion porcentual; null si no hay base para comparar. */
export function percentChange(current: number, previous: number): number | null {
  if (!previous) {
    return null;
  }
  return Math.round(((current - previous) / previous) * 100);
}

@Injectable({ providedIn: 'root' })
export class DashboardService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/dashboard`;

  admin(branchId: number | null): Observable<AdminDashboard> {
    const params = branchId != null ? new HttpParams().set('branchId', branchId) : undefined;
    return this.http.get<AdminDashboard>(`${this.url}/admin`, { params });
  }

  seller(): Observable<SellerDashboard> {
    return this.http.get<SellerDashboard>(`${this.url}/seller`);
  }

  warehouse(branchId: number | null): Observable<WarehouseDashboard> {
    const params = branchId != null ? new HttpParams().set('branchId', branchId) : undefined;
    return this.http.get<WarehouseDashboard>(`${this.url}/warehouse`, { params });
  }
}
