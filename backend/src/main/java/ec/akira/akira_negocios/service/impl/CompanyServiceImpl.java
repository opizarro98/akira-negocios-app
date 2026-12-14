package ec.akira.akira_negocios.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ec.akira.akira_negocios.error.BusinessException;
import ec.akira.akira_negocios.error.ResourceNotFoundException;
import ec.akira.akira_negocios.model.dto.company.CompanyRequest;
import ec.akira.akira_negocios.model.dto.company.CompanyResponse;
import ec.akira.akira_negocios.model.entity.Company;
import ec.akira.akira_negocios.repository.CompanyRepo;
import ec.akira.akira_negocios.service.CompanyService;
import ec.akira.akira_negocios.service.mapper.CompanyMapper;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CompanyServiceImpl implements CompanyService {

    private final CompanyRepo companyRepo;
    private final CompanyMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public CompanyResponse get() {
        return companyRepo.findFirstByOrderByCompanyIdAsc()
                .map(mapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("La empresa aun no esta configurada"));
    }

    @Override
    @Transactional
    public CompanyResponse save(CompanyRequest request) {
        Company company = companyRepo.findFirstByOrderByCompanyIdAsc().orElseGet(Company::new);
        mapper.update(request, company);
        return mapper.toResponse(companyRepo.save(company));
    }

    @Override
    @Transactional(readOnly = true)
    public Company requireCompany() {
        return companyRepo.findFirstByOrderByCompanyIdAsc()
                .orElseThrow(() -> new BusinessException("Configure primero los datos de la empresa"));
    }
}
