package ec.akira.akira_negocios.model.dto.branch;

public record BranchResponse(Long branchId, String name, String address, String conventionalPhone,
        String mobilePhone, Boolean active) {
}
