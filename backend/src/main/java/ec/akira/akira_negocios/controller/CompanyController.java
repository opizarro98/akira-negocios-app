package ec.akira.akira_negocios.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import ec.akira.akira_negocios.model.dto.company.CompanyRequest;
import ec.akira.akira_negocios.model.dto.company.CompanyResponse;
import ec.akira.akira_negocios.service.CompanyService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/** Datos del negocio. El sistema maneja una sola empresa. */
@RestController
@RequestMapping("/company")
@RequiredArgsConstructor
public class CompanyController {

    private final CompanyService companyService;

    @GetMapping
    public CompanyResponse get() {
        return companyService.get();
    }

    @PutMapping
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public CompanyResponse save(@Valid @RequestBody CompanyRequest request) {
        return companyService.save(request);
    }
}
