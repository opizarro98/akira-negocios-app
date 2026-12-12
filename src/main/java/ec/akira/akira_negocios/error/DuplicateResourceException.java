package ec.akira.akira_negocios.error;

/** Se traduce a 409: el registro choca con uno existente. */
public class DuplicateResourceException extends RuntimeException {

    public DuplicateResourceException(String message) {
        super(message);
    }
}
