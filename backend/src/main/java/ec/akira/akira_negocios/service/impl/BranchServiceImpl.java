package ec.akira.akira_negocios.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ec.akira.akira_negocios.error.BusinessException;
import ec.akira.akira_negocios.error.DuplicateResourceException;
import ec.akira.akira_negocios.error.ResourceNotFoundException;
import ec.akira.akira_negocios.model.dto.branch.BranchRequest;
import ec.akira.akira_negocios.model.dto.branch.BranchResponse;
import ec.akira.akira_negocios.model.entity.Branch;
import ec.akira.akira_negocios.repository.BranchRepo;
import ec.akira.akira_negocios.service.BranchService;
import ec.akira.akira_negocios.service.CompanyService;
import ec.akira.akira_negocios.service.mapper.CompanyMapper;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class BranchServiceImpl implements BranchService {

    private final BranchRepo branchRepo;
    private final CompanyService companyService;
    private final CompanyMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public List<BranchResponse> findAll(boolean includeInactive) {
        List<Branch> branches = includeInactive ? branchRepo.findAllByOrderByNameAsc()
                : branchRepo.findByActiveTrueOrderByNameAsc();
        return branches.stream().map(mapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public BranchResponse findById(Long id) {
        return mapper.toResponse(get(id));
    }

    @Override
    @Transactional
    public BranchResponse create(BranchRequest request) {
        String name = request.name().trim();
        if (branchRepo.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("Ya existe una sucursal con el nombre '" + name + "'");
        }
        Branch branch = new Branch();
        mapper.update(request, branch);
        branch.setName(name);
        branch.setCompany(companyService.requireCompany());
        return mapper.toResponse(branchRepo.save(branch));
    }

    @Override
    @Transactional
    public BranchResponse update(Long id, BranchRequest request) {
        Branch branch = get(id);
        String name = request.name().trim();
        if (branchRepo.existsByNameIgnoreCaseAndBranchIdNot(name, id)) {
            throw new DuplicateResourceException("Ya existe una sucursal con el nombre '" + name + "'");
        }
        mapper.update(request, branch);
        branch.setName(name);
        return mapper.toResponse(branchRepo.save(branch));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Branch branch = get(id);
        branch.setActive(false);
        branchRepo.save(branch);
    }

    @Override
    @Transactional(readOnly = true)
    public Branch requireActive(Long id) {
        Branch branch = get(id);
        if (!Boolean.TRUE.equals(branch.getActive())) {
            throw new BusinessException("La sucursal '" + branch.getName() + "' esta inactiva");
        }
        return branch;
    }

    private Branch get(Long id) {
        return branchRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Sucursal", id));
    }
}
