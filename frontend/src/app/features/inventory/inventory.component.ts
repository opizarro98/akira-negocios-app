import { Component, DestroyRef, OnInit, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { DatePipe } from '@angular/common';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { MatDialog } from '@angular/material/dialog';
import { PageEvent } from '@angular/material/paginator';
import { TablerIconsModule } from 'angular-tabler-icons';
import { debounceTime, distinctUntilChanged } from 'rxjs';
import { MaterialModule } from 'src/app/material.module';
import { AuthService } from 'src/app/core/auth/auth.service';
import { errorMessage } from 'src/app/core/api/api-error';
import { NotificationService } from 'src/app/services/notification.service';
import { Branch, CompanyService } from '../company/company.service';
import { InventoryService, Movement, MovementType, StockItem } from './inventory.service';
import { MovementDialogComponent, MovementDialogData } from './movement-dialog.component';

const BRANCH_KEY = 'akira_branch';

/** Stock por sucursal, alertas de stock minimo, entradas/salidas y kardex. */
@Component({
  selector: 'app-inventory',
  imports: [ReactiveFormsModule, MaterialModule, TablerIconsModule, DatePipe],
  templateUrl: './inventory.component.html',
  styles: [
    `
      .low-stock td { background: rgba(250, 137, 107, 0.12); }
      .badge-low { color: #fa896b; font-weight: 600; }
    `,
  ],
})
export class InventoryComponent implements OnInit {
  private readonly service = inject(InventoryService);
  private readonly companyService = inject(CompanyService);
  private readonly dialog = inject(MatDialog);
  private readonly notify = inject(NotificationService);
  private readonly auth = inject(AuthService);
  private readonly destroyRef = inject(DestroyRef);

  readonly canMove = this.auth.hasAnyRole(['ADMINISTRADOR', 'BODEGUERO']);
  readonly stockColumns = this.canMove
    ? ['product', 'category', 'stock', 'minimum', 'actions']
    : ['product', 'category', 'stock', 'minimum'];
  readonly movementColumns = ['date', 'product', 'type', 'quantity', 'stockAfter', 'reason', 'user'];

  readonly branches = signal<Branch[]>([]);
  readonly branchId = signal<number | null>(null);
  readonly branchName = computed(() => this.branches().find((b) => b.branchId === this.branchId())?.name ?? '');

  readonly search = new FormControl('', { nonNullable: true });
  readonly lowOnly = signal(false);
  readonly stock = signal<StockItem[]>([]);
  readonly stockTotal = signal(0);
  readonly stockPage = signal(0);
  readonly stockSize = signal(50);
  readonly lowCount = signal(0);
  readonly loading = signal(false);

  readonly movements = signal<Movement[]>([]);
  readonly movementTotal = signal(0);
  readonly movementPage = signal(0);
  readonly movementSize = signal(20);
  readonly productFilter = signal<StockItem | null>(null);
  readonly tab = signal(0);

  ngOnInit(): void {
    this.companyService.branches().subscribe({
      next: (branches) => {
        this.branches.set(branches);
        const saved = Number(localStorage.getItem(BRANCH_KEY));
        const preferred = [saved, this.auth.session()?.branchId].find((id) =>
          branches.some((b) => b.branchId === id)
        );
        const initial = preferred ?? branches[0]?.branchId ?? null;
        if (initial != null) {
          this.selectBranch(initial);
        }
      },
      error: (err) => this.notify.error(errorMessage(err, 'No se pudieron cargar las sucursales')),
    });
    this.search.valueChanges
      .pipe(debounceTime(300), distinctUntilChanged(), takeUntilDestroyed(this.destroyRef))
      .subscribe(() => {
        this.stockPage.set(0);
        this.loadStock();
      });
  }

  selectBranch(id: number): void {
    this.branchId.set(id);
    localStorage.setItem(BRANCH_KEY, String(id));
    this.stockPage.set(0);
    this.movementPage.set(0);
    this.refresh();
  }

  refresh(): void {
    this.loadStock();
    this.loadLowCount();
    this.loadMovements();
  }

  loadStock(): void {
    const branchId = this.branchId();
    if (branchId == null) {
      return;
    }
    this.loading.set(true);
    this.service.stock(branchId, this.search.value, this.lowOnly(), this.stockPage(), this.stockSize()).subscribe({
      next: (page) => {
        this.stock.set(page.content);
        this.stockTotal.set(page.totalElements);
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        this.notify.error(errorMessage(err, 'No se pudo cargar el stock'));
      },
    });
  }

  private loadLowCount(): void {
    const branchId = this.branchId();
    if (branchId != null) {
      this.service.stock(branchId, '', true, 0, 1).subscribe((page) => this.lowCount.set(page.totalElements));
    }
  }

  loadMovements(): void {
    const branchId = this.branchId();
    if (branchId == null) {
      return;
    }
    const productId = this.productFilter()?.productId ?? null;
    this.service.movements(branchId, productId, this.movementPage(), this.movementSize()).subscribe({
      next: (page) => {
        this.movements.set(page.content);
        this.movementTotal.set(page.totalElements);
      },
      error: (err) => this.notify.error(errorMessage(err, 'No se pudieron cargar los movimientos')),
    });
  }

  toggleLow(value: boolean): void {
    this.lowOnly.set(value);
    this.stockPage.set(0);
    this.loadStock();
  }

  changeStockPage(event: PageEvent): void {
    this.stockPage.set(event.pageIndex);
    this.stockSize.set(event.pageSize);
    this.loadStock();
  }

  changeMovementPage(event: PageEvent): void {
    this.movementPage.set(event.pageIndex);
    this.movementSize.set(event.pageSize);
    this.loadMovements();
  }

  showHistory(item: StockItem | null): void {
    this.productFilter.set(item);
    this.movementPage.set(0);
    this.loadMovements();
  }

  move(item: StockItem, type: MovementType): void {
    const branchId = this.branchId();
    if (branchId == null) {
      return;
    }
    const data: MovementDialogData = { branchId, branchName: this.branchName(), item, type };
    this.dialog
      .open(MovementDialogComponent, { data, width: '440px', maxWidth: '95vw' })
      .afterClosed()
      .subscribe((saved) => saved && this.refresh());
  }
}
