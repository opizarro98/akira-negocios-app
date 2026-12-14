package ec.akira.akira_negocios.model.dto.employee;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

import ec.akira.akira_negocios.model.dto.person.PersonRequest;
import ec.akira.akira_negocios.model.enumEntity.RolUserEnum;
import ec.akira.akira_negocios.model.enumEntity.StatusEmployee;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Edicion de un empleado. El usuario y la contrasena se cambian por separado. */
public record EmployeeUpdateRequest(
        @NotNull(message = "Los datos personales son obligatorios") @Valid PersonRequest person,
        @Size(max = 100, message = "El cargo no puede superar 100 caracteres") String position,
        @DecimalMin(value = "0.00", message = "El salario no puede ser negativo") BigDecimal salary,
        @NotNull(message = "La fecha de contratacion es obligatoria") LocalDate hireDate,
        @NotNull(message = "El estado es obligatorio") StatusEmployee status,
        Long branchId,
        @NotEmpty(message = "Debe asignar al menos un rol") Set<RolUserEnum> roles) {
}
