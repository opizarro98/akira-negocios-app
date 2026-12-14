package ec.akira.akira_negocios.service;

import java.util.List;

import ec.akira.akira_negocios.model.dto.employee.EmployeeRequest;
import ec.akira.akira_negocios.model.dto.employee.EmployeeResponse;
import ec.akira.akira_negocios.model.dto.employee.EmployeeUpdateRequest;

public interface EmployeeService {

    List<EmployeeResponse> findAll();

    EmployeeResponse findById(Long id);

    EmployeeResponse createEmployee(EmployeeRequest request);

    EmployeeResponse update(Long id, EmployeeUpdateRequest request, String currentUsername);

    /** Desactiva al empleado y bloquea su usuario. */
    void deactivate(Long id, String currentUsername);

    void resetPassword(Long id, String newPassword);
}
