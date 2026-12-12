package ec.akira.akira_negocios.error;

import java.time.LocalDateTime;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.Getter;

/** Formato unico de error que devuelve toda la API. */
@Getter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiErrorResponse {

    private final String endpoint;
    private final String message;
    private final LocalDateTime timestamp;
    private final int statusCode;
    /** Errores de validacion por campo, solo en respuestas 400. */
    private final Map<String, String> fieldErrors;

    public ApiErrorResponse(String endpoint, String message, int statusCode) {
        this(endpoint, message, statusCode, null);
    }

    public ApiErrorResponse(String endpoint, String message, int statusCode, Map<String, String> fieldErrors) {
        this.endpoint = endpoint;
        this.message = message;
        this.timestamp = LocalDateTime.now();
        this.statusCode = statusCode;
        this.fieldErrors = fieldErrors;
    }
}
