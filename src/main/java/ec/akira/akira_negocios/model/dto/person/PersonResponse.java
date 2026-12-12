package ec.akira.akira_negocios.model.dto.person;

import java.time.LocalDate;

import ec.akira.akira_negocios.model.enumEntity.TypePersonEnum;

public record PersonResponse(
        Long personId,
        String identification,
        String firstName,
        String middleName,
        String lastName,
        String secondLastName,
        String landlinePhone,
        String mobilePhone,
        String email,
        String address,
        LocalDate birthDate,
        TypePersonEnum type) {
}
