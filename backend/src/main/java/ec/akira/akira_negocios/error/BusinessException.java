package ec.akira.akira_negocios.error;

/** Regla de negocio incumplida (por ejemplo, stock insuficiente). Se traduce a 422. */
public class BusinessException extends RuntimeException {

    public BusinessException(String message) {
        super(message);
    }
}
