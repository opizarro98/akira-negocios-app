/**
 * Configuracion del ticket. Se guarda en el navegador porque depende de la impresora
 * conectada a cada caja.
 */
export interface TicketSettings {
  /** Ancho del papel en milimetros. */
  paper: 58 | 80;
  /** Imprimir apenas se confirma la venta. */
  autoPrint: boolean;
  /** Mensaje al pie del ticket. */
  footer: string;
}

const KEY = 'akira_ticket';

export const DEFAULT_TICKET_SETTINGS: TicketSettings = {
  paper: 80,
  autoPrint: false,
  footer: 'Gracias por su compra',
};

export function loadTicketSettings(): TicketSettings {
  try {
    const raw = localStorage.getItem(KEY);
    const saved = raw ? (JSON.parse(raw) as Partial<TicketSettings>) : {};
    return {
      paper: saved.paper === 58 ? 58 : 80,
      autoPrint: saved.autoPrint === true,
      footer: typeof saved.footer === 'string' ? saved.footer : DEFAULT_TICKET_SETTINGS.footer,
    };
  } catch {
    return { ...DEFAULT_TICKET_SETTINGS };
  }
}

export function saveTicketSettings(settings: TicketSettings): void {
  localStorage.setItem(KEY, JSON.stringify(settings));
}
