import { Component, computed, inject, signal } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { MatDialogRef } from '@angular/material/dialog';
import { TablerIconsModule } from 'angular-tabler-icons';
import { MaterialModule } from 'src/app/material.module';
import { errorMessage } from 'src/app/core/api/api-error';
import { NotificationService } from 'src/app/services/notification.service';
import { Branch, CompanyService } from '../company/company.service';
import { ProductImportResult, ProductService } from './product.service';

/** Misma clave que usa Inventario para recordar la sucursal elegida. */
const BRANCH_KEY = 'akira_branch';
const ACCEPTED = ['.csv', '.txt', '.xlsx', '.xls'];
const MAX_BYTES = 5 * 1024 * 1024;

/**
 * Carga masiva de productos desde Excel o CSV en dos pasos: primero se revisa el archivo
 * (el backend no guarda nada) y se muestra que pasara con cada fila; luego se confirma.
 */
@Component({
  selector: 'app-product-import-dialog',
  imports: [MaterialModule, TablerIconsModule, DecimalPipe],
  templateUrl: './product-import-dialog.component.html',
  styles: [
    `
      .drop-zone {
        border: 2px dashed rgba(0, 0, 0, 0.18);
        border-radius: 8px;
        padding: 24px;
        text-align: center;
        cursor: pointer;
        transition: background 0.15s;
      }
      .drop-zone.over,
      .drop-zone:hover { background: rgba(93, 135, 255, 0.06); border-color: #5d87ff; }
      .tag { font-weight: 600; font-size: 12px; white-space: nowrap; }
      .tag-CREAR { color: #13deb9; }
      .tag-ACTUALIZAR { color: #5d87ff; }
      .tag-ERROR { color: #fa896b; }
      .row-error td { background: rgba(250, 137, 107, 0.08); }
      .summary strong { font-size: 18px; }
      .preview { max-height: 45vh; overflow: auto; }
      ul.issues { margin: 4px 0 0; padding-left: 16px; }
    `,
  ],
})
export class ProductImportDialogComponent {
  private readonly ref = inject(MatDialogRef<ProductImportDialogComponent>);
  private readonly service = inject(ProductService);
  private readonly notify = inject(NotificationService);

  readonly columns = ['row', 'product', 'category', 'price', 'stock', 'result'];
  readonly branches = signal<Branch[]>([]);
  readonly branchId = signal<number | null>(null);
  readonly file = signal<File | null>(null);
  readonly preview = signal<ProductImportResult | null>(null);
  readonly onlyErrors = signal(false);
  readonly busy = signal(false);
  readonly dragOver = signal(false);

  readonly valid = computed(() => {
    const p = this.preview();
    return p ? p.created + p.updated : 0;
  });
  readonly visibleRows = computed(() => {
    const rows = this.preview()?.rows ?? [];
    return this.onlyErrors() ? rows.filter((r) => r.action === 'ERROR') : rows;
  });
  readonly branchName = computed(() => this.branches().find((b) => b.branchId === this.branchId())?.name ?? '');

  constructor() {
    inject(CompanyService)
      .branches()
      .subscribe((list) => {
        this.branches.set(list);
        const saved = Number(localStorage.getItem(BRANCH_KEY));
        if (list.some((b) => b.branchId === saved)) {
          this.branchId.set(saved);
        } else if (list.length === 1) {
          // Con una sola sucursal no hay nada que elegir: el stock_inicial va ahi.
          this.branchId.set(list[0].branchId);
        }
      });
  }

  pick(input: HTMLInputElement): void {
    const file = input.files?.[0];
    input.value = '';
    if (file) {
      this.setFile(file);
    }
  }

  drop(event: DragEvent): void {
    event.preventDefault();
    this.dragOver.set(false);
    const file = event.dataTransfer?.files?.[0];
    if (file) {
      this.setFile(file);
    }
  }

  private setFile(file: File): void {
    const name = file.name.toLowerCase();
    if (!ACCEPTED.some((ext) => name.endsWith(ext))) {
      this.notify.error('Use un archivo de Excel (.xlsx, .xls) o CSV');
      return;
    }
    if (file.size > MAX_BYTES) {
      this.notify.error('El archivo es demasiado grande (maximo 5 MB)');
      return;
    }
    this.file.set(file);
    this.preview.set(null);
  }

  changeBranch(id: number | null): void {
    this.branchId.set(id);
    this.preview.set(null);
  }

  back(): void {
    this.preview.set(null);
    this.onlyErrors.set(false);
  }

  /** Paso 1: el backend revisa el archivo sin guardar nada. */
  review(): void {
    const file = this.file();
    if (!file) {
      return;
    }
    this.busy.set(true);
    this.service.importFile(file, this.branchId(), true).subscribe({
      next: (result) => {
        this.preview.set(result);
        this.onlyErrors.set(result.withErrors > 0);
        this.busy.set(false);
      },
      error: (err) => {
        this.busy.set(false);
        this.notify.error(errorMessage(err, 'No se pudo leer el archivo'), 6000);
      },
    });
  }

  /** Paso 2: guarda las filas validas. */
  apply(): void {
    const file = this.file();
    if (!file || this.valid() === 0) {
      return;
    }
    this.busy.set(true);
    this.service.importFile(file, this.branchId(), false).subscribe({
      next: (result) => {
        this.busy.set(false);
        const parts = [`${result.created} nuevos`, `${result.updated} actualizados`];
        if (result.stockLoaded > 0) {
          parts.push(`stock cargado en ${result.stockLoaded}`);
        }
        this.notify.success(`Productos importados: ${parts.join(', ')}`, 5000);
        this.ref.close(true);
      },
      error: (err) => {
        this.busy.set(false);
        this.notify.error(errorMessage(err, 'No se pudo importar el archivo'), 6000);
      },
    });
  }

  downloadTemplate(format: 'xlsx' | 'csv'): void {
    this.service.template(format).subscribe({
      next: (blob) => {
        const url = URL.createObjectURL(blob);
        const link = document.createElement('a');
        link.href = url;
        link.download = `plantilla-productos.${format}`;
        link.click();
        URL.revokeObjectURL(url);
      },
      error: (err) => this.notify.error(errorMessage(err, 'No se pudo descargar la plantilla')),
    });
  }

  actionLabel(action: string): string {
    return action === 'CREAR' ? 'Nuevo' : action === 'ACTUALIZAR' ? 'Actualiza' : 'Error';
  }
}
