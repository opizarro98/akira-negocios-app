package ec.akira.akira_negocios.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import ec.akira.akira_negocios.AbstractIntegrationTest;
import ec.akira.akira_negocios.repository.BranchProductRepo;
import ec.akira.akira_negocios.repository.CategoryRepo;
import ec.akira.akira_negocios.repository.InventoryMovementRepo;
import ec.akira.akira_negocios.repository.ProductRepo;

/** Carga masiva de productos desde CSV o Excel. */
@AutoConfigureMockMvc
class ProductImportIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private InventoryMovementRepo movementRepo;
    @Autowired
    private BranchProductRepo branchProductRepo;
    @Autowired
    private ProductRepo productRepo;
    @Autowired
    private CategoryRepo categoryRepo;

    @AfterEach
    void clean() {
        movementRepo.deleteAll();
        branchProductRepo.deleteAll();
        productRepo.deleteAll();
        categoryRepo.deleteAll();
    }

    private static final String CSV = """
            codigo_barras;nombre;categoria;proveedor;pvp;precio_venta;iva;stock_minimo;fecha_vencimiento;stock_inicial;columna_extra
            111;Leche entera 1L;Lacteos;;1,38;;;;;10;x
            222;Yogur natural;lacteos;Distribuidora Andina;;0.90;15;3;31/12/2027;5;
            333;Pan de agua;Panaderia Nueva;;;0.25;0;;;;
            222;Yogur repetido;Lacteos;;;1;;;;;
            444;Sin precio;Lacteos;;;;;;;;
            555;Malo;Lacteos;Nadie;;abc;;;;;
            """;

    @Test
    void previewThenApplyCreatesUpdatesAndLoadsStock() throws Exception {
        String admin = adminAuth();
        send(put("/company"), admin, """
                {"name":"Akira Market","ruc":"0190000000001","address":"Cuenca","ivaRate":15}
                """).andExpect(status().isOk());
        long branchId = id(send(post("/branches"), admin, "{\"name\":\"Sucursal Carga\",\"address\":\"Centro\"}")
                .andExpect(status().isCreated()), "branchId");
        send(post("/suppliers"), admin, """
                {"person":{"identification":"0108888888","firstName":"Ana","lastName":"Leon"},
                 "companyName":"Distribuidora Andina","creditDays":15}
                """).andExpect(status().isCreated());
        long categoryId = id(send(post("/categories"), admin, "{\"name\":\"Lacteos\"}")
                .andExpect(status().isCreated()), "categoryId");
        long milkId = id(send(post("/products"), admin, """
                {"name":"Leche","barcode":"111","purchasePrice":0.70,"retailPrice":1.00,"taxRate":15,
                 "minimumStock":5,"categoryId":%d}
                """.formatted(categoryId)).andExpect(status().isCreated()), "productId");

        // Revision: no guarda nada.
        upload(admin, CSV, branchId, true)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.applied").value(false))
                .andExpect(jsonPath("$.totalRows").value(6))
                .andExpect(jsonPath("$.created").value(2))
                .andExpect(jsonPath("$.updated").value(1))
                .andExpect(jsonPath("$.withErrors").value(3))
                .andExpect(jsonPath("$.stockLoaded").value(2))
                .andExpect(jsonPath("$.newCategories[0]").value("Panaderia Nueva"))
                .andExpect(jsonPath("$.newSuppliers.length()").value(0))
                .andExpect(jsonPath("$.ignoredColumns[0]").value("columnaextra"))
                .andExpect(jsonPath("$.rows[0].action").value("ACTUALIZAR"))
                .andExpect(jsonPath("$.rows[0].retailPriceWithTax").value(1.38))
                .andExpect(jsonPath("$.rows[1].categoryName").value("Lacteos"))
                .andExpect(jsonPath("$.rows[3].errors[0]").value("codigo_barras: repetido, ya aparece en la fila 3"))
                .andExpect(jsonPath("$.rows[4].errors[0]").value(
                        "precio_venta: indique precio_venta (sin IVA) o pvp (con IVA)"))
                .andExpect(jsonPath("$.rows[5].errors.length()").value(1))
                .andExpect(jsonPath("$.rows[5].notes[0]").value(
                        "Se creara el proveedor \"Nadie\"; complete sus datos en Proveedores"));
        assertThat(productRepo.count()).isEqualTo(1);
        assertThat(categoryRepo.findByNameIgnoreCase("Panaderia Nueva")).isEmpty();

        // Aplicar: guarda las filas validas y omite las demas.
        upload(admin, CSV, branchId, false)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.applied").value(true))
                .andExpect(jsonPath("$.created").value(2))
                .andExpect(jsonPath("$.rows[1].productId").isNumber());
        assertThat(productRepo.count()).isEqualTo(3);

        mvc.perform(get("/products/" + milkId).header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(jsonPath("$.name").value("Leche entera 1L"))
                .andExpect(jsonPath("$.retailPrice").value(1.20))
                .andExpect(jsonPath("$.retailPriceWithTax").value(1.38))
                .andExpect(jsonPath("$.purchasePrice").value(0.70))
                .andExpect(jsonPath("$.minimumStock").value(5));
        mvc.perform(get("/products/barcode/222").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(jsonPath("$.supplierName").value("Distribuidora Andina"))
                .andExpect(jsonPath("$.expirationDate").value("2027-12-31"));
        mvc.perform(get("/products/barcode/333").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(jsonPath("$.categoryName").value("Panaderia Nueva"))
                .andExpect(jsonPath("$.taxRate").value(0));
        mvc.perform(get("/stock").param("branchId", String.valueOf(branchId)).param("q", "111")
                .header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(jsonPath("$.content[0].stock").value(10));
        mvc.perform(get("/inventory-movements").param("branchId", String.valueOf(branchId))
                .header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].reason").value("Carga inicial desde archivo"));

        // Volver a importar el mismo archivo actualiza (no duplica) y suma el stock.
        upload(admin, CSV, branchId, false)
                .andExpect(jsonPath("$.created").value(0))
                .andExpect(jsonPath("$.updated").value(3));
        assertThat(productRepo.count()).isEqualTo(3);
        mvc.perform(get("/stock").param("branchId", String.valueOf(branchId)).param("q", "111")
                .header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(jsonPath("$.content[0].stock").value(20));
    }

    @Test
    void unknownSupplierIsCreatedPendingAndCanBeCompleted() throws Exception {
        String admin = adminAuth();
        String csv = """
                nombre;categoria;proveedor;precio_venta;iva
                Atun lata;Enlatados;Pesquera Nueva;1.40;15
                Sardinas;Enlatados;pesquera nueva;1.65;15
                Ruc desconocido;Enlatados;0109876543001;1.00;15
                """;

        upload(admin, csv, null, true)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.newSuppliers.length()").value(1))
                .andExpect(jsonPath("$.newSuppliers[0]").value("Pesquera Nueva"))
                .andExpect(jsonPath("$.rows[0].action").value("CREAR"))
                .andExpect(jsonPath("$.rows[2].errors[0]")
                        .value("proveedor: no existe un proveedor con RUC o cedula 0109876543001"));

        upload(admin, csv, null, false).andExpect(status().isOk()).andExpect(jsonPath("$.created").value(2));

        // Un solo proveedor para las dos filas, con los datos pendientes senalados.
        String list = mvc.perform(get("/suppliers").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        JsonNode pending = null;
        for (JsonNode s : objectMapper.readTree(list)) {
            if (s.get("companyName").asText().equals("Pesquera Nueva")) {
                assertThat(pending).as("proveedor duplicado").isNull();
                pending = s;
            }
        }
        assertThat(pending).isNotNull();
        assertThat(pending.get("person").get("identification").asText()).startsWith("PEND-");
        assertThat(pending.get("missingData").toString())
                .isEqualTo("[\"RUC o cedula\",\"Nombre del contacto\",\"Telefono\"]");
        long supplierId = pending.get("supplierId").asLong();

        // No se acepta otra identificacion temporal; la real si reemplaza a la temporal.
        send(put("/suppliers/" + supplierId), admin, """
                {"person":{"identification":"PEND-123","firstName":"Luis","lastName":"Mora"},
                 "companyName":"Pesquera Nueva","creditDays":0}
                """).andExpect(status().isUnprocessableEntity());
        send(put("/suppliers/" + supplierId), admin, """
                {"person":{"identification":"0107777777001","firstName":"Luis","lastName":"Mora",
                 "mobilePhone":"0991234567"},
                 "companyName":"Pesquera Nueva","creditDays":30}
                """).andExpect(status().isOk())
                .andExpect(jsonPath("$.person.identification").value("0107777777001"))
                .andExpect(jsonPath("$.missingData.length()").value(0));

        // Una vez completa, la identificacion ya no se puede cambiar.
        send(put("/suppliers/" + supplierId), admin, """
                {"person":{"identification":"0106666666001","firstName":"Luis","lastName":"Mora"},
                 "companyName":"Pesquera Nueva","creditDays":30}
                """).andExpect(status().isUnprocessableEntity());
    }

    @Test
    void stockWithoutBranchAndMissingColumnsAreReported() throws Exception {
        String admin = adminAuth();
        upload(admin, "nombre,categoria,precio_venta,iva,stock_inicial\nAgua,Bebidas,0.40,15,12\n", null, true)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rows[0].errors[0]")
                        .value("stock_inicial: elija la sucursal en \"Cargar la columna stock_inicial en\" o deje la columna vacia"));
        upload(admin, "nombre,precio_venta\nAgua,0.40\n", null, true)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.startsWith(
                        "Faltan columnas en el archivo: categoria")));
    }

    @Test
    void templateCanBeImportedAndSellersCannotImport() throws Exception {
        String admin = adminAuth();
        send(put("/company"), admin, """
                {"name":"Akira Market","ruc":"0190000000001","address":"Cuenca","ivaRate":15}
                """).andExpect(status().isOk());
        byte[] template = mvc.perform(get("/products/import/template").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                        .string(HttpHeaders.CONTENT_DISPOSITION, org.hamcrest.Matchers.containsString(".xlsx")))
                .andReturn().getResponse().getContentAsByteArray();
        long branchId = id(send(post("/branches"), admin, "{\"name\":\"Sucursal Plantilla\",\"address\":\"Centro\"}")
                .andExpect(status().isCreated()), "branchId");
        mvc.perform(multipart("/products/import")
                .file(new MockMultipartFile("file", "plantilla-productos.xlsx", null, template))
                .param("branchId", String.valueOf(branchId))
                .header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.created").value(2))
                .andExpect(jsonPath("$.withErrors").value(0))
                .andExpect(jsonPath("$.rows[0].barcode").value("7861234500011"))
                .andExpect(jsonPath("$.rows[0].retailPriceWithTax").value(1.15));

        String csvTemplate = mvc.perform(get("/products/import/template").param("format", "csv")
                .header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        upload(admin, csvTemplate, branchId, true).andExpect(jsonPath("$.withErrors").value(0));

        send(post("/employees"), admin, """
                {"person":{"identification":"0109999999","firstName":"Rosa","lastName":"Paz"},
                 "hireDate":"2026-12-01","status":"ACTIVO",
                 "username":"vendedor3","password":"Vendedor123","roles":["VENDEDOR"]}
                """).andExpect(status().isCreated());
        upload(bearer(token("vendedor3", "Vendedor123")), csvTemplate, null, true)
                .andExpect(status().isForbidden());
    }

    // ---- helpers ----

    private ResultActions upload(String auth, String csv, Long branchId, boolean dryRun) throws Exception {
        var request = multipart("/products/import")
                .file(new MockMultipartFile("file", "productos.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8)))
                .param("dryRun", String.valueOf(dryRun))
                .header(HttpHeaders.AUTHORIZATION, auth);
        if (branchId != null) {
            request.param("branchId", String.valueOf(branchId));
        }
        return mvc.perform(request);
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String auth, String body) throws Exception {
        return mvc.perform(request.header(HttpHeaders.AUTHORIZATION, auth)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private long id(ResultActions result, String field) throws Exception {
        JsonNode json = objectMapper.readTree(result.andReturn().getResponse().getContentAsString());
        return json.get(field).asLong();
    }

    private String adminAuth() throws Exception {
        return bearer(token("admin", "Admin12345"));
    }

    private String token(String username, String password) throws Exception {
        String body = mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).get("token").asText();
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }
}
