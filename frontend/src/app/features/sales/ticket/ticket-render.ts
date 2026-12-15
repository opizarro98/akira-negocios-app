import type { Branch, Company } from '../../company/company.service';
import type { PaymentMethod, Sale } from '../sale.service';
import type { TicketSettings } from './ticket-settings';

const PAYMENT_LABELS: Record<PaymentMethod, string> = {
  EFECTIVO: 'Efectivo',
  TARJETA: 'Tarjeta',
  TRANSFERENCIA: 'Transferencia',
  QR: 'QR',
};

/**
 * Documento HTML del ticket para impresora termica (58 u 80 mm). Funcion pura: no depende
 * de Angular, para poder probarla sola. Todo texto que viene de datos se escapa.
 */
export function renderTicket(
  sale: Sale,
  company: Company | null,
  branch: Branch | null,
  settings: TicketSettings,
  reprint = false
): string {
  const narrow = settings.paper === 58;
  // Area imprimible tipica: 48 mm en papel de 58 y 72 mm en papel de 80.
  const width = narrow ? 48 : 72;
  const font = narrow ? 11 : 12;

  const header: string[] = [];
  if (company) {
    if (company.logo) {
      header.push(`<img class="logo" src="${esc(company.logo)}" alt="">`);
    }
    header.push(`<div class="big b">${esc(company.name)}</div>`);
    header.push(`<div>RUC ${esc(company.ruc)}</div>`);
    header.push(`<div>${esc(company.address)}</div>`);
  }
  if (branch) {
    header.push(`<div>${esc(branch.name)}${branch.address && branch.address !== company?.address ? ' - ' + esc(branch.address) : ''}</div>`);
  }
  const phones = [branch?.mobilePhone ?? company?.mobilePhone, branch?.conventionalPhone ?? company?.conventionalPhone]
    .filter((p): p is string => !!p);
  if (phones.length) {
    header.push(`<div>Tel. ${phones.map(esc).join(' / ')}</div>`);
  }

  const lines = sale.lines
    .map(
      (l) => `
      <div class="item">${esc(l.productName)}${l.taxRate > 0 ? '' : ' <span class="small">(0%)</span>'}</div>
      <div class="row"><span>${l.quantity} x ${money(l.unitPriceWithTax)}</span><span>${money(l.total)}</span></div>
      ${l.discount > 0 ? `<div class="row small"><span>Descuento</span><span>-${money(l.discount)}</span></div>` : ''}`
    )
    .join('');

  const taxRates = [...new Set(sale.lines.filter((l) => l.taxRate > 0).map((l) => l.taxRate))];
  const taxLabel = taxRates.length === 1 ? `IVA ${Number(taxRates[0])}%` : 'IVA';

  const payments = sale.payments
    .map((p) => row(PAYMENT_LABELS[p.method] ?? p.method, money(p.amount)))
    .join('');

  return `<!DOCTYPE html>
<html lang="es"><head><meta charset="utf-8"><title>Ticket ${sale.saleId}</title>
<style>
  @page { size: ${settings.paper}mm auto; margin: 0; }
  * { box-sizing: border-box; }
  html, body { margin: 0; padding: 0; }
  body { width: ${settings.paper}mm; padding: 2mm ${(settings.paper - width) / 2}mm 6mm;
         font: ${font}px/1.3 'Courier New', Courier, monospace; color: #000; }
  .center { text-align: center; }
  .b { font-weight: 700; }
  .big { font-size: ${font + 3}px; }
  .total { font-size: ${font + 5}px; font-weight: 700; }
  .small { font-size: ${font - 2}px; }
  .row { display: flex; justify-content: space-between; gap: 2mm; }
  .row span:last-child { text-align: right; white-space: nowrap; }
  .item { word-break: break-word; }
  hr { border: 0; border-top: 1px dashed #000; margin: 1.5mm 0; }
  .logo { max-width: 60%; max-height: 20mm; margin-bottom: 1mm; }
</style></head>
<body>
  <div class="center">${header.join('\n')}</div>
  <hr>
  <div class="center b">TICKET DE VENTA No. ${sale.saleId}</div>
  ${reprint ? '<div class="center small">*** REIMPRESION ***</div>' : ''}
  ${row('Fecha', esc(formatDate(sale.date)))}
  ${row('Atendido por', esc(sale.sellerName))}
  ${row('Cliente', esc(sale.clientName ?? 'Consumidor final'))}
  ${sale.clientIdentification ? row('CI/RUC', esc(sale.clientIdentification)) : ''}
  <hr>
  ${lines}
  <hr>
  ${row('Subtotal IVA', money(sale.subtotalTaxed))}
  ${row('Subtotal 0%', money(sale.subtotalZero))}
  ${sale.discountTotal > 0 ? row('Descuento', '-' + money(sale.discountTotal)) : ''}
  ${row(taxLabel, money(sale.taxTotal))}
  <div class="row total"><span>TOTAL</span><span>${money(sale.total)}</span></div>
  <hr>
  ${payments}
  ${sale.cashReceived != null ? row('Recibido', money(sale.cashReceived)) : ''}
  ${sale.change != null ? row('Cambio', money(sale.change)) : ''}
  ${sale.creditAmount ? row('A credito', money(sale.creditAmount)) + row('Vence', esc(formatDate(sale.dueDate ?? ''))) : ''}
  ${sale.remarks ? `<hr><div class="small">${esc(sale.remarks)}</div>` : ''}
  <hr>
  ${settings.footer.trim() ? `<div class="center">${esc(settings.footer.trim())}</div>` : ''}
  <div class="center small">Documento sin validez tributaria</div>
</body></html>`;
}

function row(label: string, value: string): string {
  return `<div class="row"><span>${label}</span><span>${value}</span></div>`;
}

function money(value: number): string {
  return '$' + Number(value).toFixed(2);
}

/** "2026-12-14T19:05:33.123" o "2026-12-14" -> "14/12/2026 19:05" / "14/12/2026". */
function formatDate(iso: string): string {
  const m = /^(\d{4})-(\d{2})-(\d{2})(?:T(\d{2}):(\d{2}))?/.exec(iso);
  if (!m) {
    return iso;
  }
  return `${m[3]}/${m[2]}/${m[1]}${m[4] ? ` ${m[4]}:${m[5]}` : ''}`;
}

function esc(text: string): string {
  return text
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}
