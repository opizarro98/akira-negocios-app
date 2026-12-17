package ec.akira.akira_negocios.model.dto.bank;

import ec.akira.akira_negocios.model.enumEntity.BankAccountEnum;

/** label: texto corto para listas, por ejemplo "Banco Pichincha - Ahorros 2201234567". */
public record BankAccountResponse(Long bankAccountId, Long bankId, String bankName, BankAccountEnum type,
        String accountNumber, String holderName, Boolean active, String label) {
}
