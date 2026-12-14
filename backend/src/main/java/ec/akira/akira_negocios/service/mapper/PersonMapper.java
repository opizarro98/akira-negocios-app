package ec.akira.akira_negocios.service.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

import ec.akira.akira_negocios.model.dto.person.PersonRequest;
import ec.akira.akira_negocios.model.dto.person.PersonResponse;
import ec.akira.akira_negocios.model.entity.Person;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface PersonMapper {

    Person toEntity(PersonRequest request);

    PersonResponse toResponse(Person person);

    /** Actualiza los datos de una persona existente (no cambia identificacion ni tipo). */
    @org.mapstruct.Mapping(target = "identification", ignore = true)
    void update(PersonRequest request, @MappingTarget Person person);
}
