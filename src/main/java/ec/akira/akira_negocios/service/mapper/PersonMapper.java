package ec.akira.akira_negocios.service.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

import ec.akira.akira_negocios.model.dto.person.PersonRequest;
import ec.akira.akira_negocios.model.dto.person.PersonResponse;
import ec.akira.akira_negocios.model.entity.Person;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface PersonMapper {

    Person toEntity(PersonRequest request);

    PersonResponse toResponse(Person person);
}
