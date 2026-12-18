import { Component, ElementRef, computed, effect, inject, signal, viewChild } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { FormBuilder, FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { toSignal } from '@angular/core/rxjs-interop';
import { MatDialog } from '@angular/material/dialog';
import { Observable, catchError, debounceTime, distinctUntilChanged, map, of, switchMap } from 'rxjs';
import { TablerIconsModule } from 'angular-tabler-icons';
import { MaterialModule } from 'src/app/material.module';
import { AuthService } from 'src/app/core/auth/auth.service';
import { errorMessage } from 'src/app/core/api/api-error';
import { NotificationService } from 'src/app/services/notification.service';
import { blankToNull, fromIsoDate, toIsoDate } from 'src/app/shared/forms';
import { BankAccount, BankAccountService } from '../company/bank-account.service';
import { Branch, CompanyService } from '../company/company.service';
import { CashService, CashSession } from '../cash/cash.service';
import { Product, ProductService } from '../products/product.service';
import { PaymentMethod } from '../sales/sale.service';
import { Supplier, SupplierService } from '../suppliers/supplier.service';
import { LOW_MARGIN, PurchaseService, marginPercent } from './purchase.service';
import { PaymentSourceComponent } from './payment-source.component';
import { PurchaseDetailDialogComponent } from './purchase-detail-dialog.component';

const DRAFT_KEY = 'akira_purchase_draft';
const BRANCH_KEY = 'akira_branch';
const DEFAULT_CREDIT_DAYS = 30;

/** Linea en edicion. previousCost es el costo que tiene el producto hoy. */
interface DraftLine {
  productId: number;
  name: string;
  barcode: string | null;
  taxRate: number;
  retailPrice: number;
  previousCost: number | null;
  quantity: number;
  unitCost: number;
}

interface Draft {
  supplierId: number | null;
  branchId: number | null;
  invoiceNumber: string;
  invoiceDate: string | null;
  lines: DraftLine[];
}

function round2(value: number): number {
  return Math.round((value + Number.EPSILON) * 100) / 100;
}

/** Registro de una factura de compra: ingreso de mercaderia, costo y forma de pago. */
@Component({
  selector: 'app-purchase-form',
  imports: [ReactiveFormsModule, MaterialModule, TablerIconsModule, RouterLink, DecimalPipe, PaymentSourceComponent],
  templateUrl: './purchase-form.component.html',
  styleUrl: './purchase-form.component.scss',
})
export class PurchaseFormComponent {
  private readonly auth = inject(AuthService);
  private readonly service = inject(PurchaseService);
  private readonly products = inject(ProductService);
  private readonly notify = inject(NotificationService);
  private readonly router = inject(Router);
  private readonly dialog = inject(MatDialog);
  private readonly searchInput = viewChild<ElementRef<HTMLInputElement>>('searchInput');

  readonly lowMargin = LOW_MARGIN;
  readonly today = new Date();
  readonly fixedBranch = this.auth.session()?.branchId != null && !this.auth.hasAnyRole(['ADMINISTRADOR']);
  readonly fixedBranchName = this.auth.session()?.branchName ?? '';
  readonly branches = signal<Branch[]>([]);
  readonly suppliers = signal<Supplier[]>([]);
  readonly accounts = signal<BankAccount[]>([]);
  readonly cash = signal<CashSession | null | undefined>(undefined);
  readonly saving = signal(false);
  readonly busy = signal(false);

  private readonly draft = this.readDraft();
  readonly lines = signal<DraftLine[]>(this.draft.lines);
  readonly lastAddedId = signal<number | null>(null);

  readonly header = inject(FormBuilder).group({
    supplier: new FormControl<Supplier | string | null>(null, Validators.required),
    branchId: [
      this.fixedBranch
        ? this.auth.session()!.branchId
        : this.draft.branchId ?? (Number(localStorage.getItem(BRANCH_KEY)) || this.auth.session()?.branchId || null),
      Validators.required,
    ],
    invoiceNumber: [this.draft.invoiceNumber, Validators.maxLength(50)],
    invoiceDate: [fromIsoDate(this.draft.invoiceDate) ?? new Date(), Validators.required],
    credit: [false],
    dueDate: [null as Date | null],
    remarks: ['', Validators.maxLength(500)],
  });
  readonly payment = inject(FormBuilder).group({
    method: ['EFECTIVO' as PaymentMethod, Validators.required],
    bankAccountId: [null as number | null],
    fromCash: [false],
  });

  private readonly supplierValue = toSignal(this.header.controls.supplier.valueChanges, { initialValue: null });
  readonly supplier = computed(() => {
    const v = this.supplierValue();
    return v && typeof v === 'object' ? v : null;
  });
  readonly supplierOptions = computed(() => {
    const v = this.supplierValue();
    const term = (typeof v === 'string' ? v : '').trim().toLowerCase();
    const list = this.suppliers();
    return term
      ? list.filter((s) => s.companyName.toLowerCase().includes(term) || s.person.identification.includes(term)).slice(0, 30)
      : list.slice(0, 30);
  });
  readonly credit = toSignal(this.header.controls.credit.valueChanges, { initialValue: false });
  private readonly invoiceDate = toSignal(this.header.controls.invoiceDate.valueChanges, {
    initialValue: this.header.controls.invoiceDate.value,
  });
  private readonly branchValue = toSignal(this.header.controls.branchId.valueChanges, {
    initialValue: this.header.controls.branchId.value,
  });
  private readonly invoiceNumberValue = toSignal(this.header.controls.invoiceNumber.valueChanges, {
    initialValue: this.header.controls.invoiceNumber.value,
  });
  private readonly method = toSignal(this.payment.controls.method.valueChanges, { initialValue: 'EFECTIVO' as PaymentMethod | null });
  private readonly fromCash = toSignal(this.payment.controls.fromCash.valueChanges, { initialValue: false as boolean | null });
  /** El usuario cambio el vencimiento a mano: ya no se recalcula. */
  private dueTouched = false;

  readonly search = new FormControl('', { nonNullable: true });
  readonly suggestions = toSignal(
    this.search.valueChanges.pipe(
      debounceTime(250),
      map((v) => v.trim()),
      distinctUntilChanged(),
      switchMap((v) => (v.length < 2 ? of([]) : this.lookup(v)))
    ),
    { initialValue: [] as Product[] }
  );

  readonly totals = computed(() => {
    let taxed = 0;
    let zero = 0;
    let tax = 0;
    for (const l of this.lines()) {
      const base = round2(l.quantity * l.unitCost);
      if (l.taxRate > 0) {
        taxed += base;
        tax += round2((base * l.taxRate) / 100);
      } else {
        zero += base;
      }
    }
    taxed = round2(taxed);
    zero = round2(zero);
    tax = round2(tax);
    return { taxed, zero, tax, total: round2(taxed + zero + tax), units: this.lines().reduce((a, l) => a + l.quantity, 0) };
  });
  readonly lowMarginCount = computed(
    () => this.lines().filter((l) => (marginPercent(l.retailPrice, l.unitCost) ?? 100) < LOW_MARGIN).length
  );

  /** Lo que impide guardar, para mostrarlo junto al boton. */
  readonly problem = computed(() => {
    if (!this.supplier()) {
      return 'Elija el proveedor';
    }
    if (!this.lines().length) {
      return 'Agregue los productos de la factura';
    }
    if (this.lines().some((l) => !(l.quantity >= 1) || !(l.unitCost >= 0))) {
      return 'Revise las cantidades y los costos';
    }
    if (!this.credit() && this.method() === 'EFECTIVO' && this.fromCash()) {
      const c = this.cash();
      if (c === null) {
        return 'Abra su caja para pagar con su efectivo';
      }
      if (c && this.totals().total > c.expectedCash + 0.0001) {
        return 'No alcanza el efectivo de su caja';
      }
    }
    return null;
  });

  constructor() {
    const company = inject(CompanyService);
    company.branches().subscribe((list) => {
      this.branches.set(list);
      const current = this.header.controls.branchId.value;
      if (!this.fixedBranch && (current == null || !list.some((b) => b.branchId === current)) && list.length) {
        this.header.controls.branchId.setValue(list[0].branchId);
      }
    });
    inject(SupplierService)
      .findAll()
      .subscribe((list) => {
        this.suppliers.set(list);
        const saved = list.find((s) => s.supplierId === this.draft.supplierId);
        if (saved) {
          this.header.controls.supplier.setValue(saved);
        }
      });
    inject(BankAccountService)
      .findAll()
      .subscribe({ next: (list) => this.accounts.set(list), error: () => this.accounts.set([]) });
    inject(CashService)
      .current()
      .subscribe({ next: (s) => this.cash.set(s), error: () => this.cash.set(null) });

    // Vencimiento por defecto: fecha de la factura mas los dias de credito del proveedor.
    effect(() => {
      const supplier = this.supplier();
      const date = this.invoiceDate();
      if (this.credit() && date && !this.dueTouched) {
        const due = new Date(date);
        due.setDate(due.getDate() + (supplier?.creditDays || DEFAULT_CREDIT_DAYS));
        this.header.controls.dueDate.setValue(due, { emitEvent: false });
      }
    });
    // La compra en curso sobrevive a una recarga.
    effect(() => {
      const draft: Draft = {
        supplierId: this.supplier()?.supplierId ?? null,
        branchId: this.branchValue(),
        invoiceNumber: this.invoiceNumberValue() ?? '',
        invoiceDate: toIsoDate(this.invoiceDate()),
        lines: this.lines(),
      };
      localStorage.setItem(DRAFT_KEY, JSON.stringify(draft));
    });
  }

  supplierLabel(s: Supplier | string | null): string {
    return s && typeof s === 'object' ? s.companyName : (s ?? '');
  }

  markDueTouched(): void {
    this.dueTouched = true;
  }

  marginOf(line: DraftLine): number | null {
    return marginPercent(line.retailPrice, line.unitCost);
  }

  /** Enter: un codigo de barras exacto se agrega directo; si hay una sola sugerencia, esa. */
  submitSearch(): void {
    const term = this.search.value.trim();
    if (!term) {
      return;
    }
    this.busy.set(true);
    this.products
      .byBarcode(term)
      .pipe(catchError(() => this.lookup(term).pipe(map((list) => (list.length === 1 ? list[0] : null)))))
      .subscribe((p) => {
        this.busy.set(false);
        if (p) {
          this.pick(p);
        } else {
          this.notify.error(`No se encontro un producto unico para "${term}". Elijalo de la lista.`);
        }
      });
  }

  pick(product: Product): void {
    this.lines.update((lines) => {
      const existing = lines.find((l) => l.productId === product.productId);
      if (existing) {
        return lines.map((l) => (l === existing ? { ...l, quantity: l.quantity + 1 } : l));
      }
      return [
        ...lines,
        {
          productId: product.productId,
          name: product.name,
          barcode: product.barcode,
          taxRate: product.taxRate,
          retailPrice: product.retailPrice,
          previousCost: product.purchasePrice,
          quantity: 1,
          unitCost: product.purchasePrice ?? 0,
        },
      ];
    });
    this.lastAddedId.set(product.productId);
    this.search.setValue('');
    setTimeout(() => this.searchInput()?.nativeElement.focus());
  }

  setQuantity(line: DraftLine, value: string): void {
    const quantity = Math.floor(Number(value));
    this.lines.update((lines) => lines.map((l) => (l.productId === line.productId ? { ...l, quantity } : l)));
  }

  setCost(line: DraftLine, value: string): void {
    const unitCost = round2(Number(value));
    this.lines.update((lines) => lines.map((l) => (l.productId === line.productId ? { ...l, unitCost } : l)));
  }

  remove(line: DraftLine): void {
    this.lines.update((lines) => lines.filter((l) => l.productId !== line.productId));
  }

  discard(): void {
    this.lines.set([]);
    this.header.reset({ supplier: null, branchId: this.header.controls.branchId.value, invoiceNumber: '', invoiceDate: new Date(), credit: false, dueDate: null, remarks: '' });
    this.payment.reset({ method: 'EFECTIVO', bankAccountId: null, fromCash: false });
    this.dueTouched = false;
    localStorage.removeItem(DRAFT_KEY);
  }

  save(): void {
    if (this.header.invalid) {
      this.header.markAllAsTouched();
      return;
    }
    if (this.problem() || this.saving()) {
      return;
    }
    const h = this.header.getRawValue();
    const p = this.payment.getRawValue();
    const branchId = h.branchId!;
    this.saving.set(true);
    this.service
      .create({
        supplierId: this.supplier()!.supplierId,
        branchId,
        invoiceNumber: blankToNull(h.invoiceNumber),
        invoiceDate: toIsoDate(h.invoiceDate)!,
        lines: this.lines().map((l) => ({ productId: l.productId, quantity: l.quantity, unitCost: l.unitCost })),
        credit: !!h.credit,
        dueDate: h.credit ? toIsoDate(h.dueDate) : null,
        payment: h.credit
          ? null
          : {
              amount: null,
              method: p.method!,
              bankAccountId: p.method !== 'EFECTIVO' ? p.bankAccountId : null,
              fromCash: p.method === 'EFECTIVO' && !!p.fromCash,
              notes: null,
            },
        remarks: blankToNull(h.remarks),
      })
      .subscribe({
        next: (purchase) => {
          localStorage.removeItem(DRAFT_KEY);
          if (!this.fixedBranch) {
            localStorage.setItem(BRANCH_KEY, String(branchId));
          }
          this.notify.success(`Compra #${purchase.purchaseId} registrada: ingresaron ${this.totals().units} unidades`);
          this.router.navigate(['/compras']).then(() =>
            this.dialog.open(PurchaseDetailDialogComponent, { data: purchase.purchaseId, width: '760px', maxWidth: '95vw' })
          );
        },
        error: (err) => {
          this.saving.set(false);
          this.notify.error(errorMessage(err, 'No se pudo registrar la compra'), 6000);
        },
      });
  }

  private lookup(q: string): Observable<Product[]> {
    return this.products.search({ q, categoryId: null, includeInactive: false }, 0, 10).pipe(
      map((page) => page.content),
      catchError(() => of([]))
    );
  }

  private readDraft(): Draft {
    try {
      const draft = JSON.parse(localStorage.getItem(DRAFT_KEY) ?? 'null') as Draft | null;
      if (draft && Array.isArray(draft.lines)) {
        return draft;
      }
    } catch {
      // borrador danado: se descarta
    }
    return { supplierId: null, branchId: null, invoiceNumber: '', invoiceDate: null, lines: [] };
  }
}
