package ec.akira.akira_negocios.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import ec.akira.akira_negocios.service.PersonService;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/personRest")
@RequiredArgsConstructor
public class PersonController {

    private final PersonService personService;

    @GetMapping("/personExistByIdentification/{identification}")
    public boolean personExists(@PathVariable String identification) {
        return personService.existsByIdentification(identification);
    }
}
