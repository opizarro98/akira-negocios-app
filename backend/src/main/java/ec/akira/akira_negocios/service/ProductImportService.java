package ec.akira.akira_negocios.service;

import ec.akira.akira_negocios.model.dto.product.ProductImportResponse;

/** Carga masiva de productos desde un archivo CSV o Excel. */
public interface ProductImportService {

    /**
     * Lee el archivo y valida cada fila. Con apply=false solo revisa (no guarda nada); con
     * apply=true guarda las filas validas en una sola transaccion y omite las que tienen error.
     * Si branchId viene, la columna stock_inicial se registra como entrada en esa sucursal.
     */
    ProductImportResponse importFile(String filename, byte[] content, Long branchId, boolean apply,
            String username);

    /** Plantilla con las columnas esperadas y filas de ejemplo. format: xlsx o csv. */
    byte[] template(String format);
}
