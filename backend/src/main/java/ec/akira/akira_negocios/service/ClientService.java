package ec.akira.akira_negocios.service;

import ec.akira.akira_negocios.model.dto.client.ClientRequest;
import ec.akira.akira_negocios.model.dto.client.ClientResponse;
import ec.akira.akira_negocios.model.dto.common.PageResponse;

public interface ClientService {

    PageResponse<ClientResponse> search(String q, boolean includeInactive, int page, int size);

    ClientResponse findById(Long id);

    ClientResponse findByIdentification(String identification);

    ClientResponse createClient(ClientRequest request);

    ClientResponse update(Long id, ClientRequest request);

    void delete(Long id);
}
