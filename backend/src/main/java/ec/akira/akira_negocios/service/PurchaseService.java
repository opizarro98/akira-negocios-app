package ec.akira.akira_negocios.service;

import java.time.LocalDate;

import ec.akira.akira_negocios.model.dto.common.PageResponse;
import ec.akira.akira_negocios.model.dto.purchase.PayableSummary;
import ec.akira.akira_negocios.model.dto.purchase.PurchaseRequest;
import ec.akira.akira_negocios.model.dto.purchase.PurchaseRequest.PurchasePaymentRequest;
import ec.akira.akira_negocios.model.dto.purchase.PurchaseResponse;

/** Compras a proveedor: ingreso de mercaderia, costo y cuentas por pagar. */
public interface PurchaseService {

    /**
     * Registra la compra en una sola transaccion: ingresa el stock (con su movimiento en el
     * kardex), actualiza el ultimo costo de cada producto y registra el pago o la deuda.
     */
    PurchaseResponse create(PurchaseRequest request, String username);

    PurchaseResponse findById(Long id);

    /** onlyPending ordena por vencimiento; si no, las facturas mas recientes primero. */
    PageResponse<PurchaseResponse> search(Long branchId, Long supplierId, boolean onlyPending, LocalDate from,
            LocalDate to, String q, int page, int size);

    PayableSummary payable(Long branchId);

    /** Pago (total o parcial) de una compra a credito. */
    PurchaseResponse pay(Long id, PurchasePaymentRequest request, String username);
}
