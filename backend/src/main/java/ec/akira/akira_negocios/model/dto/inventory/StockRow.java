package ec.akira.akira_negocios.model.dto.inventory;

/** Proyeccion de la consulta de stock (una fila por producto activo). */
public record StockRow(Long productId, String productName, String barcode, String categoryName, Integer stock,
        Integer minimumStock) {
}
