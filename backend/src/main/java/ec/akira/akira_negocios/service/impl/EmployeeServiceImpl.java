package ec.akira.akira_negocios.service.impl;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ec.akira.akira_negocios.error.DuplicateResourceException;
import ec.akira.akira_negocios.error.ResourceNotFoundException;
import ec.akira.akira_negocios.model.dto.employee.EmployeeRequest;
import ec.akira.akira_negocios.model.dto.employee.EmployeeResponse;
import ec.akira.akira_negocios.model.entity.Branch;
import ec.akira.akira_negocios.model.entity.Employee;
import ec.akira.akira_negocios.model.entity.Person;
import ec.akira.akira_negocios.model.entity.User;
import ec.akira.akira_negocios.model.entity.UserRole;
import ec.akira.akira_negocios.model.enumEntity.TypePersonEnum;
import ec.akira.akira_negocios.repository.BranchRepo;
import ec.akira.akira_negocios.repository.EmployeeRepo;
import ec.akira.akira_negocios.repository.PersonRepo;
import ec.akira.akira_negocios.repository.UserRepo;
import ec.akira.akira_negocios.service.EmployeeService;
import ec.akira.akira_negocios.service.mapper.PersonMapper;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class EmployeeServiceImpl implements EmployeeService {

    private final PersonRepo personRepository;
    private final UserRepo userRepository;
    private final EmployeeRepo employeeRepository;
    private final BranchRepo branchRepository;
    private final PersonMapper personMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public EmployeeResponse createEmployee(EmployeeRequest request) {
        if (personRepository.existsByIdentification(request.person().identification())) {
            throw new DuplicateResourceException("Ya existe una persona con esa identificacion");
        }
        if (userRepository.existsByUsername(request.username())) {
            throw new DuplicateResourceException("El nombre de usuario no esta disponible");
        }
        Branch branch = request.branchId() == null ? null
                : branchRepository.findById(request.branchId())
                        .orElseThrow(() -> new ResourceNotFoundException("Sucursal", request.branchId()));

        Person person = personMapper.toEntity(request.person());
        person.setType(TypePersonEnum.EMPLEADO);
        person = personRepository.save(person);

        User user = User.builder()
                .username(request.username())
                .password(passwordEncoder.encode(request.password()))
                .person(person)
                .build();
        request.roles().forEach(user::addRole);
        user = userRepository.save(user);

        Employee employee = employeeRepository.save(Employee.builder()
                .position(request.position())
                .salary(request.salary())
                .hireDate(request.hireDate())
                .status(request.status())
                .branch(branch)
                .person(person)
                .build());

        return new EmployeeResponse(employee.getEmployeeId(), employee.getPosition(), employee.getSalary(),
                employee.getHireDate(), employee.getStatus(), branch == null ? null : branch.getBranchId(),
                user.getUsername(), user.getUserRoles().stream().map(UserRole::getRole).toList(),
                personMapper.toResponse(person));
    }
}
