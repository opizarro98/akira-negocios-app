package ec.akira.akira_negocios.controller;

import java.io.IOException;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import ec.akira.akira_negocios.model.dto.common.PageResponse;
import ec.akira.akira_negocios.model.dto.product.ProductImportResponse;
import ec.akira.akira_negocios.model.dto.product.ProductRequest;
import ec.akira.akira_negocios.model.dto.product.ProductResponse;
import ec.akira.akira_negocios.service.ProductImportService;
import ec.akira.akira_negocios.service.ProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/products")
@RequiredArgsConstructor
public class ProductController {

    private static final String CAN_EDIT = "hasAnyRole('ADMINISTRADOR', 'BODEGUERO')";

    private final ProductService productService;
    private final ProductImportService importService;

    @GetMapping
    public PageResponse<ProductResponse> search(@RequestParam(required = false) String q,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(defaultValue = "false") boolean includeInactive,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return productService.search(q, categoryId, includeInactive, page, size);
    }

    @GetMapping("/{id}")
    public ProductResponse findById(@PathVariable Long id) {
        return productService.findById(id);
    }

    @GetMapping("/barcode/{barcode}")
    public ProductResponse findByBarcode(@PathVariable String barcode) {
        return productService.findByBarcode(barcode);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(CAN_EDIT)
    public ProductResponse create(@Valid @RequestBody ProductRequest request) {
        return productService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize(CAN_EDIT)
    public ProductResponse update(@PathVariable Long id, @Valid @RequestBody ProductRequest request) {
        return productService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(CAN_EDIT)
    public void delete(@PathVariable Long id) {
        productService.delete(id);
    }

    /**
     * Carga masiva desde CSV o Excel. Con dryRun=true (por defecto) solo revisa el archivo y
     * devuelve lo que haria fila por fila; con dryRun=false guarda las filas validas.
     * branchId (opcional): sucursal donde se registra la columna stock_inicial.
     */
    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize(CAN_EDIT)
    public ProductImportResponse importFile(@RequestParam("file") MultipartFile file,
            @RequestParam(required = false) Long branchId,
            @RequestParam(defaultValue = "true") boolean dryRun, Authentication auth) throws IOException {
        return importService.importFile(file.getOriginalFilename(), file.getBytes(), branchId, !dryRun,
                auth.getName());
    }

    /** Plantilla para la carga masiva. format: xlsx (por defecto) o csv. */
    @GetMapping("/import/template")
    @PreAuthorize(CAN_EDIT)
    public ResponseEntity<byte[]> template(@RequestParam(defaultValue = "xlsx") String format) {
        boolean csv = "csv".equalsIgnoreCase(format);
        byte[] content = importService.template(format);
        String filename = "plantilla-productos." + (csv ? "csv" : "xlsx");
        MediaType type = csv ? new MediaType("text", "csv", java.nio.charset.StandardCharsets.UTF_8)
                : MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(filename).build()
                        .toString())
                .contentType(type)
                .body(content);
    }
}
