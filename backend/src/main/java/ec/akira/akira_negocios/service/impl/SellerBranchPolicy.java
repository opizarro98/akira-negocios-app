package ec.akira.akira_negocios.service.impl;

import org.springframework.stereotype.Component;

import ec.akira.akira_negocios.error.BusinessException;
import ec.akira.akira_negocios.model.entity.Branch;
import ec.akira.akira_negocios.model.entity.User;
import ec.akira.akira_negocios.model.enumEntity.RolUserEnum;
import ec.akira.akira_negocios.repository.EmployeeRepo;
import lombok.RequiredArgsConstructor;

/** Un vendedor solo opera (vende, abre caja) en su sucursal; el administrador, en cualquiera. */
@Component
@RequiredArgsConstructor
public class SellerBranchPolicy {

    private final EmployeeRepo employeeRepo;

    public static boolean isAdmin(User user) {
        return user.getUserRoles().stream().anyMatch(r -> r.getRole() == RolUserEnum.ADMINISTRADOR);
    }

    /** action completa el mensaje: "Solo puede {action} en su sucursal (X)". */
    public void check(User user, Branch branch, String action) {
        if (isAdmin(user)) {
            return;
        }
        employeeRepo.findFirstByPersonPersonId(user.getPerson().getPersonId())
                .map(e -> e.getBranch())
                .filter(own -> own != null && !own.getBranchId().equals(branch.getBranchId()))
                .ifPresent(own -> {
                    throw new BusinessException("Solo puede " + action + " en su sucursal (" + own.getName() + ")");
                });
    }
}
