import { Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MAT_DIALOG_DATA, MatDialogRef } from '@angular/material/dialog';
import { DecimalPipe } from '@angular/common';
import { MaterialModule } from 'src/app/material.module';
import { errorMessage } from 'src/app/core/api/api-error';
import { NotificationService } from 'src/app/services/notification.service';
import { blankToNull, fromIsoDate, toIsoDate } from 'src/app/shared/forms';
import { Category, CategoryService } from '../categories/category.service';
import { CompanyService } from '../company/company.service';
import { Supplier, SupplierService } from '../suppliers/supplier.service';
import { Product, ProductService, ProductType } from './product.service';

const MONEY = [Validators.min(0), Validators.pattern(/^\d+(\.\d{1,2})?$/)];

@Component({
  selector: 'app-product-dialog',
  imports: [ReactiveFormsModule, MaterialModule, DecimalPipe],
  templateUrl: './product-dialog.component.html',
})
export class ProductDialogComponent {
  readonly product = inject<Product | null>(MAT_DIALOG_DATA);
  private readonly ref = inject(MatDialogRef<ProductDialogComponent>);
  private readonly service = inject(ProductService);
  private readonly notify = inject(NotificationService);
  private readonly fb = inject(FormBuilder);

  readonly categories = signal<Category[]>([]);
  readonly suppliers = signal<Supplier[]>([]);
  readonly taxOptions = signal<number[]>([0, 15]);
  /** Si la tienda controla vencimientos; si no, el campo se oculta (una fecha ya guardada se conserva). */
  readonly trackExpiration = signal(true);
  readonly typeOptions: { value: ProductType; label: string }[] = [
    { value: 'NORMAL', label: 'Normal' },
    { value: 'SUBPRODUCTO', label: 'Subproducto' },
    { value: 'COMBO', label: 'Combo' },
  ];
  readonly saving = signal(false);

  readonly form = this.fb.group({
    name: ['', [Validators.required, Validators.maxLength(150)]],
    barcode: ['', Validators.maxLength(100)],
    categoryId: [null as number | null, Validators.required],
    supplierId: [null as number | null],
    type: ['NORMAL' as ProductType, Validators.required],
    purchasePrice: [null as number | null, MONEY],
    retailPrice: [null as number | null, [Validators.required, Validators.min(0.01), ...MONEY]],
    wholesalePrice: [null as number | null, MONEY],
    taxRate: [15, Validators.required],
    minimumStock: [0, [Validators.required, Validators.min(0)]],
    expirationDate: [null as Date | null],
    description: ['', Validators.maxLength(500)],
  });

  private readonly values = toSignal(this.form.valueChanges, { initialValue: this.form.value });

  /** Precio final al publico, calculado igual que en el backend. */
  readonly priceWithTax = computed(() => {
    const v = this.values();
    const price = Number(v.retailPrice) || 0;
    const rate = Number(v.taxRate) || 0;
    return Math.round(price * (1 + rate / 100) * 100) / 100;
  });

  constructor() {
    inject(CategoryService)
      .findAll()
      .subscribe((data) => this.categories.set(data));
    inject(SupplierService)
      .findAll()
      .subscribe((data) => this.suppliers.set(data));

    const p = this.product;
    if (p) {
      this.form.patchValue({
        ...p,
        barcode: p.barcode ?? '',
        description: p.description ?? '',
        expirationDate: fromIsoDate(p.expirationDate),
      });
      this.addTaxOption(p.taxRate);
    }
    inject(CompanyService)
      .get()
      .subscribe({
        next: (company) => {
          this.trackExpiration.set(company.trackExpiration);
          if (!p) {
            // Producto nuevo: IVA vigente de la empresa por defecto.
            this.addTaxOption(company.ivaRate);
            this.form.controls.taxRate.setValue(company.ivaRate);
          }
        },
        error: () => undefined,
      });
  }

  private addTaxOption(rate: number): void {
    if (!this.taxOptions().includes(rate)) {
      this.taxOptions.update((list) => [...list, rate].sort((a, b) => a - b));
    }
  }

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.notify.error('Revise los campos marcados');
      return;
    }
    const v = this.form.getRawValue();
    const request = {
      name: v.name!.trim(),
      description: blankToNull(v.description),
      purchasePrice: v.purchasePrice,
      retailPrice: v.retailPrice!,
      wholesalePrice: v.wholesalePrice,
      taxRate: v.taxRate!,
      expirationDate: toIsoDate(v.expirationDate),
      barcode: blankToNull(v.barcode),
      type: v.type!,
      minimumStock: v.minimumStock!,
      categoryId: v.categoryId!,
      supplierId: v.supplierId,
    };
    const action = this.product
      ? this.service.update(this.product.productId, request)
      : this.service.create(request);
    this.saving.set(true);
    action.subscribe({
      next: (saved) => {
        this.notify.success(this.product ? 'Producto actualizado' : 'Producto creado');
        this.ref.close(saved);
      },
      error: (err) => {
        this.saving.set(false);
        this.notify.error(errorMessage(err, 'No se pudo guardar el producto'));
      },
    });
  }
}
