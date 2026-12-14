package ec.akira.akira_negocios.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ec.akira.akira_negocios.model.dto.person.PersonRequest;
import ec.akira.akira_negocios.model.entity.Person;
import ec.akira.akira_negocios.model.enumEntity.TypePersonEnum;
import ec.akira.akira_negocios.repository.PersonRepo;
import ec.akira.akira_negocios.service.PersonService;
import ec.akira.akira_negocios.service.mapper.PersonMapper;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PersonServiceImpl implements PersonService {

    private final PersonRepo personRepository;
    private final PersonMapper personMapper;

    @Override
    @Transactional(readOnly = true)
    public boolean existsByIdentification(String identification) {
        return personRepository.existsByIdentification(identification);
    }

    @Override
    @Transactional
    public Person resolve(PersonRequest request, TypePersonEnum typeIfNew) {
        String identification = request.identification().trim();
        Person person = personRepository.findByIdentification(identification).orElseGet(() -> {
            Person created = personMapper.toEntity(request);
            created.setIdentification(identification);
            created.setType(typeIfNew);
            return created;
        });
        if (person.getPersonId() != null) {
            personMapper.update(request, person);
        }
        return personRepository.save(person);
    }
}
