package ec.akira.akira_negocios.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import ec.akira.akira_negocios.model.entity.Person;
import ec.akira.akira_negocios.model.entity.User;
import ec.akira.akira_negocios.model.enumEntity.RolUserEnum;
import ec.akira.akira_negocios.model.enumEntity.TypePersonEnum;
import ec.akira.akira_negocios.repository.PersonRepo;
import ec.akira.akira_negocios.repository.UserRepo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Crea el primer usuario ADMINISTRADOR cuando la base no tiene usuarios y
 * estan definidas ADMIN_USERNAME y ADMIN_PASSWORD. Sin esto no habria forma de
 * iniciar sesion, porque el registro publico de usuarios no existe.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminBootstrap implements ApplicationRunner {

    private final UserRepo userRepo;
    private final PersonRepo personRepo;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.bootstrap.admin.username:}")
    private String username;

    @Value("${app.bootstrap.admin.password:}")
    private String password;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userRepo.count() > 0) {
            return;
        }
        if (!StringUtils.hasText(username) || !StringUtils.hasText(password)) {
            log.warn("No hay usuarios. Define ADMIN_USERNAME y ADMIN_PASSWORD para crear el administrador inicial.");
            return;
        }
        Person person = personRepo.save(Person.builder()
                .identification("ADMIN-" + username)
                .firstName("Administrador")
                .lastName("Sistema")
                .type(TypePersonEnum.EMPLEADO)
                .build());
        User admin = User.builder()
                .username(username)
                .password(passwordEncoder.encode(password))
                .person(person)
                .build();
        admin.addRole(RolUserEnum.ADMINISTRADOR);
        userRepo.save(admin);
        log.info("Usuario administrador inicial '{}' creado", username);
    }
}
