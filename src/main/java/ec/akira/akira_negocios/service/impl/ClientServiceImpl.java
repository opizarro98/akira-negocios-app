package ec.akira.akira_negocios.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ec.akira.akira_negocios.error.DuplicateResourceException;
import ec.akira.akira_negocios.model.dto.client.ClientRequest;
import ec.akira.akira_negocios.model.dto.client.ClientResponse;
import ec.akira.akira_negocios.model.entity.Client;
import ec.akira.akira_negocios.model.entity.Person;
import ec.akira.akira_negocios.model.enumEntity.TypePersonEnum;
import ec.akira.akira_negocios.repository.ClientRepo;
import ec.akira.akira_negocios.repository.PersonRepo;
import ec.akira.akira_negocios.service.ClientService;
import ec.akira.akira_negocios.service.mapper.PersonMapper;
import lombok.RequiredArgsConstructor;

/** Los clientes no tienen usuario: los registra el personal desde el punto de venta. */
@Service
@RequiredArgsConstructor
public class ClientServiceImpl implements ClientService {

    private final PersonRepo personRepository;
    private final ClientRepo clientRepository;
    private final PersonMapper personMapper;

    @Override
    @Transactional
    public ClientResponse createClient(ClientRequest request) {
        if (personRepository.existsByIdentification(request.person().identification())) {
            throw new DuplicateResourceException("Ya existe una persona con esa identificacion");
        }
        Person person = personMapper.toEntity(request.person());
        person.setType(TypePersonEnum.CLIENTE);
        person = personRepository.save(person);

        Client client = new Client();
        client.setPerson(person);
        client.setCreditLimit(request.creditLimit());
        client = clientRepository.save(client);

        return new ClientResponse(client.getClientId(), client.getCreditLimit(), client.getActive(),
                personMapper.toResponse(person));
    }
}
