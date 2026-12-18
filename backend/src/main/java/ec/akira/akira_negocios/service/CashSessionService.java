package ec.akira.akira_negocios.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import ec.akira.akira_negocios.model.dto.cash.CashCloseRequest;
import ec.akira.akira_negocios.model.dto.cash.CashMovementRequest;
import ec.akira.akira_negocios.model.dto.cash.CashOpenRequest;
import ec.akira.akira_negocios.model.dto.cash.CashSessionResponse;
import ec.akira.akira_negocios.model.dto.cash.CashSessionSummary;
import ec.akira.akira_negocios.model.dto.common.PageResponse;
import ec.akira.akira_negocios.model.entity.Branch;
import ec.akira.akira_negocios.model.entity.CashSession;
import ec.akira.akira_negocios.model.entity.User;

public interface CashSessionService {

    /** Caja abierta del usuario, si tiene una. */
    Optional<CashSessionResponse> current(String username);

    CashSessionResponse open(CashOpenRequest request, String username);

    CashSessionResponse addMovement(Long cashSessionId, CashMovementRequest request, String username);

    CashSessionResponse close(Long cashSessionId, CashCloseRequest request, String username);

    CashSessionResponse findById(Long cashSessionId, String username);

    /** Historial. Un vendedor solo ve sus propias cajas; el administrador, todas. */
    PageResponse<CashSessionSummary> search(Long branchId, LocalDate from, LocalDate to, int page, int size,
            String username);

    /**
     * Caja abierta del usuario en la sucursal de la venta, bloqueada hasta el fin de la
     * transaccion. Falla si no tiene caja abierta o si esta en otra sucursal.
     */
    CashSession requireOpenForSale(User user, Branch branch);

    /** Caja abierta del usuario (en cualquier sucursal), bloqueada; falla si no tiene una. */
    CashSession requireOpen(User user, String action);

    /** Caja ya bloqueada por id (para anular una venta de una caja abierta). */
    CashSession lock(Long cashSessionId);

    /**
     * Devuelve efectivo desde la caja abierta del usuario: registra un retiro con el motivo.
     * Falla si no tiene caja abierta o si no alcanza el efectivo.
     */
    void refundCash(User user, BigDecimal amount, String reason);

    /**
     * Saca efectivo de la caja abierta del usuario como retiro con el motivo y devuelve la caja.
     * verb completa los mensajes de error ("Abra su caja para {verb} $X en efectivo").
     */
    CashSession withdrawCash(User user, BigDecimal amount, String reason, String verb);
}
