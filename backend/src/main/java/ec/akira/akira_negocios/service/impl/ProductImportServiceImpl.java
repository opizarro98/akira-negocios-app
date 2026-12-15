package ec.akira.akira_negocios.service.impl;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ec.akira.akira_negocios.error.BusinessException;
import ec.akira.akira_negocios.model.dto.inventory.MovementRequest;
import ec.akira.akira_negocios.model.dto.product.ProductImportResponse;
import ec.akira.akira_negocios.model.dto.product.ProductImportRow;
import ec.akira.akira_negocios.model.dto.product.ProductImportRow.Action;
import ec.akira.akira_negocios.model.dto.product.ProductRequest;
import ec.akira.akira_negocios.model.dto.product.ProductResponse;
import ec.akira.akira_negocios.model.entity.Branch;
import ec.akira.akira_negocios.model.entity.Category;
import ec.akira.akira_negocios.model.entity.Company;
import ec.akira.akira_negocios.model.entity.Product;
import ec.akira.akira_negocios.model.entity.Supplier;
import ec.akira.akira_negocios.model.enumEntity.TypeInventoryMovementEnum;
import ec.akira.akira_negocios.model.enumEntity.TypeProductEnum;
import ec.akira.akira_negocios.repository.CategoryRepo;
import ec.akira.akira_negocios.repository.CompanyRepo;
import ec.akira.akira_negocios.repository.ProductRepo;
import ec.akira.akira_negocios.repository.SupplierRepo;
import ec.akira.akira_negocios.service.BranchService;
import ec.akira.akira_negocios.service.InventoryService;
import ec.akira.akira_negocios.service.ProductImportService;
import ec.akira.akira_negocios.service.ProductService;
import ec.akira.akira_negocios.service.SupplierService;
import ec.akira.akira_negocios.util.TabularFileReader;
import ec.akira.akira_negocios.util.TabularFileReader.SheetRow;
import ec.akira.akira_negocios.util.TabularFileReader.Table;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ProductImportServiceImpl implements ProductImportService {

    static final String STOCK_REASON = "Carga inicial desde archivo";

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final BigDecimal CENT = new BigDecimal("0.01");
    private static final int MAX_QUANTITY = 1_000_000;
    private static final List<DateTimeFormatter> DATE_FORMATS = List.of(
            DateTimeFormatter.ISO_LOCAL_DATE,
            DateTimeFormatter.ofPattern("d/M/yyyy"),
            DateTimeFormatter.ofPattern("d-M-yyyy"),
            DateTimeFormatter.ofPattern("yyyy/M/d"));

    /** Columnas del archivo. label es el nombre en la plantilla; aliases, otros nombres aceptados. */
    enum Column {
        BARCODE("codigo_barras", "Codigo de barras. Si ya existe un producto con ese codigo, se actualiza.",
                "codigodebarras", "codigo", "barcode", "ean"),
        NAME("nombre", "Obligatorio. Nombre del producto (maximo 150 caracteres).", "producto", "name"),
        DESCRIPTION("descripcion", "Opcional.", "description"),
        CATEGORY("categoria", "Obligatorio. Si la categoria no existe, se crea.", "category"),
        SUPPLIER("proveedor", "Opcional. Nombre de la empresa o RUC/cedula del proveedor. Si el nombre no "
                + "existe, se crea el proveedor y queda pendiente completar sus datos en Proveedores.", "supplier"),
        PURCHASE_PRICE("precio_compra", "Opcional. Costo del producto.", "costo", "preciodecompra"),
        RETAIL_PRICE("precio_venta", "Precio de venta SIN IVA. Llene este o pvp.", "preciodeventa",
                "preciosiniva", "precio"),
        PVP("pvp", "Precio final CON IVA. Si lo llena, el sistema calcula el precio sin IVA.", "preciofinal",
                "precioconiva", "preciopublico"),
        WHOLESALE_PRICE("precio_mayorista", "Opcional. Precio al por mayor sin IVA.", "mayorista",
                "preciopormayor"),
        TAX_RATE("iva", "Tarifa de IVA en porcentaje: 15 o 0. Vacio = IVA de la empresa.", "tarifaiva",
                "porcentajeiva"),
        MINIMUM_STOCK("stock_minimo", "Opcional. Cantidad para la alerta de stock bajo (por defecto 0).",
                "minimo", "stockmin"),
        EXPIRATION_DATE("fecha_vencimiento", "Opcional. Formato dd/mm/aaaa o aaaa-mm-dd.", "vencimiento",
                "fechaexpiracion", "caducidad", "fechadecaducidad"),
        INITIAL_STOCK("stock_inicial", "Opcional. Unidades que entran a la sucursal elegida al importar.",
                "stock", "cantidad", "existencia", "existencias");

        final String label;
        final String help;
        final Set<String> keys = new LinkedHashSet<>();

        Column(String label, String help, String... aliases) {
            this.label = label;
            this.help = help;
            keys.add(TabularFileReader.normalizeHeader(label));
            for (String alias : aliases) {
                keys.add(TabularFileReader.normalizeHeader(alias));
            }
        }
    }

    /** Nombre de columna para los mensajes de validacion de ProductRequest. */
    private static final Map<String, Column> FIELD_COLUMNS = Map.ofEntries(
            Map.entry("name", Column.NAME), Map.entry("description", Column.DESCRIPTION),
            Map.entry("purchasePrice", Column.PURCHASE_PRICE), Map.entry("retailPrice", Column.RETAIL_PRICE),
            Map.entry("wholesalePrice", Column.WHOLESALE_PRICE), Map.entry("taxRate", Column.TAX_RATE),
            Map.entry("barcode", Column.BARCODE), Map.entry("minimumStock", Column.MINIMUM_STOCK),
            Map.entry("expirationDate", Column.EXPIRATION_DATE), Map.entry("categoryId", Column.CATEGORY));

    private final ProductRepo productRepo;
    private final CategoryRepo categoryRepo;
    private final SupplierRepo supplierRepo;
    private final CompanyRepo companyRepo;
    private final ProductService productService;
    private final SupplierService supplierService;
    private final InventoryService inventoryService;
    private final BranchService branchService;
    private final Validator validator;

    /** Fila ya interpretada. request lleva categoryId null si la categoria se va a crear. */
    static final class Plan {
        final int row;
        final List<String> errors = new ArrayList<>();
        final List<String> notes = new ArrayList<>();
        String barcode;
        String name;
        String categoryName;
        Long categoryId;
        /** Clave del proveedor que se creara al guardar (null si ya existe o no se indico). */
        String newSupplierKey;
        Long existingId;
        boolean reactivate;
        Integer initialStock;
        ProductRequest request;
        Long savedId;

        Plan(int row) {
            this.row = row;
        }
    }

    @Override
    @Transactional
    public ProductImportResponse importFile(String filename, byte[] content, Long branchId, boolean apply,
            String username) {
        Table table = TabularFileReader.read(filename, content);
        Map<Column, String> columns = resolveColumns(table.headers());
        List<String> ignored = table.headers().stream()
                .filter(h -> !h.isEmpty() && !columns.containsValue(h))
                .distinct().toList();
        if (table.rows().isEmpty()) {
            throw new BusinessException("El archivo no tiene filas de productos debajo de la cabecera");
        }

        Branch branch = branchId != null ? branchService.requireActive(branchId) : null;
        BigDecimal defaultTax = companyRepo.findFirstByOrderByCompanyIdAsc().map(Company::getIvaRate).orElse(null);

        Context ctx = new Context();
        List<Plan> plans = new ArrayList<>();
        for (SheetRow row : table.rows()) {
            plans.add(plan(row, columns, branch != null, defaultTax, ctx));
        }

        int created = 0;
        int updated = 0;
        int stockLoaded = 0;
        for (Plan p : plans) {
            if (!p.errors.isEmpty()) {
                continue;
            }
            if (p.existingId == null) {
                created++;
            } else {
                updated++;
            }
            if (p.initialStock != null && p.initialStock > 0) {
                stockLoaded++;
            }
            if (apply) {
                save(p, branch, username, ctx);
            }
        }

        List<ProductImportRow> rows = plans.stream().map(this::toRow).toList();
        // Solo los proveedores de filas validas: los de filas con error no se crean.
        List<String> newSuppliers = plans.stream()
                .filter(p -> p.errors.isEmpty() && p.newSupplierKey != null)
                .map(p -> ctx.newSuppliers.get(p.newSupplierKey))
                .distinct().toList();
        int withErrors = (int) plans.stream().filter(p -> !p.errors.isEmpty()).count();
        return new ProductImportResponse(apply, plans.size(), created, updated, withErrors, stockLoaded,
                List.copyOf(ctx.newCategories.values()), newSuppliers, ignored, rows);
    }

    /** Estado compartido entre filas: busquedas ya hechas y duplicados dentro del archivo. */
    private static final class Context {
        final Map<String, Optional<Category>> categories = new HashMap<>();
        final Map<String, String> newCategories = new java.util.LinkedHashMap<>();
        final Map<String, Long> createdCategoryIds = new HashMap<>();
        final Map<String, Object> suppliers = new HashMap<>();
        /** Proveedores que no existen: clave en minusculas -> nombre como aparece la primera vez. */
        final Map<String, String> newSuppliers = new HashMap<>();
        final Map<String, Long> createdSupplierIds = new HashMap<>();
        final Map<String, Integer> barcodes = new HashMap<>();
        final Map<String, Integer> names = new HashMap<>();
    }

    private Map<Column, String> resolveColumns(List<String> headers) {
        Map<Column, String> found = new java.util.EnumMap<>(Column.class);
        for (Column column : Column.values()) {
            headers.stream().filter(column.keys::contains).findFirst().ifPresent(h -> found.put(column, h));
        }
        List<String> missing = new ArrayList<>();
        if (!found.containsKey(Column.NAME)) {
            missing.add(Column.NAME.label);
        }
        if (!found.containsKey(Column.CATEGORY)) {
            missing.add(Column.CATEGORY.label);
        }
        if (!found.containsKey(Column.RETAIL_PRICE) && !found.containsKey(Column.PVP)) {
            missing.add(Column.RETAIL_PRICE.label + " o " + Column.PVP.label);
        }
        if (!missing.isEmpty()) {
            throw new BusinessException("Faltan columnas en el archivo: " + String.join(", ", missing)
                    + ". Descargue la plantilla para ver el formato");
        }
        return found;
    }

    private Plan plan(SheetRow row, Map<Column, String> columns, boolean hasBranch, BigDecimal defaultTax,
            Context ctx) {
        Plan p = new Plan(row.number());
        java.util.function.Function<Column, String> cell = c -> columns.containsKey(c) ? row.get(columns.get(c))
                : null;

        p.name = cell.apply(Column.NAME);
        p.barcode = cell.apply(Column.BARCODE);
        p.categoryName = cell.apply(Column.CATEGORY);
        if (p.name == null) {
            p.errors.add("nombre: es obligatorio");
        }

        // Duplicados dentro del mismo archivo.
        if (p.barcode != null) {
            Integer first = ctx.barcodes.putIfAbsent(p.barcode, p.row);
            if (first != null) {
                p.errors.add("codigo_barras: repetido, ya aparece en la fila " + first);
            }
        } else if (p.name != null) {
            Integer first = ctx.names.putIfAbsent(p.name.toLowerCase(Locale.ROOT), p.row);
            if (first != null) {
                p.errors.add("nombre: repetido sin codigo de barras, ya aparece en la fila " + first);
            }
        }

        // Producto existente: por codigo de barras, o por nombre si no tiene codigo.
        Product existing = null;
        if (p.barcode != null) {
            existing = productRepo.findByBarcode(p.barcode).orElse(null);
        } else if (p.name != null) {
            List<Product> sameName = productRepo.findByBarcodeIsNullAndNameIgnoreCase(p.name);
            if (sameName.size() > 1) {
                p.errors.add("nombre: hay varios productos sin codigo llamados \"" + p.name
                        + "\"; agregue el codigo de barras");
            } else if (sameName.size() == 1) {
                existing = sameName.get(0);
            }
        }
        if (existing != null) {
            p.existingId = existing.getProductId();
            if (!Boolean.TRUE.equals(existing.getActive())) {
                p.reactivate = true;
                p.notes.add("El producto estaba inactivo y se reactivara");
            }
        }

        resolveCategory(p, ctx);
        Long supplierId = resolveSupplier(cell.apply(Column.SUPPLIER), p, ctx);

        BigDecimal tax = percent(cell.apply(Column.TAX_RATE), p);
        if (tax == null && cell.apply(Column.TAX_RATE) == null) {
            tax = existing != null ? existing.getTaxRate() : defaultTax;
            if (tax == null) {
                p.errors.add("iva: indique la tarifa o configure primero los datos de la empresa");
            }
        }

        BigDecimal retail = decimal(cell.apply(Column.RETAIL_PRICE), Column.RETAIL_PRICE, p);
        BigDecimal pvp = decimal(cell.apply(Column.PVP), Column.PVP, p);
        if (retail == null && pvp != null && tax != null) {
            retail = retailFromPvp(pvp, tax, p);
        }
        if (retail == null && cell.apply(Column.RETAIL_PRICE) == null && cell.apply(Column.PVP) == null) {
            if (existing != null) {
                retail = existing.getRetailPrice();
            } else {
                p.errors.add("precio_venta: indique precio_venta (sin IVA) o pvp (con IVA)");
            }
        }

        BigDecimal purchase = decimal(cell.apply(Column.PURCHASE_PRICE), Column.PURCHASE_PRICE, p);
        BigDecimal wholesale = decimal(cell.apply(Column.WHOLESALE_PRICE), Column.WHOLESALE_PRICE, p);
        Integer minimum = integer(cell.apply(Column.MINIMUM_STOCK), Column.MINIMUM_STOCK, p);
        LocalDate expiration = date(cell.apply(Column.EXPIRATION_DATE), p);
        String description = cell.apply(Column.DESCRIPTION);

        p.initialStock = integer(cell.apply(Column.INITIAL_STOCK), Column.INITIAL_STOCK, p);
        if (p.initialStock != null) {
            if (p.initialStock < 0 || p.initialStock > MAX_QUANTITY) {
                p.errors.add("stock_inicial: debe estar entre 0 y " + MAX_QUANTITY);
            } else if (p.initialStock > 0 && !hasBranch) {
                p.errors.add("stock_inicial: elija la sucursal en \"Cargar la columna stock_inicial en\" o deje la columna vacia");
            }
        }

        // En una actualizacion, las celdas vacias conservan el valor actual.
        if (existing != null) {
            description = description != null ? description : existing.getDescription();
            purchase = purchase != null ? purchase : existing.getPurchasePrice();
            wholesale = wholesale != null ? wholesale : existing.getWholesalePrice();
            minimum = minimum != null ? minimum : existing.getMinimumStock();
            expiration = expiration != null ? expiration : existing.getExpirationDate();
            if (supplierId == null && cell.apply(Column.SUPPLIER) == null && existing.getSupplier() != null) {
                supplierId = existing.getSupplier().getSupplierId();
            }
        }

        p.request = new ProductRequest(p.name, description, purchase, retail, wholesale, tax, expiration,
                existing != null ? existing.getImage() : null, p.barcode,
                existing != null ? existing.getType() : TypeProductEnum.NORMAL,
                minimum != null ? minimum : 0,
                p.categoryId != null ? p.categoryId : Long.valueOf(0), supplierId);
        if (p.errors.isEmpty()) {
            for (ConstraintViolation<ProductRequest> v : validator.validate(p.request)) {
                String field = v.getPropertyPath().toString();
                Column column = FIELD_COLUMNS.get(field);
                p.errors.add((column != null ? column.label : field) + ": " + v.getMessage());
            }
        }
        return p;
    }

    private void resolveCategory(Plan p, Context ctx) {
        if (p.categoryName == null) {
            p.errors.add("categoria: es obligatoria");
            return;
        }
        if (p.categoryName.length() > 100) {
            p.errors.add("categoria: maximo 100 caracteres");
            return;
        }
        String key = p.categoryName.toLowerCase(Locale.ROOT);
        Optional<Category> category = ctx.categories.computeIfAbsent(key,
                k -> categoryRepo.findByNameIgnoreCase(p.categoryName));
        if (category.isEmpty()) {
            ctx.newCategories.putIfAbsent(key, p.categoryName);
            p.notes.add("Se creara la categoria \"" + ctx.newCategories.get(key) + "\"");
        } else if (!Boolean.TRUE.equals(category.get().getActive())) {
            p.errors.add("categoria: \"" + category.get().getName() + "\" esta inactiva");
        } else {
            p.categoryId = category.get().getCategoryId();
            p.categoryName = category.get().getName();
        }
    }

    /** Marca de un proveedor que no existe y se creara con datos pendientes. */
    private record PendingSupplier(String name) {
    }

    /**
     * Proveedor por RUC/cedula o por nombre exacto de la empresa. Si el nombre no existe, el
     * proveedor se crea al guardar (ver save) y la fila devuelve null como id por ahora.
     */
    private Long resolveSupplier(String value, Plan p, Context ctx) {
        if (value == null) {
            return null;
        }
        String key = value.toLowerCase(Locale.ROOT);
        Object result = ctx.suppliers.computeIfAbsent(key, k -> {
            Optional<Supplier> byId = supplierRepo.findFirstByPersonIdentification(value);
            if (byId.isPresent()) {
                return byId.get().getSupplierId();
            }
            List<Supplier> byName = supplierRepo.findByCompanyNameIgnoreCase(value);
            if (byName.size() == 1) {
                return byName.get(0).getSupplierId();
            }
            if (byName.size() > 1) {
                return "proveedor: hay varios proveedores \"" + value + "\"; use su RUC o cedula";
            }
            if (value.matches("\\d+")) {
                // Parece un RUC o cedula: sin nombre de empresa no se puede crear el proveedor.
                return "proveedor: no existe un proveedor con RUC o cedula " + value;
            }
            if (value.length() > 150) {
                return "proveedor: maximo 150 caracteres";
            }
            return new PendingSupplier(value);
        });
        if (result instanceof Long id) {
            return id;
        }
        if (result instanceof PendingSupplier pending) {
            ctx.newSuppliers.putIfAbsent(key, pending.name());
            p.newSupplierKey = key;
            p.notes.add("Se creara el proveedor \"" + pending.name() + "\"; complete sus datos en Proveedores");
            return null;
        }
        p.errors.add((String) result);
        return null;
    }

    private void save(Plan p, Branch branch, String username, Context ctx) {
        Long categoryId = p.categoryId;
        if (categoryId == null) {
            String key = p.categoryName.toLowerCase(Locale.ROOT);
            categoryId = ctx.createdCategoryIds.computeIfAbsent(key, k -> {
                Category category = new Category();
                category.setName(ctx.newCategories.get(k));
                return categoryRepo.save(category).getCategoryId();
            });
        }
        ProductRequest r = p.request;
        Long supplierId = r.supplierId();
        if (p.newSupplierKey != null) {
            supplierId = ctx.createdSupplierIds.computeIfAbsent(p.newSupplierKey,
                    k -> supplierService.createPending(ctx.newSuppliers.get(k)));
        }
        ProductRequest request = new ProductRequest(r.name(), r.description(), r.purchasePrice(), r.retailPrice(),
                r.wholesalePrice(), r.taxRate(), r.expirationDate(), r.image(), r.barcode(), r.type(),
                r.minimumStock(), categoryId, supplierId);

        ProductResponse saved;
        if (p.existingId == null) {
            saved = productService.create(request);
        } else {
            if (p.reactivate) {
                productRepo.findById(p.existingId).ifPresent(prod -> prod.setActive(true));
            }
            saved = productService.update(p.existingId, request);
        }
        p.savedId = saved.productId();

        if (branch != null && p.initialStock != null && p.initialStock > 0) {
            inventoryService.register(new MovementRequest(branch.getBranchId(), saved.productId(),
                    TypeInventoryMovementEnum.ENTRADA, p.initialStock, STOCK_REASON), username);
        }
    }

    private ProductImportRow toRow(Plan p) {
        Action action = !p.errors.isEmpty() ? Action.ERROR : p.existingId == null ? Action.CREAR : Action.ACTUALIZAR;
        BigDecimal withTax = null;
        if (p.request != null && p.request.retailPrice() != null && p.request.taxRate() != null) {
            withTax = withTax(p.request.retailPrice(), p.request.taxRate());
        }
        Long productId = p.savedId != null ? p.savedId : p.existingId;
        return new ProductImportRow(p.row, p.barcode, p.name, p.categoryName, withTax, p.initialStock, action,
                productId, List.copyOf(p.errors), List.copyOf(p.notes));
    }

    // ---- conversion de celdas ----

    static BigDecimal withTax(BigDecimal retail, BigDecimal rate) {
        return retail.multiply(BigDecimal.ONE.add(rate.divide(HUNDRED, 6, RoundingMode.HALF_UP)))
                .setScale(2, RoundingMode.HALF_UP);
    }

    /** Precio sin IVA que, al sumarle el IVA, da exactamente el PVP (si existe con 2 decimales). */
    static BigDecimal retailFromPvp(BigDecimal pvp, BigDecimal rate, Plan p) {
        BigDecimal target = pvp.setScale(2, RoundingMode.HALF_UP);
        BigDecimal factor = BigDecimal.ONE.add(rate.divide(HUNDRED, 6, RoundingMode.HALF_UP));
        BigDecimal base = target.divide(factor, 2, RoundingMode.HALF_UP);
        for (BigDecimal candidate : List.of(base, base.subtract(CENT), base.add(CENT))) {
            if (candidate.signum() > 0 && withTax(candidate, rate).compareTo(target) == 0) {
                return candidate;
            }
        }
        if (p != null) {
            p.notes.add("Por redondeo el PVP queda en $" + withTax(base, rate).toPlainString());
        }
        return base;
    }

    private static BigDecimal decimal(String raw, Column column, Plan p) {
        if (raw == null) {
            return null;
        }
        String s = raw.replace("$", "").replace("%", "").replace(" ", "").replace(" ", "");
        int comma = s.lastIndexOf(',');
        int dot = s.lastIndexOf('.');
        if (comma >= 0 && dot >= 0) {
            s = comma > dot ? s.replace(".", "").replace(',', '.') : s.replace(",", "");
        } else if (comma >= 0) {
            s = s.replace(',', '.');
        }
        try {
            return new BigDecimal(s);
        } catch (NumberFormatException e) {
            p.errors.add(column.label + ": \"" + raw + "\" no es un numero valido");
            return null;
        }
    }

    /** IVA en porcentaje; acepta 15, "15%" o 0.15. */
    private static BigDecimal percent(String raw, Plan p) {
        BigDecimal value = decimal(raw, Column.TAX_RATE, p);
        if (value != null && value.signum() > 0 && value.compareTo(BigDecimal.ONE) < 0) {
            value = value.multiply(HUNDRED);
        }
        return value != null ? value.stripTrailingZeros().setScale(2, RoundingMode.HALF_UP) : null;
    }

    private static Integer integer(String raw, Column column, Plan p) {
        BigDecimal value = decimal(raw, column, p);
        if (value == null) {
            return null;
        }
        try {
            return value.stripTrailingZeros().intValueExact();
        } catch (ArithmeticException e) {
            p.errors.add(column.label + ": debe ser un numero entero");
            return null;
        }
    }

    private static LocalDate date(String raw, Plan p) {
        if (raw == null) {
            return null;
        }
        String s = raw.length() > 10 && raw.charAt(10) == 'T' ? raw.substring(0, 10) : raw;
        for (DateTimeFormatter format : DATE_FORMATS) {
            try {
                return LocalDate.parse(s, format);
            } catch (DateTimeParseException ignored) {
                // se prueba el siguiente formato
            }
        }
        p.errors.add(Column.EXPIRATION_DATE.label + ": \"" + raw + "\" no es una fecha valida (use dd/mm/aaaa)");
        return null;
    }

    // ---- plantilla ----

    private static final List<List<String>> EXAMPLES = List.of(
            List.of("7861234500011", "Leche entera 1L", "Funda de 1 litro", "Lacteos", "", "0.85", "", "1.15",
                    "", "15", "6", "", "24"),
            List.of("7861234500028", "Arroz blanco 2kg", "", "Granos", "", "1.90", "2.20", "", "2.10", "0", "10",
                    "", "40"));

    @Override
    public byte[] template(String format) {
        List<String> headers = java.util.Arrays.stream(Column.values()).map(c -> c.label).toList();
        if ("csv".equalsIgnoreCase(format)) {
            // ";" y BOM UTF-8: asi Excel en espanol lo abre en columnas y con tildes.
            String csv = "﻿" + String.join(";", headers) + "\r\n"
                    + EXAMPLES.stream().map(r -> String.join(";", r)).collect(Collectors.joining("\r\n")) + "\r\n";
            return csv.getBytes(StandardCharsets.UTF_8);
        }
        if (!"xlsx".equalsIgnoreCase(format)) {
            throw new IllegalArgumentException("Formato de plantilla no soportado: use xlsx o csv");
        }
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Font bold = workbook.createFont();
            bold.setBold(true);
            CellStyle headerStyle = workbook.createCellStyle();
            headerStyle.setFont(bold);
            CellStyle textStyle = workbook.createCellStyle();
            textStyle.setDataFormat(workbook.createDataFormat().getFormat("@"));

            Sheet sheet = workbook.createSheet("Productos");
            Row header = sheet.createRow(0);
            for (int c = 0; c < headers.size(); c++) {
                header.createCell(c).setCellValue(headers.get(c));
                header.getCell(c).setCellStyle(headerStyle);
            }
            // El codigo de barras como texto: Excel no le quita ceros ni lo pasa a notacion cientifica.
            sheet.setDefaultColumnStyle(Column.BARCODE.ordinal(), textStyle);
            for (int r = 0; r < EXAMPLES.size(); r++) {
                Row row = sheet.createRow(r + 1);
                List<String> values = EXAMPLES.get(r);
                for (int c = 0; c < values.size(); c++) {
                    String v = values.get(c);
                    if (v.isEmpty()) {
                        continue;
                    }
                    if (c == Column.BARCODE.ordinal() || !v.matches("-?\\d+(\\.\\d+)?")) {
                        row.createCell(c).setCellValue(v);
                        if (c == Column.BARCODE.ordinal()) {
                            row.getCell(c).setCellStyle(textStyle);
                        }
                    } else {
                        row.createCell(c).setCellValue(Double.parseDouble(v));
                    }
                }
            }
            for (int c = 0; c < headers.size(); c++) {
                sheet.setColumnWidth(c, (c == Column.NAME.ordinal() ? 30 : 18) * 256);
            }
            sheet.createFreezePane(0, 1);

            Sheet help = workbook.createSheet("Instrucciones");
            Row helpHeader = help.createRow(0);
            helpHeader.createCell(0).setCellValue("Columna");
            helpHeader.createCell(1).setCellValue("Descripcion");
            helpHeader.getCell(0).setCellStyle(headerStyle);
            helpHeader.getCell(1).setCellStyle(headerStyle);
            int i = 1;
            for (Column column : Column.values()) {
                Row row = help.createRow(i++);
                row.createCell(0).setCellValue(column.label);
                row.createCell(1).setCellValue(column.help);
            }
            help.createRow(i + 1).createCell(0).setCellValue(
                    "Llene la hoja Productos (la primera). Puede borrar las filas de ejemplo y las columnas opcionales.");
            help.setColumnWidth(0, 22 * 256);
            help.setColumnWidth(1, 95 * 256);

            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo generar la plantilla", e);
        }
    }
}
