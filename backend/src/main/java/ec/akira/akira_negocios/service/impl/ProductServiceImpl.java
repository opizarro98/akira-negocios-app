package ec.akira.akira_negocios.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import ec.akira.akira_negocios.error.BusinessException;
import ec.akira.akira_negocios.error.DuplicateResourceException;
import ec.akira.akira_negocios.error.ResourceNotFoundException;
import ec.akira.akira_negocios.model.dto.common.PageResponse;
import ec.akira.akira_negocios.model.dto.common.Pages;
import ec.akira.akira_negocios.model.dto.product.ProductRequest;
import ec.akira.akira_negocios.model.dto.product.ProductResponse;
import ec.akira.akira_negocios.model.entity.Category;
import ec.akira.akira_negocios.model.entity.Product;
import ec.akira.akira_negocios.model.entity.Supplier;
import ec.akira.akira_negocios.model.enumEntity.TypeProductEnum;
import ec.akira.akira_negocios.repository.CategoryRepo;
import ec.akira.akira_negocios.repository.ProductRepo;
import ec.akira.akira_negocios.repository.SupplierRepo;
import ec.akira.akira_negocios.service.ProductService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final ProductRepo productRepo;
    private final CategoryRepo categoryRepo;
    private final SupplierRepo supplierRepo;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> search(String q, Long categoryId, boolean includeInactive, int page,
            int size) {
        String term = StringUtils.hasText(q) ? q.trim() : null;
        return PageResponse.of(productRepo.search(term, categoryId, includeInactive,
                Pages.of(page, size, Sort.by("name"))), this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponse findById(Long id) {
        return toResponse(get(id));
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponse findByBarcode(String barcode) {
        return productRepo.findByBarcode(barcode.trim())
                .filter(Product::getActive)
                .map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("No existe un producto con el codigo " + barcode));
    }

    @Override
    @Transactional
    public ProductResponse create(ProductRequest request) {
        String barcode = normalize(request.barcode());
        if (barcode != null && productRepo.existsByBarcode(barcode)) {
            throw new DuplicateResourceException("Ya existe un producto con ese codigo de barras");
        }
        Product product = new Product();
        apply(request, barcode, product);
        return toResponse(productRepo.save(product));
    }

    @Override
    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        Product product = get(id);
        String barcode = normalize(request.barcode());
        if (barcode != null && productRepo.existsByBarcodeAndProductIdNot(barcode, id)) {
            throw new DuplicateResourceException("Ya existe un producto con ese codigo de barras");
        }
        apply(request, barcode, product);
        return toResponse(product);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        get(id).setActive(false);
    }

    private void apply(ProductRequest request, String barcode, Product product) {
        Category category = categoryRepo.findById(request.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Categoria", request.categoryId()));
        if (!Boolean.TRUE.equals(category.getActive())
                && (product.getCategory() == null || !category.equals(product.getCategory()))) {
            throw new BusinessException("La categoria seleccionada esta inactiva");
        }
        Supplier supplier = null;
        if (request.supplierId() != null) {
            supplier = supplierRepo.findById(request.supplierId())
                    .orElseThrow(() -> new ResourceNotFoundException("Proveedor", request.supplierId()));
        }
        product.setName(request.name().trim());
        product.setDescription(request.description());
        product.setPurchasePrice(request.purchasePrice());
        product.setRetailPrice(request.retailPrice());
        product.setWholesalePrice(request.wholesalePrice());
        product.setTaxRate(request.taxRate());
        product.setExpirationDate(request.expirationDate());
        product.setImage(request.image());
        product.setBarcode(barcode);
        product.setType(request.type() != null ? request.type() : TypeProductEnum.NORMAL);
        product.setMinimumStock(request.minimumStock());
        product.setCategory(category);
        product.setSupplier(supplier);
    }

    private Product get(Long id) {
        return productRepo.findWithRelationsByProductId(id)
                .orElseThrow(() -> new ResourceNotFoundException("Producto", id));
    }

    private static String normalize(String barcode) {
        return StringUtils.hasText(barcode) ? barcode.trim() : null;
    }

    private ProductResponse toResponse(Product p) {
        BigDecimal withTax = p.getRetailPrice()
                .multiply(BigDecimal.ONE.add(p.getTaxRate().divide(HUNDRED, 6, RoundingMode.HALF_UP)))
                .setScale(2, RoundingMode.HALF_UP);
        Category c = p.getCategory();
        Supplier s = p.getSupplier();
        return new ProductResponse(p.getProductId(), p.getName(), p.getDescription(), p.getPurchasePrice(),
                p.getRetailPrice(), withTax, p.getWholesalePrice(), p.getTaxRate(), p.getExpirationDate(),
                p.getImage(), p.getBarcode(), p.getType(), p.getMinimumStock(), c.getCategoryId(), c.getName(),
                s != null ? s.getSupplierId() : null, s != null ? s.getCompanyName() : null, p.getActive());
    }
}
