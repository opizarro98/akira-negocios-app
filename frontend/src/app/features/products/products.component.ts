import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { DecimalPipe } from '@angular/common';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { MatDialog } from '@angular/material/dialog';
import { PageEvent } from '@angular/material/paginator';
import { TablerIconsModule } from 'angular-tabler-icons';
import { debounceTime, distinctUntilChanged } from 'rxjs';
import { MaterialModule } from 'src/app/material.module';
import { AuthService } from 'src/app/core/auth/auth.service';
import { errorMessage } from 'src/app/core/api/api-error';
import { NotificationService } from 'src/app/services/notification.service';
import { Category, CategoryService } from '../categories/category.service';
import { Product, ProductService } from './product.service';
import { ProductDialogComponent } from './product-dialog.component';
import { ProductImportDialogComponent } from './product-import-dialog.component';

@Component({
  selector: 'app-products',
  imports: [ReactiveFormsModule, MaterialModule, TablerIconsModule, DecimalPipe],
  templateUrl: './products.component.html',
})
export class ProductsComponent implements OnInit {
  private readonly service = inject(ProductService);
  private readonly dialog = inject(MatDialog);
  private readonly notify = inject(NotificationService);
  private readonly destroyRef = inject(DestroyRef);

  readonly canEdit = inject(AuthService).hasAnyRole(['ADMINISTRADOR', 'BODEGUERO']);
  readonly columns = this.canEdit
    ? ['name', 'category', 'price', 'tax', 'minimum', 'status', 'actions']
    : ['name', 'category', 'price', 'tax', 'minimum', 'status'];

  readonly search = new FormControl('', { nonNullable: true });
  readonly categoryId = signal<number | null>(null);
  readonly includeInactive = signal(false);
  readonly categories = signal<Category[]>([]);
  readonly products = signal<Product[]>([]);
  readonly total = signal(0);
  readonly pageIndex = signal(0);
  readonly pageSize = signal(20);
  readonly loading = signal(false);

  constructor() {
    inject(CategoryService)
      .findAll()
      .subscribe((data) => this.categories.set(data));
  }

  ngOnInit(): void {
    this.search.valueChanges
      .pipe(debounceTime(300), distinctUntilChanged(), takeUntilDestroyed(this.destroyRef))
      .subscribe(() => this.reload());
    this.load();
  }

  reload(): void {
    this.pageIndex.set(0);
    this.load();
  }

  load(): void {
    this.loading.set(true);
    const filter = { q: this.search.value, categoryId: this.categoryId(), includeInactive: this.includeInactive() };
    this.service.search(filter, this.pageIndex(), this.pageSize()).subscribe({
      next: (page) => {
        this.products.set(page.content);
        this.total.set(page.totalElements);
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        this.notify.error(errorMessage(err, 'No se pudieron cargar los productos'));
      },
    });
  }

  changeCategory(id: number | null): void {
    this.categoryId.set(id);
    this.reload();
  }

  toggleInactive(value: boolean): void {
    this.includeInactive.set(value);
    this.reload();
  }

  changePage(event: PageEvent): void {
    this.pageIndex.set(event.pageIndex);
    this.pageSize.set(event.pageSize);
    this.load();
  }

  open(product: Product | null = null): void {
    this.dialog
      .open(ProductDialogComponent, { data: product, width: '820px', maxWidth: '95vw' })
      .afterClosed()
      .subscribe((saved) => saved && this.load());
  }

  openImport(): void {
    this.dialog
      .open(ProductImportDialogComponent, { width: '960px', maxWidth: '95vw', disableClose: true })
      .afterClosed()
      .subscribe((imported) => imported && this.reload());
  }

  deactivate(product: Product): void {
    if (!confirm(`Desactivar el producto "${product.name}"?`)) {
      return;
    }
    this.service.delete(product.productId).subscribe({
      next: () => {
        this.notify.success('Producto desactivado');
        this.load();
      },
      error: (err) => this.notify.error(errorMessage(err, 'No se pudo desactivar el producto')),
    });
  }
}
