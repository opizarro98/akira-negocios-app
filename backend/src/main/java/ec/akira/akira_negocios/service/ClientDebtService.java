package ec.akira.akira_negocios.service;

import ec.akira.akira_negocios.model.dto.common.PageResponse;
import ec.akira.akira_negocios.model.dto.debt.ClientDebtResponse;
import ec.akira.akira_negocios.model.dto.debt.ClientPaymentRequest;

/** Cuentas por cobrar: deudas de clientes por ventas a credito y sus abonos. */
public interface ClientDebtService {

    PageResponse<ClientDebtResponse> search(Long clientId, boolean onlyPending, String q, int page, int size);

    ClientDebtResponse findById(Long id);

    /** Registra un abono con la caja abierta del usuario. */
    ClientDebtResponse pay(Long id, ClientPaymentRequest request, String username);
}
