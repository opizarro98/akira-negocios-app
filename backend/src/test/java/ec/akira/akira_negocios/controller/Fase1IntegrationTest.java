package ec.akira.akira_negocios.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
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

/** Flujos de la fase 1: empresa, sucursales, clientes, empleados, productos e inventario. */
@AutoConfigureMockMvc
class Fase1IntegrationTest extends AbstractIntegrationTest {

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

    /** Las otras pruebas borran categorias: no dejamos productos que las referencien. */
    @AfterEach
    void cleanInventory() {
        movementRepo.deleteAll();
        branchProductRepo.deleteAll();
        productRepo.deleteAll();
        categoryRepo.deleteAll();
    }

    @Test
    void companyIsUpsertedAndRequiresAdmin() throws Exception {
        String admin = adminAuth();
        String body = """
                {"name":"Akira Market","ruc":"0190000000001","address":"Cuenca","ivaRate":15}
                """;
        send(put("/company"), admin, body).andExpect(status().isOk())
                .andExpect(jsonPath("$.ruc").value("0190000000001"));
        send(put("/company"), admin, body.replace("Akira Market", "Akira Market 2")).andExpect(status().isOk());
        mvc.perform(get("/company").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Akira Market 2"));
        send(put("/company"), admin, body.replace("0190000000001", "123")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.ruc").exists());
    }

    @Test
    void consumidorFinalAndBanksAreSeeded() throws Exception {
        mvc.perform(get("/clients/by-identification/9999999999999").header(HttpHeaders.AUTHORIZATION, adminAuth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.person.firstName").value("CONSUMIDOR"));
    }

    @Test
    void clientReusesExistingPersonAndProtectsConsumidorFinal() throws Exception {
        String admin = adminAuth();
        // La misma persona primero como proveedor, luego como cliente: no se duplica.
        send(post("/suppliers"), admin, """
                {"person":{"identification":"0105555555","firstName":"Maria","lastName":"Vega"},
                 "companyName":"Distribuidora Vega","creditDays":30}
                """).andExpect(status().isCreated());
        long clientId = id(send(post("/clients"), admin, """
                {"person":{"identification":"0105555555","firstName":"Maria","lastName":"Vega Ortiz"}}
                """).andExpect(status().isCreated())
                .andExpect(jsonPath("$.person.lastName").value("Vega Ortiz")), "clientId");
        send(post("/clients"), admin, """
                {"person":{"identification":"0105555555","firstName":"Maria","lastName":"Vega"}}
                """).andExpect(status().isConflict());
        mvc.perform(get("/clients").param("q", "vega").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].clientId").value(clientId));

        long cf = id(mvc.perform(get("/clients/by-identification/9999999999999")
                .header(HttpHeaders.AUTHORIZATION, admin)), "clientId");
        mvc.perform(delete("/clients/" + cf).header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void employeeLifecycle() throws Exception {
        String admin = adminAuth();
        long branchId = createBranch(admin, "Sucursal Empleados");
        long employeeId = id(send(post("/employees"), admin, """
                {"person":{"identification":"0106666666","firstName":"Pedro","lastName":"Ruiz"},
                 "hireDate":"2026-12-01","status":"ACTIVO","branchId":%d,
                 "username":"bodega1","password":"Bodega1234","roles":["BODEGUERO"]}
                """.formatted(branchId)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.branchName").value("Sucursal Empleados")), "employeeId");

        // El empleado cambia su propia contrasena.
        String own = bearer(token("bodega1", "Bodega1234"));
        send(put("/auth/password"), own, "{\"currentPassword\":\"mala\",\"newPassword\":\"Nueva12345\"}")
                .andExpect(status().isUnprocessableEntity());
        send(put("/auth/password"), own, "{\"currentPassword\":\"Bodega1234\",\"newPassword\":\"Nueva12345\"}")
                .andExpect(status().isNoContent());

        // El admin la restablece y luego agrega un rol.
        send(put("/employees/" + employeeId + "/password"), admin, "{\"newPassword\":\"Reset12345\"}")
                .andExpect(status().isNoContent());
        token("bodega1", "Reset12345");
        send(put("/employees/" + employeeId), admin, """
                {"person":{"identification":"0106666666","firstName":"Pedro","lastName":"Ruiz"},
                 "position":"Jefe de bodega","hireDate":"2026-12-01","status":"ACTIVO","branchId":%d,
                 "roles":["BODEGUERO","VENDEDOR"]}
                """.formatted(branchId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.roles.length()").value(2));

        // Desactivado ya no puede entrar.
        mvc.perform(delete("/employees/" + employeeId).header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isNoContent());
        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"bodega1\",\"password\":\"Reset12345\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void inactiveEmployeeCannotLogIn() throws Exception {
        String admin = adminAuth();
        long branchId = createBranch(admin, "Sucursal Inactivos");
        String employee = """
                {"person":{"identification":"0107373737","firstName":"Lia","lastName":"Paz"},
                 "hireDate":"2026-12-01","status":"%s","branchId":%d,"roles":["VENDEDOR"]%s}
                """;

        // Creado como INACTIVO: no puede iniciar sesion.
        long employeeId = id(send(post("/employees"), admin, employee.formatted("INACTIVO", branchId,
                ",\"username\":\"inactiva1\",\"password\":\"Inactiva123\""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("INACTIVO")), "employeeId");
        login("inactiva1", "Inactiva123").andExpect(status().isUnauthorized());

        // Al activarlo ya puede entrar.
        send(put("/employees/" + employeeId), admin, employee.formatted("ACTIVO", branchId, ""))
                .andExpect(status().isOk());
        String session = bearer(token("inactiva1", "Inactiva123"));
        mvc.perform(get("/products").header(HttpHeaders.AUTHORIZATION, session)).andExpect(status().isOk());

        // Al pasarlo a INACTIVO no puede entrar, y la sesion que ya tenia deja de servir.
        send(put("/employees/" + employeeId), admin, employee.formatted("INACTIVO", branchId, ""))
                .andExpect(status().isOk());
        login("inactiva1", "Inactiva123").andExpect(status().isUnauthorized());
        mvc.perform(get("/products").header(HttpHeaders.AUTHORIZATION, session))
                .andExpect(status().isUnauthorized());
    }

    private ResultActions login(String username, String password) throws Exception {
        return mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"));
    }

    @Test
    void productCrudAndBarcodeLookup() throws Exception {
        String admin = adminAuth();
        long categoryId = createCategory(admin, "Lacteos");
        long productId = id(send(post("/products"), admin, product("Leche entera 1L", "7861234500011", categoryId))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.retailPriceWithTax").value(1.15))
                .andExpect(jsonPath("$.categoryName").value("Lacteos")), "productId");

        send(post("/products"), admin, product("Otra leche", "7861234500011", categoryId))
                .andExpect(status().isConflict());
        mvc.perform(get("/products/barcode/7861234500011").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productId").value(productId));
        mvc.perform(get("/products").param("q", "leche").param("categoryId", String.valueOf(categoryId))
                .header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));

        mvc.perform(delete("/products/" + productId).header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isNoContent());
        mvc.perform(get("/products/barcode/7861234500011").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isNotFound());
        mvc.perform(get("/products").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void stockMovementsAndLowStockAlerts() throws Exception {
        String admin = adminAuth();
        long branchId = createBranch(admin, "Sucursal Inventario");
        long categoryId = createCategory(admin, "Abarrotes");
        long productId = id(send(post("/products"), admin, product("Arroz 1kg", null, categoryId))
                .andExpect(status().isCreated()), "productId");

        // Sin movimientos aparece con stock 0 y en alerta (minimo 5).
        mvc.perform(get("/stock").param("branchId", String.valueOf(branchId)).param("lowOnly", "true")
                .header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].stock").value(0))
                .andExpect(jsonPath("$.content[0].low").value(true));

        send(post("/inventory-movements"), admin, movement(branchId, productId, "ENTRADA", 10))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.stockAfter").value(10))
                .andExpect(jsonPath("$.username").value("admin"));
        send(post("/inventory-movements"), admin, movement(branchId, productId, "SALIDA", 3))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.stockAfter").value(7));
        send(post("/inventory-movements"), admin, movement(branchId, productId, "SALIDA", 8))
                .andExpect(status().isUnprocessableEntity());

        mvc.perform(get("/stock").param("branchId", String.valueOf(branchId))
                .header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(jsonPath("$.content[0].stock").value(7))
                .andExpect(jsonPath("$.content[0].low").value(false));
        mvc.perform(get("/stock").param("branchId", String.valueOf(branchId)).param("lowOnly", "true")
                .header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(get("/inventory-movements").param("branchId", String.valueOf(branchId))
                .header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].type").value("SALIDA"));

        // Un vendedor puede consultar stock pero no moverlo.
        send(post("/employees"), admin, """
                {"person":{"identification":"0107777777","firstName":"Lucia","lastName":"Mora"},
                 "hireDate":"2026-12-01","status":"ACTIVO",
                 "username":"vendedor2","password":"Vendedor123","roles":["VENDEDOR"]}
                """).andExpect(status().isCreated());
        String seller = bearer(token("vendedor2", "Vendedor123"));
        send(post("/inventory-movements"), seller, movement(branchId, productId, "ENTRADA", 1))
                .andExpect(status().isForbidden());
        mvc.perform(get("/stock").param("branchId", String.valueOf(branchId))
                .header(HttpHeaders.AUTHORIZATION, seller))
                .andExpect(status().isOk());
    }

    // ---- helpers ----

    private static String product(String name, String barcode, long categoryId) {
        return """
                {"name":"%s","barcode":%s,"purchasePrice":0.70,"retailPrice":1.00,"taxRate":15,
                 "minimumStock":5,"categoryId":%d}
                """.formatted(name, barcode == null ? "null" : "\"" + barcode + "\"", categoryId);
    }

    private static String movement(long branchId, long productId, String type, int quantity) {
        return """
                {"branchId":%d,"productId":%d,"type":"%s","quantity":%d,"reason":"Prueba"}
                """.formatted(branchId, productId, type, quantity);
    }

    private long createBranch(String auth, String name) throws Exception {
        return id(send(post("/branches"), auth, "{\"name\":\"" + name + "\",\"address\":\"Centro\"}")
                .andExpect(status().isCreated()), "branchId");
    }

    private long createCategory(String auth, String name) throws Exception {
        return id(send(post("/categories"), auth, "{\"name\":\"" + name + "\"}")
                .andExpect(status().isCreated()), "categoryId");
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
