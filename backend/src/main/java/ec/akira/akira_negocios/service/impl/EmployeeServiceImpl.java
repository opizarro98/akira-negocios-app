package ec.akira.akira_negocios.service.impl;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ec.akira.akira_negocios.error.BusinessException;
import ec.akira.akira_negocios.error.DuplicateResourceException;
import ec.akira.akira_negocios.error.ResourceNotFoundException;
import ec.akira.akira_negocios.model.dto.employee.EmployeeRequest;
import ec.akira.akira_negocios.model.dto.employee.EmployeeResponse;
import ec.akira.akira_negocios.model.dto.employee.EmployeeUpdateRequest;
import ec.akira.akira_negocios.model.entity.Branch;
import ec.akira.akira_negocios.model.entity.Employee;
import ec.akira.akira_negocios.model.entity.Person;
import ec.akira.akira_negocios.model.entity.User;
import ec.akira.akira_negocios.model.entity.UserRole;
import ec.akira.akira_negocios.model.enumEntity.RolUserEnum;
import ec.akira.akira_negocios.model.enumEntity.StatusEmployee;
import ec.akira.akira_negocios.model.enumEntity.TypePersonEnum;
import ec.akira.akira_negocios.repository.EmployeeRepo;
import ec.akira.akira_negocios.repository.UserRepo;
import ec.akira.akira_negocios.service.BranchService;
import ec.akira.akira_negocios.service.EmployeeService;
import ec.akira.akira_negocios.service.PersonService;
import ec.akira.akira_negocios.service.mapper.PersonMapper;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class EmployeeServiceImpl implements EmployeeService {

    private final EmployeeRepo employeeRepository;
    private final UserRepo userRepository;
    private final PersonService personService;
    private final BranchService branchService;
    private final PersonMapper personMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional(readOnly = true)
    public List<EmployeeResponse> findAll() {
        List<Employee> employees = employeeRepository.findAllByOrderByPersonLastNameAscPersonFirstNameAsc();
        List<Long> personIds = employees.stream().map(e -> e.getPerson().getPersonId()).toList();
        Map<Long, User> usersByPerson = userRepository.findByPersonPersonIdIn(personIds).stream()
                .collect(Collectors.toMap(u -> u.getPerson().getPersonId(), Function.identity(), (a, b) -> a));
        return employees.stream()
                .map(e -> toResponse(e, usersByPerson.get(e.getPerson().getPersonId())))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public EmployeeResponse findById(Long id) {
        Employee employee = get(id);
        return toResponse(employee, userOf(employee));
    }

    @Override
    @Transactional
    public EmployeeResponse createEmployee(EmployeeRequest request) {
        if (userRepository.existsByUsername(request.username())) {
            throw new DuplicateResourceException("El nombre de usuario no esta disponible");
        }
        Person person = personService.resolve(request.person(), TypePersonEnum.EMPLEADO);
        if (employeeRepository.existsByPersonPersonId(person.getPersonId())) {
            throw new DuplicateResourceException("Esa persona ya esta registrada como empleado");
        }
        if (userRepository.findByPersonPersonId(person.getPersonId()).isPresent()) {
            throw new DuplicateResourceException("Esa persona ya tiene un usuario en el sistema");
        }

        User user = User.builder()
                .username(request.username().trim())
                .password(passwordEncoder.encode(request.password()))
                .person(person)
                .build();
        request.roles().forEach(user::addRole);
        // Un empleado creado como INACTIVO no puede iniciar sesion, igual que al desactivarlo.
        boolean active = request.status() == StatusEmployee.ACTIVO;
        user.setActive(active);
        user = userRepository.save(user);

        Employee employee = Employee.builder()
                .position(request.position())
                .salary(request.salary())
                .hireDate(request.hireDate())
                .status(request.status())
                .branch(branchOrNull(request.branchId()))
                .person(person)
                .build();
        employee.setActive(active);
        employee = employeeRepository.save(employee);
        return toResponse(employee, user);
    }

    @Override
    @Transactional
    public EmployeeResponse update(Long id, EmployeeUpdateRequest request, String currentUsername) {
        Employee employee = get(id);
        Person person = employee.getPerson();
        if (!person.getIdentification().equals(request.person().identification().trim())) {
            throw new BusinessException("La identificacion de un empleado no se puede cambiar");
        }
        User user = userOf(employee);
        boolean isSelf = user != null && user.getUsername().equals(currentUsername);
        if (isSelf && request.status() == StatusEmployee.INACTIVO) {
            throw new BusinessException("No puede desactivarse a si mismo");
        }
        if (isSelf && !request.roles().contains(RolUserEnum.ADMINISTRADOR)) {
            throw new BusinessException("No puede quitarse a si mismo el rol de administrador");
        }

        personMapper.update(request.person(), person);
        employee.setPosition(request.position());
        employee.setSalary(request.salary());
        employee.setHireDate(request.hireDate());
        employee.setStatus(request.status());
        employee.setActive(request.status() == StatusEmployee.ACTIVO);
        employee.setBranch(branchOrNull(request.branchId()));

        if (user != null) {
            replaceRoles(user, request.roles());
            user.setActive(request.status() == StatusEmployee.ACTIVO);
            userRepository.save(user);
        }
        return toResponse(employeeRepository.save(employee), user);
    }

    @Override
    @Transactional
    public void deactivate(Long id, String currentUsername) {
        Employee employee = get(id);
        User user = userOf(employee);
        if (user != null && user.getUsername().equals(currentUsername)) {
            throw new BusinessException("No puede desactivarse a si mismo");
        }
        employee.setStatus(StatusEmployee.INACTIVO);
        employee.setActive(false);
        employeeRepository.save(employee);
        if (user != null) {
            user.setActive(false);
            userRepository.save(user);
        }
    }

    @Override
    @Transactional
    public void resetPassword(Long id, String newPassword) {
        User user = userOf(get(id));
        if (user == null) {
            throw new BusinessException("El empleado no tiene usuario de acceso");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
    }

    /** Sincroniza los roles sin borrar y recrear los que se mantienen. */
    private void replaceRoles(User user, Set<RolUserEnum> roles) {
        user.getUserRoles().removeIf(userRole -> !roles.contains(userRole.getRole()));
        Set<RolUserEnum> current = user.getUserRoles().stream().map(UserRole::getRole).collect(Collectors.toSet());
        roles.stream().filter(role -> !current.contains(role)).forEach(user::addRole);
    }

    private Branch branchOrNull(Long branchId) {
        return branchId == null ? null : branchService.requireActive(branchId);
    }

    private User userOf(Employee employee) {
        return userRepository.findByPersonPersonId(employee.getPerson().getPersonId()).orElse(null);
    }

    private Employee get(Long id) {
        return employeeRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Empleado", id));
    }

    private EmployeeResponse toResponse(Employee e, User user) {
        Branch branch = e.getBranch();
        return new EmployeeResponse(e.getEmployeeId(), e.getPosition(), e.getSalary(), e.getHireDate(),
                e.getStatus(), e.getActive(), branch == null ? null : branch.getBranchId(),
                branch == null ? null : branch.getName(), user == null ? null : user.getUsername(),
                user == null ? List.of() : user.getUserRoles().stream().map(UserRole::getRole).toList(),
                personMapper.toResponse(e.getPerson()));
    }
}
