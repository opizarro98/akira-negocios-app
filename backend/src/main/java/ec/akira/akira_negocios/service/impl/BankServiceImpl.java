package ec.akira.akira_negocios.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ec.akira.akira_negocios.model.dto.bank.BankResponse;
import ec.akira.akira_negocios.repository.BankRepo;
import ec.akira.akira_negocios.service.BankService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class BankServiceImpl implements BankService {

    private final BankRepo bankRepo;

    @Override
    @Transactional(readOnly = true)
    public List<BankResponse> findActive() {
        return bankRepo.findByActiveTrueOrderByNameAsc().stream()
                .map(b -> new BankResponse(b.getBankId(), b.getName()))
                .toList();
    }
}
