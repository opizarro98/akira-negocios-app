package ec.akira.akira_negocios.error;

/** Se traduce a 404. */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String resource, Object id) {
        super(resource + " con id " + id + " no existe");
    }

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
