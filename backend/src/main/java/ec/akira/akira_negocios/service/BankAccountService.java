package ec.akira.akira_negocios.service;

import java.util.List;

import ec.akira.akira_negocios.model.dto.bank.BankAccountRequest;
import ec.akira.akira_negocios.model.dto.bank.BankAccountResponse;
import ec.akira.akira_negocios.model.entity.BankAccount;

/** Cuentas bancarias de la empresa, donde los clientes transfieren. */
public interface BankAccountService {

    List<BankAccountResponse> findAll(boolean includeInactive);

    BankAccountResponse create(BankAccountRequest request);

    BankAccountResponse update(Long id, BankAccountRequest request);

    void delete(Long id);

    /** Cuenta activa para registrar un pago; falla si no existe o esta desactivada. */
    BankAccount requireActive(Long id);

    static String label(BankAccount a) {
        String type = switch (a.getType()) {
            case AHORROS -> "Ahorros";
            case CORRIENTE -> "Corriente";
        };
        return a.getBank().getName() + " - " + type + " " + a.getAccountNumber();
    }
}
