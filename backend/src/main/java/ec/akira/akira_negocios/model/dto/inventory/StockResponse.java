package ec.akira.akira_negocios.model.dto.inventory;

/** Stock de un producto en una sucursal. low = stock en o bajo el minimo. */
public record StockResponse(
        Long productId,
        String productName,
        String barcode,
        String categoryName,
        int stock,
        int minimumStock,
        boolean low) {
}
