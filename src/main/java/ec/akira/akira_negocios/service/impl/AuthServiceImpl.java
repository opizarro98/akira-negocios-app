package ec.akira.akira_negocios.service.impl;

import java.util.Optional;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ec.akira.akira_negocios.config.JwtService;
import ec.akira.akira_negocios.model.dto.auth.AuthResponse;
import ec.akira.akira_negocios.model.dto.auth.LoginRequest;
import ec.akira.akira_negocios.model.entity.Branch;
import ec.akira.akira_negocios.model.entity.Employee;
import ec.akira.akira_negocios.model.entity.Person;
import ec.akira.akira_negocios.model.entity.User;
import ec.akira.akira_negocios.model.entity.UserRole;
import ec.akira.akira_negocios.repository.EmployeeRepo;
import ec.akira.akira_negocios.service.AuthService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final AuthenticationManager authenticationManager;
    private final EmployeeRepo employeeRepo;
    private final JwtService jwtService;

    @Override
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        // Lanza BadCredentialsException o DisabledException, que se traducen a 401.
        User user = (User) authenticationManager
                .authenticate(new UsernamePasswordAuthenticationToken(request.username(), request.password()))
                .getPrincipal();

        Person person = user.getPerson();
        Optional<Branch> branch = employeeRepo.findFirstByPersonPersonId(person.getPersonId())
                .map(Employee::getBranch);

        return AuthResponse.builder()
                .token(jwtService.getToken(user))
                .expiresInMs(jwtService.getExpirationMs())
                .username(user.getUsername())
                .fullName(person.getFirstName() + " " + person.getLastName())
                .roles(user.getUserRoles().stream().map(UserRole::getRole).toList())
                .branchId(branch.map(Branch::getBranchId).orElse(null))
                .branchName(branch.map(Branch::getName).orElse(null))
                .build();
    }
}
