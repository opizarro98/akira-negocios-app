package ec.akira.akira_negocios.controller;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import ec.akira.akira_negocios.model.dto.bank.BankResponse;
import ec.akira.akira_negocios.service.BankService;
import lombok.RequiredArgsConstructor;

/** Bancos del Ecuador (se cargan en la migracion V2). */
@RestController
@RequestMapping("/banks")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class BankController {

    private final BankService bankService;

    @GetMapping
    public List<BankResponse> findAll() {
        return bankService.findActive();
    }
}
