package ec.akira.akira_negocios.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import ec.akira.akira_negocios.model.dto.bank.BankAccountRequest;
import ec.akira.akira_negocios.model.dto.bank.BankAccountResponse;
import ec.akira.akira_negocios.service.BankAccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/** Cuentas bancarias de la empresa. Quien cobra las ve; solo el administrador las cambia. */
@RestController
@RequestMapping("/bank-accounts")
@RequiredArgsConstructor
public class BankAccountController {

    private final BankAccountService bankAccountService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'VENDEDOR')")
    public List<BankAccountResponse> findAll(@RequestParam(defaultValue = "false") boolean includeInactive) {
        return bankAccountService.findAll(includeInactive);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public BankAccountResponse create(@Valid @RequestBody BankAccountRequest request) {
        return bankAccountService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public BankAccountResponse update(@PathVariable Long id, @Valid @RequestBody BankAccountRequest request) {
        return bankAccountService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public void delete(@PathVariable Long id) {
        bankAccountService.delete(id);
    }
}
