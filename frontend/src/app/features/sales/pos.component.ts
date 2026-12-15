import { Component, ElementRef, HostListener, computed, effect, inject, signal, viewChild } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { MatDialog } from '@angular/material/dialog';
import { MatAutocompleteTrigger } from '@angular/material/autocomplete';
import { TablerIconsModule } from 'angular-tabler-icons';
import { Observable, catchError, debounceTime, distinctUntilChanged, filter, map, of, switchMap } from 'rxjs';
import { toSignal } from '@angular/core/rxjs-interop';
import { MaterialModule } from 'src/app/material.module';
import { AuthService } from 'src/app/core/auth/auth.service';
import { errorMessage } from 'src/app/core/api/api-error';
import { NotificationService } from 'src/app/services/notification.service';
import { Branch, CompanyService } from '../company/company.service';
import { CONSUMIDOR_FINAL, Client, ClientService } from '../clients/client.service';
import { ClientDialogComponent } from '../clients/client-dialog.component';
import { Product, ProductService } from '../products/product.service';
import { CheckoutDialogComponent, CheckoutData } from './checkout-dialog.component';
import { TicketSettingsDialogComponent } from './ticket/ticket-settings-dialog.component';
import { Sale, cartTotals, fromCents } from './sale.service';

const BRANCH_KEY = 'akira_branch';
const CART_KEY = 'akira_cart';

interface CartLine {
  product: Product;
  quantity: number;
}

/**
 * Pantalla de venta rapida. Atajos: F2 buscar producto, F4 cliente, F12 cobrar.
 * En el buscador se puede escribir "3*codigo" para agregar 3 unidades de una vez.
 */
@Component({
  selector: 'app-pos',
  imports: [ReactiveFormsModule, MaterialModule, TablerIconsModule, DecimalPipe],
  templateUrl: './pos.component.html',
  styles: [
    `
      .total-box { background: rgba(93, 135, 255, 0.08); border-radius: 8px; padding: 16px; }
      .total-amount { font-size: 34px; font-weight: 700; line-height: 1.1; }
      .qty { width: 64px; text-align: center; }
      .qty-cell { white-space: nowrap; }
      .kbd { border: 1px solid rgba(0,0,0,.2); border-radius: 4px; padding: 0 4px; font-size: 11px; }
      .cart { max-height: calc(100vh - 330px); min-height: 200px; overflow: auto; }
      .last-added td { background: rgba(19, 222, 185, 0.10); }
    `,
  ],
})
export class PosComponent {
  private readonly products = inject(ProductService);
  private readonly clients = inject(ClientService);
  private readonly dialog = inject(MatDialog);
  private readonly notify = inject(NotificationService);
  private readonly auth = inject(AuthService);

  private readonly searchInput = viewChild<ElementRef<HTMLInputElement>>('searchInput');
  private readonly clientInput = viewChild<ElementRef<HTMLInputElement>>('clientInput');
  private readonly trigger = viewChild(MatAutocompleteTrigger);

  readonly columns = ['product', 'quantity', 'price', 'total', 'remove'];
  readonly fromCents = fromCents;

  // Sucursal: un vendedor con sucursal asignada no puede cambiarla.
  readonly fixedBranch = this.auth.session()?.branchId != null && !this.auth.hasAnyRole(['ADMINISTRADOR']);
  readonly branches = signal<Branch[]>([]);
  readonly branchId = signal<number | null>(this.initialBranch());
  readonly branchName = computed(
    () => this.branches().find((b) => b.branchId === this.branchId())?.name ?? this.auth.session()?.branchName ?? ''
  );

  readonly search = new FormControl('', { nonNullable: true });
  readonly suggestions = toSignal(
    this.search.valueChanges.pipe(
      debounceTime(250),
      map((v) => v.trim()),
      distinctUntilChanged(),
      filter((v) => !/^\d*\*?$/.test(v)),
      switchMap((v) => (v.length < 2 ? of([]) : this.lookup(v)))
    ),
    { initialValue: [] as Product[] }
  );

  readonly cart = signal<CartLine[]>(this.readCart());
  readonly lastAddedId = signal<number | null>(null);
  readonly client = signal<Client | null>(null);
  readonly clientId = new FormControl('', { nonNullable: true });
  readonly busy = signal(false);

  readonly totals = computed(() =>
    cartTotals(this.cart().map((l) => ({ unitPrice: l.product.retailPrice, taxRate: l.product.taxRate, quantity: l.quantity })))
  );

  constructor() {
    inject(CompanyService)
      .branches()
      .subscribe((list) => {
        this.branches.set(list);
        if (this.branchId() == null && list.length === 1) {
          this.changeBranch(list[0].branchId);
        }
      });
    // La venta en curso sobrevive a una recarga de la pagina.
    effect(() => localStorage.setItem(CART_KEY, JSON.stringify(this.cart())));
    setTimeout(() => this.focusSearch());
  }

  @HostListener('window:keydown', ['$event'])
  onKey(event: KeyboardEvent): void {
    if (this.dialog.openDialogs.length) {
      return;
    }
    if (event.key === 'F2') {
      event.preventDefault();
      this.focusSearch();
    } else if (event.key === 'F4') {
      event.preventDefault();
      this.clientInput()?.nativeElement.focus();
    } else if (event.key === 'F12') {
      event.preventDefault();
      this.checkout();
    }
  }

  ticketSettings(): void {
    this.dialog
      .open(TicketSettingsDialogComponent, { width: '480px', maxWidth: '95vw' })
      .afterClosed()
      .subscribe(() => this.focusSearch());
  }

  changeBranch(id: number): void {
    this.branchId.set(id);
    localStorage.setItem(BRANCH_KEY, String(id));
  }

  // ---- productos ----

