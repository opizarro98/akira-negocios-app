package ec.akira.akira_negocios.service;

import java.util.List;

import ec.akira.akira_negocios.model.dto.branch.BranchRequest;
import ec.akira.akira_negocios.model.dto.branch.BranchResponse;
import ec.akira.akira_negocios.model.entity.Branch;

public interface BranchService {

    List<BranchResponse> findAll(boolean includeInactive);

    BranchResponse findById(Long id);

    BranchResponse create(BranchRequest request);

    BranchResponse update(Long id, BranchRequest request);

    void delete(Long id);

    /** Sucursal activa; 404 si no existe, 422 si esta inactiva. */
    Branch requireActive(Long id);
}
