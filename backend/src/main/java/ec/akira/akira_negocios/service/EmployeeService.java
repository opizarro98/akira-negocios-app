package ec.akira.akira_negocios.service;

import ec.akira.akira_negocios.model.dto.employee.EmployeeRequest;
import ec.akira.akira_negocios.model.dto.employee.EmployeeResponse;

public interface EmployeeService {

    EmployeeResponse createEmployee(EmployeeRequest request);
}
