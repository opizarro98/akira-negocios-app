package ec.akira.akira_negocios.model.dto.employee;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import ec.akira.akira_negocios.model.dto.person.PersonResponse;
import ec.akira.akira_negocios.model.enumEntity.RolUserEnum;
import ec.akira.akira_negocios.model.enumEntity.StatusEmployee;

public record EmployeeResponse(
        Long employeeId,
        String position,
        BigDecimal salary,
        LocalDate hireDate,
        StatusEmployee status,
        Boolean active,
        Long branchId,
        String branchName,
        String username,
        List<RolUserEnum> roles,
        PersonResponse person) {
}
