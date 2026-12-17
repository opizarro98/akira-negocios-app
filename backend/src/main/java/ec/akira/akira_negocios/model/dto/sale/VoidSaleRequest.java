package ec.akira.akira_negocios.model.dto.sale;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record VoidSaleRequest(
        @NotBlank(message = "Indique el motivo de la anulacion")
        @Size(max = 255, message = "Maximo 255 caracteres") String reason) {
}
