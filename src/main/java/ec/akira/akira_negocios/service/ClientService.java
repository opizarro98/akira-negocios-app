package ec.akira.akira_negocios.service;

import ec.akira.akira_negocios.model.dto.client.ClientRequest;
import ec.akira.akira_negocios.model.dto.client.ClientResponse;

public interface ClientService {

    ClientResponse createClient(ClientRequest request);
}
