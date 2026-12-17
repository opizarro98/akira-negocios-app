package ec.akira.akira_negocios.service;

import java.util.List;

import ec.akira.akira_negocios.model.dto.bank.BankResponse;

public interface BankService {

    List<BankResponse> findActive();
}
