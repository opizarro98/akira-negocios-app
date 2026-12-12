package ec.akira.akira_negocios.model.dto.client;

import java.math.BigDecimal;

import ec.akira.akira_negocios.model.dto.person.PersonResponse;

public record ClientResponse(Long clientId, BigDecimal creditLimit, Boolean active, PersonResponse person) {
}
