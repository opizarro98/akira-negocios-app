package ec.akira.akira_negocios.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import ec.akira.akira_negocios.model.dto.client.ClientRequest;
import ec.akira.akira_negocios.model.dto.client.ClientResponse;
import ec.akira.akira_negocios.model.dto.common.PageResponse;
import ec.akira.akira_negocios.service.ClientService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/clients")
@RequiredArgsConstructor
public class ClientController {

    private static final String CAN_EDIT = "hasAnyRole('ADMINISTRADOR', 'VENDEDOR')";

    private final ClientService clientService;

    @GetMapping
    public PageResponse<ClientResponse> search(@RequestParam(required = false) String q,
            @RequestParam(defaultValue = "false") boolean includeInactive,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return clientService.search(q, includeInactive, page, size);
    }

    @GetMapping("/{id}")
    public ClientResponse findById(@PathVariable Long id) {
        return clientService.findById(id);
    }

    @GetMapping("/by-identification/{identification}")
    public ClientResponse findByIdentification(@PathVariable String identification) {
        return clientService.findByIdentification(identification);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(CAN_EDIT)
    public ClientResponse create(@Valid @RequestBody ClientRequest request) {
        return clientService.createClient(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize(CAN_EDIT)
    public ClientResponse update(@PathVariable Long id, @Valid @RequestBody ClientRequest request) {
        return clientService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(CAN_EDIT)
    public void delete(@PathVariable Long id) {
        clientService.delete(id);
    }
}
