package ec.akira.akira_negocios.service;

import java.time.LocalDate;

import ec.akira.akira_negocios.model.dto.common.PageResponse;
import ec.akira.akira_negocios.model.dto.sale.SaleRequest;
import ec.akira.akira_negocios.model.dto.sale.SaleResponse;
import ec.akira.akira_negocios.model.dto.sale.SaleSummary;

public interface SaleService {

    /**
     * Registra la venta en una sola transaccion: calcula precios e IVA desde el catalogo,
     * descuenta el stock de la sucursal (con su movimiento en el kardex), guarda los pagos y,
     * si es a credito, la deuda del cliente. Si algo falla, no se guarda nada.
     */
    SaleResponse create(SaleRequest request, String username);

    SaleResponse findById(Long id);

    /** Ventas de una sucursal entre dos fechas (inclusive). */
    PageResponse<SaleSummary> search(Long branchId, LocalDate from, LocalDate to, int page, int size);
}
