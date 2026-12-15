package ec.akira.akira_negocios.model.dto.product;

import java.util.List;

/**
 * Resumen de una importacion de productos.
 * applied=false: solo se reviso el archivo (nada se guardo).
 * applied=true: se guardaron las filas validas; las filas con error se omitieron.
 */
public record ProductImportResponse(
        boolean applied,
        int totalRows,
        int created,
        int updated,
        int withErrors,
        int stockLoaded,
        List<String> newCategories,
        List<String> newSuppliers,
        List<String> ignoredColumns,
        List<ProductImportRow> rows) {
}
