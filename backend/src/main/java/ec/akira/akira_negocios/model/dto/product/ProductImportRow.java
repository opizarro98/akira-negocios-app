package ec.akira.akira_negocios.model.dto.product;

import java.math.BigDecimal;
import java.util.List;

/**
 * Resultado de una fila del archivo de importacion.
 * action: CREAR, ACTUALIZAR o ERROR. notes son avisos que no impiden importar la fila.
 */
public record ProductImportRow(
        int row,
        String barcode,
        String name,
        String categoryName,
        BigDecimal retailPriceWithTax,
        Integer initialStock,
        Action action,
        Long productId,
        List<String> errors,
        List<String> notes) {

    public enum Action {
        CREAR, ACTUALIZAR, ERROR
    }
}
