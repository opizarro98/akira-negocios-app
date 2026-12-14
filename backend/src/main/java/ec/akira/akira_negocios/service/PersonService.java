package ec.akira.akira_negocios.service;

import ec.akira.akira_negocios.model.dto.person.PersonRequest;
import ec.akira.akira_negocios.model.entity.Person;
import ec.akira.akira_negocios.model.enumEntity.TypePersonEnum;

public interface PersonService {

    boolean existsByIdentification(String identification);

    /**
     * Devuelve la persona con esa identificacion, actualizando sus datos, o la crea
     * con el tipo indicado. Asi una misma persona puede ser empleado y cliente.
     */
    Person resolve(PersonRequest request, TypePersonEnum typeIfNew);
}
