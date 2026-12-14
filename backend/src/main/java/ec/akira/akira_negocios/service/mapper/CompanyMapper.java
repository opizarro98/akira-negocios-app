package ec.akira.akira_negocios.service.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

import ec.akira.akira_negocios.model.dto.branch.BranchRequest;
import ec.akira.akira_negocios.model.dto.branch.BranchResponse;
import ec.akira.akira_negocios.model.dto.company.CompanyRequest;
import ec.akira.akira_negocios.model.dto.company.CompanyResponse;
import ec.akira.akira_negocios.model.entity.Branch;
import ec.akira.akira_negocios.model.entity.Company;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface CompanyMapper {

    void update(CompanyRequest request, @MappingTarget Company company);

    CompanyResponse toResponse(Company company);

    void update(BranchRequest request, @MappingTarget Branch branch);

    BranchResponse toResponse(Branch branch);
}
