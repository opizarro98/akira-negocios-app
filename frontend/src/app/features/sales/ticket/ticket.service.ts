import { Injectable, inject } from '@angular/core';
import { Observable, catchError, forkJoin, map, of, shareReplay } from 'rxjs';
import { Branch, Company, CompanyService } from '../../company/company.service';
import { CashSession } from '../../cash/cash.service';
import { ClientDebt, ClientPayment } from '../../debts/debt.service';
import { Sale } from '../sale.service';
import { renderCashClose, renderDebtPayment, renderTicket } from './ticket-render';
import { TicketSettings, loadTicketSettings } from './ticket-settings';

/**
 * Imprime el ticket con el dialogo de impresion del navegador, en un iframe oculto.
 * Funciona con cualquier impresora termica instalada en el sistema (58 u 80 mm).
 * Para imprimir sin dialogo, abrir Chrome con --kiosk-printing y dejar la termica como
 * impresora predeterminada.
 */
@Injectable({ providedIn: 'root' })
export class TicketService {
  private readonly companyService = inject(CompanyService);

  /** Datos del encabezado; se piden una vez por sesion de la pagina. */
  private readonly header$: Observable<{ company: Company | null; branches: Branch[] }> = forkJoin({
    company: this.companyService.get().pipe(catchError(() => of(null))),
    branches: this.companyService.branches(true).pipe(catchError(() => of([] as Branch[]))),
  }).pipe(shareReplay(1));

  /** settings: para probar una configuracion sin guardarla; por defecto, la guardada. */
  print(sale: Sale, reprint = false, settings?: TicketSettings): void {
    this.header$
      .pipe(
        map(({ company, branches }) =>
          renderTicket(sale, company, branches.find((b) => b.branchId === sale.branchId) ?? null, settings ?? loadTicketSettings(), reprint)
        )
      )
      .subscribe((html) => printHtml(html));
  }

  /** Reporte de cierre de caja (o corte, si sigue abierta). */
  printCashClose(session: CashSession): void {
    this.header$
      .pipe(map(({ company, branches }) =>
        renderCashClose(session, company, branches.find((b) => b.branchId === session.branchId) ?? null, loadTicketSettings())))
      .subscribe((html) => printHtml(html));
  }

  /** Comprobante de abono. La sucursal es la de la venta a credito, si se conoce. */
  printDebtPayment(debt: ClientDebt, payment: ClientPayment): void {
    this.header$
      .pipe(map(({ company, branches }) =>
        renderDebtPayment(debt, payment, company, branches.find((b) => b.branchId === debt.branchId) ?? null, loadTicketSettings())))
      .subscribe((html) => printHtml(html));
  }
}

function printHtml(html: string): void {
  const iframe = document.createElement('iframe');
  iframe.setAttribute('aria-hidden', 'true');
  Object.assign(iframe.style, { position: 'fixed', right: '0', bottom: '0', width: '0', height: '0', border: '0' });
  document.body.appendChild(iframe);
  const doc = iframe.contentDocument;
  const win = iframe.contentWindow;
  if (!doc || !win) {
    iframe.remove();
    return;
  }
  doc.open();
  doc.write(html);
  doc.close();

  let removed = false;
  const cleanup = () => {
    if (!removed) {
      removed = true;
      setTimeout(() => iframe.remove(), 500);
    }
  };
  win.addEventListener('afterprint', cleanup);
  // Espera el logo (si hay) antes de imprimir, sin quedarse colgado si no carga.
  waitImages(doc, 1500).then(() => {
    win.focus();
    win.print();
    setTimeout(cleanup, 60_000);
  });
}

function waitImages(doc: Document, timeoutMs: number): Promise<void> {
  const pending = Array.from(doc.images).filter((img) => !img.complete);
  if (!pending.length) {
    return Promise.resolve();
  }
  const loaded = Promise.all(
    pending.map((img) => new Promise<void>((resolve) => {
      img.onload = img.onerror = () => resolve();
    }))
  ).then(() => undefined);
  return Promise.race([loaded, new Promise<void>((resolve) => setTimeout(resolve, timeoutMs))]);
}
