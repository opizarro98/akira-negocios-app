package ec.akira.akira_negocios.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import ec.akira.akira_negocios.error.BusinessException;
import ec.akira.akira_negocios.error.DuplicateResourceException;
import ec.akira.akira_negocios.error.ResourceNotFoundException;
import ec.akira.akira_negocios.model.dto.bank.BankAccountRequest;
import ec.akira.akira_negocios.model.dto.bank.BankAccountResponse;
import ec.akira.akira_negocios.model.entity.Bank;
import ec.akira.akira_negocios.model.entity.BankAccount;
import ec.akira.akira_negocios.repository.BankAccountRepo;
import ec.akira.akira_negocios.repository.BankRepo;
import ec.akira.akira_negocios.service.BankAccountService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class BankAccountServiceImpl implements BankAccountService {

    private final BankAccountRepo bankAccountRepo;
    private final BankRepo bankRepo;

    @Override
    @Transactional(readOnly = true)
    public List<BankAccountResponse> findAll(boolean includeInactive) {
        List<BankAccount> accounts = includeInactive ? bankAccountRepo.findAllByOrderByBankNameAscAccountNumberAsc()
                : bankAccountRepo.findByActiveTrueOrderByBankNameAscAccountNumberAsc();
        return accounts.stream().map(BankAccountServiceImpl::toResponse).toList();
    }

    @Override
    @Transactional
    public BankAccountResponse create(BankAccountRequest request) {
        Bank bank = bank(request.bankId());
        String number = request.accountNumber().trim();
        if (bankAccountRepo.existsByBankBankIdAndAccountNumber(bank.getBankId(), number)) {
            throw new DuplicateResourceException("Esa cuenta ya esta registrada");
        }
        BankAccount account = new BankAccount();
        apply(account, bank, request);
        return toResponse(bankAccountRepo.save(account));
    }

    @Override
    @Transactional
    public BankAccountResponse update(Long id, BankAccountRequest request) {
        BankAccount account = get(id);
        Bank bank = bank(request.bankId());
        String number = request.accountNumber().trim();
        boolean changed = !bank.getBankId().equals(account.getBank().getBankId())
                || !number.equals(account.getAccountNumber());
        if (changed && bankAccountRepo.existsByBankBankIdAndAccountNumber(bank.getBankId(), number)) {
            throw new DuplicateResourceException("Esa cuenta ya esta registrada");
        }
        apply(account, bank, request);
        account.setActive(true);
        return toResponse(bankAccountRepo.save(account));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        BankAccount account = get(id);
        account.setActive(false);
        bankAccountRepo.save(account);
    }

    @Override
    @Transactional(readOnly = true)
    public BankAccount requireActive(Long id) {
        BankAccount account = get(id);
        if (!Boolean.TRUE.equals(account.getActive())) {
            throw new BusinessException("La cuenta bancaria " + BankAccountService.label(account) + " esta desactivada");
        }
        return account;
    }

    private void apply(BankAccount account, Bank bank, BankAccountRequest request) {
        account.setBank(bank);
        account.setType(request.type());
        account.setAccountNumber(request.accountNumber().trim());
        account.setHolderName(StringUtils.hasText(request.holderName()) ? request.holderName().trim() : null);
    }

    private Bank bank(Long id) {
        Bank bank = bankRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Banco", id));
        if (!Boolean.TRUE.equals(bank.getActive())) {
            throw new BusinessException("El banco " + bank.getName() + " esta inactivo");
        }
        return bank;
    }

    private BankAccount get(Long id) {
        return bankAccountRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Cuenta bancaria", id));
    }

    static BankAccountResponse toResponse(BankAccount a) {
        return new BankAccountResponse(a.getBankAccountId(), a.getBank().getBankId(), a.getBank().getName(),
                a.getType(), a.getAccountNumber(), a.getHolderName(), a.getActive(), BankAccountService.label(a));
    }
}
