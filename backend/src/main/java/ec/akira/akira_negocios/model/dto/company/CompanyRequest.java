package ec.akira.akira_negocios.model.dto.company;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CompanyRequest(
        @NotBlank(message = "El nombre es obligatorio") @Size(max = 150, message = "Maximo 150 caracteres") String name,
        @NotBlank(message = "El RUC es obligatorio")
        @Pattern(regexp = "\\d{10}|\\d{13}", message = "El RUC debe tener 13 digitos (o 10 de la cedula)") String ruc,
        @NotBlank(message = "La direccion es obligatoria") @Size(max = 150, message = "Maximo 150 caracteres") String address,
        @Pattern(regexp = "\\d{6,10}", message = "Telefono invalido") String conventionalPhone,
        @Pattern(regexp = "\\d{10}", message = "El celular debe tener 10 digitos") String mobilePhone,
        @Size(max = 255, message = "Maximo 255 caracteres") String logo,
        @NotNull(message = "La tarifa de IVA es obligatoria")
        @DecimalMin(value = "0.00", message = "La tarifa no puede ser negativa")
        @DecimalMax(value = "100.00", message = "La tarifa no puede superar 100") BigDecimal ivaRate,
        /** Si la tienda controla fechas de vencimiento; null conserva el valor actual. */
        Boolean trackExpiration) {
}
