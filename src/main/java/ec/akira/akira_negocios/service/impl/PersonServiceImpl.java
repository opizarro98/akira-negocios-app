package ec.akira.akira_negocios.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ec.akira.akira_negocios.repository.PersonRepo;
import ec.akira.akira_negocios.service.PersonService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PersonServiceImpl implements PersonService {

    private final PersonRepo personRepository;

    @Override
    @Transactional(readOnly = true)
    public boolean existsByIdentification(String identification) {
        return personRepository.existsByIdentification(identification);
    }
}
