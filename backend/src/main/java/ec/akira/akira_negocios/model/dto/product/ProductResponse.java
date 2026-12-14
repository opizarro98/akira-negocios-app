package ec.akira.akira_negocios.model.dto.product;

import java.math.BigDecimal;
import java.time.LocalDate;

import ec.akira.akira_negocios.model.enumEntity.TypeProductEnum;

/** retailPriceWithTax = precio de venta al publico con IVA incluido. */
public record ProductResponse(
        Long productId,
        String name,
        String description,
        BigDecimal purchasePrice,
        BigDecimal retailPrice,
        BigDecimal retailPriceWithTax,
        BigDecimal wholesalePrice,
        BigDecimal taxRate,
        LocalDate expirationDate,
        String image,
        String barcode,
        TypeProductEnum type,
        Integer minimumStock,
        Long categoryId,
        String categoryName,
        Long supplierId,
        String supplierName,
        Boolean active) {
}
