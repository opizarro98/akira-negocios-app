package ec.akira.akira_negocios.service;

import ec.akira.akira_negocios.model.dto.common.PageResponse;
import ec.akira.akira_negocios.model.dto.product.ProductRequest;
import ec.akira.akira_negocios.model.dto.product.ProductResponse;

public interface ProductService {

    PageResponse<ProductResponse> search(String q, Long categoryId, boolean includeInactive, int page, int size);

    ProductResponse findById(Long id);

    ProductResponse findByBarcode(String barcode);

    ProductResponse create(ProductRequest request);

    ProductResponse update(Long id, ProductRequest request);

    void delete(Long id);
}