  /** Enter en el buscador: "3*7861234" = 3 unidades; primero se busca por codigo exacto. */
  submitSearch(): void {
    const raw = this.search.value.trim();
    if (!raw || this.trigger()?.activeOption) {
      return; // Enter sobre una opcion de la lista: la agrega pick().
    }
    const match = /^(\d{1,4})\*(.+)$/.exec(raw);
    const quantity = match ? Number(match[1]) : 1;
    const term = (match ? match[2] : raw).trim();
    if (quantity < 1) {
      return;
    }
    this.busy.set(true);
    this.products
      .byBarcode(term)
      .pipe(catchError(() => this.lookup(term).pipe(map((list) => (list.length === 1 ? list[0] : list)))))
      .subscribe((result) => {
        this.busy.set(false);
        if (Array.isArray(result)) {
          if (result.length === 0) {
            this.notify.error(`No se encontro "${term}"`);
            this.searchInput()?.nativeElement.select();
          } else {
            this.notify.info('Hay varios productos; elija uno de la lista');
            this.trigger()?.openPanel();
          }
          return;
        }
        this.add(result, quantity);
      });
  }

  pick(product: Product): void {
    const match = /^(\d{1,4})\*/.exec(this.search.value.trim());
    this.add(product, match ? Number(match[1]) || 1 : 1);
  }

  add(product: Product, quantity = 1): void {
    this.cart.update((lines) => {
      const existing = lines.find((l) => l.product.productId === product.productId);
      if (existing) {
        return lines.map((l) => (l === existing ? { ...l, quantity: l.quantity + quantity } : l));
      }
      return [...lines, { product, quantity }];
    });
    this.lastAddedId.set(product.productId);
    this.search.setValue('');
    this.focusSearch();
  }

  setQuantity(line: CartLine, value: string | number): void {
    const quantity = Math.floor(Number(value));
    if (!Number.isFinite(quantity) || quantity < 1) {
      this.remove(line);
      return;
    }
    this.cart.update((lines) => lines.map((l) => (l === line ? { ...l, quantity: Math.min(quantity, 100000) } : l)));
  }

  remove(line: CartLine): void {
    this.cart.update((lines) => lines.filter((l) => l !== line));
    this.focusSearch();
  }

  clear(): void {
    if (this.cart().length && !confirm('Cancelar la venta en curso?')) {
      return;
    }
    this.reset();
  }

  lineTotal(line: CartLine): number {
    return fromCents(cartTotals([{ unitPrice: line.product.retailPrice, taxRate: line.product.taxRate, quantity: line.quantity }]).total);
  }

  // ---- cliente ----

  findClient(): void {
    const id = this.clientId.value.trim();
    if (!id) {
      this.client.set(null);
      return;
    }
    this.clients.byIdentification(id).subscribe({
      next: (c) => {
        if (!c.active) {
          this.notify.error('El cliente esta inactivo');
          return;
        }
        this.client.set(c.person.identification === CONSUMIDOR_FINAL ? null : c);
        this.focusSearch();
      },
      error: (err) => {
        if (err?.status === 404 && confirm(`No existe un cliente con la identificacion ${id}. Registrarlo ahora?`)) {
          this.newClient();
        } else if (err?.status !== 404) {
          this.notify.error(errorMessage(err, 'No se pudo buscar el cliente'));
        }
      },
    });
  }

  newClient(): void {
    this.dialog
      .open(ClientDialogComponent, { data: null, width: '720px', maxWidth: '95vw' })
      .afterClosed()
      .subscribe((saved: Client | undefined) => {
        if (saved) {
          this.client.set(saved);
          this.clientId.setValue(saved.person.identification);
        }
        this.focusSearch();
      });
  }

  removeClient(): void {
    this.client.set(null);
    this.clientId.setValue('');
  }

  // ---- cobro ----

  checkout(): void {
    const branchId = this.branchId();
    if (!this.cart().length) {
      this.notify.info('Agregue productos a la venta');
      return;
    }
    if (branchId == null) {
      this.notify.error('Elija la sucursal');
      return;
    }
    const data: CheckoutData = {
      branchId,
      client: this.client(),
      totalCents: this.totals().total,
      lines: this.cart().map((l) => ({ productId: l.product.productId, quantity: l.quantity })),
    };
    this.dialog
      .open(CheckoutDialogComponent, { data, width: '560px', maxWidth: '95vw', autoFocus: false })
      .afterClosed()
      .subscribe((sale: Sale | undefined) => {
        if (sale) {
          this.reset();
        } else {
          this.focusSearch();
        }
      });
  }

  private reset(): void {
    this.cart.set([]);
    this.lastAddedId.set(null);
    this.removeClient();
    this.search.setValue('');
    this.focusSearch();
  }

  private lookup(term: string): Observable<Product[]> {
    return this.products
      .search({ q: term, categoryId: null, includeInactive: false }, 0, 10)
      .pipe(
        map((page) => page.content),
        catchError(() => of([]))
      );
  }

  private focusSearch(): void {
    this.searchInput()?.nativeElement.focus();
  }

  private initialBranch(): number | null {
    const session = this.auth.session();
    if (this.fixedBranch || (session?.branchId != null && !localStorage.getItem(BRANCH_KEY))) {
      return session!.branchId;
    }
    const saved = Number(localStorage.getItem(BRANCH_KEY));
    return saved > 0 ? saved : session?.branchId ?? null;
  }

  private readCart(): CartLine[] {
    try {
      const raw = localStorage.getItem(CART_KEY);
      const lines = raw ? (JSON.parse(raw) as CartLine[]) : [];
      return Array.isArray(lines) ? lines.filter((l) => l?.product?.productId && l.quantity > 0) : [];
    } catch {
      return [];
    }
  }
}
