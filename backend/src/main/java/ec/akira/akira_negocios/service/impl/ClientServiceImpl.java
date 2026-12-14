package ec.akira.akira_negocios.service.impl;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import ec.akira.akira_negocios.error.BusinessException;
import ec.akira.akira_negocios.error.DuplicateResourceException;
import ec.akira.akira_negocios.error.ResourceNotFoundException;
import ec.akira.akira_negocios.model.dto.client.ClientRequest;
import ec.akira.akira_negocios.model.dto.client.ClientResponse;
import ec.akira.akira_negocios.model.dto.common.PageResponse;
import ec.akira.akira_negocios.model.dto.common.Pages;
import ec.akira.akira_negocios.model.entity.Client;
import ec.akira.akira_negocios.model.entity.Person;
import ec.akira.akira_negocios.model.enumEntity.TypePersonEnum;
import ec.akira.akira_negocios.repository.ClientRepo;
import ec.akira.akira_negocios.service.ClientService;
import ec.akira.akira_negocios.service.PersonService;
import ec.akira.akira_negocios.service.mapper.PersonMapper;
import lombok.RequiredArgsConstructor;

/** Los clientes no tienen usuario: los registra el personal desde el punto de venta. */
@Service
@RequiredArgsConstructor
public class ClientServiceImpl implements ClientService {

    /** Cliente generico creado por la migracion V2. */
    static final String FINAL_CONSUMER_ID = "9999999999999";

    private final ClientRepo clientRepository;
    private final PersonService personService;
    private final PersonMapper personMapper;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ClientResponse> search(String q, boolean includeInactive, int page, int size) {
        String term = StringUtils.hasText(q) ? q.trim() : null;
        var pageable = Pages.of(page, size, Sort.by("person.lastName", "person.firstName"));
        return PageResponse.of(clientRepository.search(term, includeInactive, pageable), this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public ClientResponse findById(Long id) {
        return toResponse(get(id));
    }

    @Override
    @Transactional(readOnly = true)
    public ClientResponse findByIdentification(String identification) {
        return clientRepository.findByPersonIdentification(identification.trim())
                .map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No existe un cliente con identificacion " + identification));
    }

    @Override
    @Transactional
    public ClientResponse createClient(ClientRequest request) {
        Person person = personService.resolve(request.person(), TypePersonEnum.CLIENTE);
        if (clientRepository.existsByPersonPersonId(person.getPersonId())) {
            throw new DuplicateResourceException("Ya existe un cliente con esa identificacion");
        }
        Client client = new Client();
        client.setPerson(person);
        client.setCreditLimit(request.creditLimit());
        return toResponse(clientRepository.save(client));
    }

    @Override
    @Transactional
    public ClientResponse update(Long id, ClientRequest request) {
        Client client = get(id);
        Person person = client.getPerson();
        if (!person.getIdentification().equals(request.person().identification().trim())) {
            throw new BusinessException("La identificacion de un cliente no se puede cambiar");
        }
        protectFinalConsumer(client);
        personMapper.update(request.person(), person);
        client.setCreditLimit(request.creditLimit());
        return toResponse(clientRepository.save(client));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Client client = get(id);
        protectFinalConsumer(client);
        client.setActive(false);
        clientRepository.save(client);
    }

    private void protectFinalConsumer(Client client) {
        if (FINAL_CONSUMER_ID.equals(client.getPerson().getIdentification())) {
            throw new BusinessException("El cliente Consumidor final no se puede modificar");
        }
    }

    private Client get(Long id) {
        return clientRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Cliente", id));
    }

    private ClientResponse toResponse(Client client) {
        return new ClientResponse(client.getClientId(), client.getCreditLimit(), client.getActive(),
                personMapper.toResponse(client.getPerson()));
    }
}
