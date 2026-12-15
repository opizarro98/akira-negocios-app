package ec.akira.akira_negocios.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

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
import ec.akira.akira_negocios.repository.ClientDebtRepo;
import ec.akira.akira_negocios.repository.InventoryMovementRepo;
import ec.akira.akira_negocios.repository.ProductRepo;
import ec.akira.akira_negocios.repository.SaleRepo;

/** Venta como una sola transaccion: stock, pagos, credito y permisos. */
@AutoConfigureMockMvc
class SaleIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private SaleRepo saleRepo;
    @Autowired
    private ClientDebtRepo clientDebtRepo;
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
        clientDebtRepo.deleteAll();
        saleRepo.deleteAll();
        movementRepo.deleteAll();
        branchProductRepo.deleteAll();
        productRepo.deleteAll();
        categoryRepo.deleteAll();
    }

    @Test
    void saleFlow() throws Exception {
        String admin = adminAuth();
        send(put("/company"), admin, """
                {"name":"Akira Market","ruc":"0190000000001","address":"Cuenca","ivaRate":15}
                """).andExpect(status().isOk());
        long branchId = id(send(post("/branches"), admin, "{\"name\":\"Sucursal Venta\",\"address\":\"Centro\"}")
                .andExpect(status().isCreated()), "branchId");
        long otherBranch = id(send(post("/branches"), admin, "{\"name\":\"Sucursal Otra\",\"address\":\"Norte\"}")
                .andExpect(status().isCreated()), "branchId");
        long categoryId = id(send(post("/categories"), admin, "{\"name\":\"Varios venta\"}")
                .andExpect(status().isCreated()), "categoryId");
        long milk = product(admin, "Leche venta", "1.00", "15", categoryId);
        long rice = product(admin, "Arroz venta", "2.50", "0", categoryId);
        stockIn(admin, branchId, milk, 10);
        stockIn(admin, branchId, rice, 5);

        // Contado en efectivo; el mismo producto en dos lineas se junta.
        long saleId = id(sell(admin, """
                {"branchId":%d,"lines":[{"productId":%d,"quantity":3},{"productId":%d,"quantity":2},
                 {"productId":%d,"quantity":1}],
                 "payments":[{"method":"EFECTIVO","amount":9.60}],"cashReceived":20}
                """.formatted(branchId, milk, rice, milk))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PAID"))
                .andExpect(jsonPath("$.lines.length()").value(2))
                .andExpect(jsonPath("$.subtotalTaxed").value(4.00))
                .andExpect(jsonPath("$.subtotalZero").value(5.00))
                .andExpect(jsonPath("$.taxTotal").value(0.60))
                .andExpect(jsonPath("$.total").value(9.60))
                .andExpect(jsonPath("$.change").value(10.40))
                .andExpect(jsonPath("$.clientIdentification").value("9999999999999"))
                .andExpect(jsonPath("$.username").value("admin")), "saleId");
        assertStock(admin, branchId, "Leche venta", 6);
        assertStock(admin, branchId, "Arroz venta", 3);
        mvc.perform(get("/inventory-movements").param("branchId", String.valueOf(branchId))
                .param("productId", String.valueOf(milk)).header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(jsonPath("$.content[0].reason").value("Venta #" + saleId))
                .andExpect(jsonPath("$.content[0].type").value("SALIDA"));

        // Pago mixto.
        sell(admin, """
                {"branchId":%d,"lines":[{"productId":%d,"quantity":1}],
                 "payments":[{"method":"TARJETA","amount":0.15},{"method":"EFECTIVO","amount":1.00}]}
                """.formatted(branchId, milk)).andExpect(status().isCreated());
        assertStock(admin, branchId, "Leche venta", 5);

        // Sin stock suficiente: no se guarda nada, ni siquiera las otras lineas.
        long before = saleRepo.count();
        sell(admin, """
                {"branchId":%d,"lines":[{"productId":%d,"quantity":1},{"productId":%d,"quantity":10}],
                 "payments":[{"method":"EFECTIVO","amount":26.15}]}
                """.formatted(branchId, milk, rice))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("Stock insuficiente: hay 3 unidades de Arroz venta en Sucursal Venta"));
        assertThat(saleRepo.count()).isEqualTo(before);
        assertStock(admin, branchId, "Leche venta", 5);

        // Pagos incompletos o de mas.
        sell(admin, """
                {"branchId":%d,"lines":[{"productId":%d,"quantity":1}],"payments":[{"method":"EFECTIVO","amount":1.00}]}
                """.formatted(branchId, milk))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(startsWith("Faltan $0.15 por cobrar")));
        sell(admin, """
                {"branchId":%d,"lines":[{"productId":%d,"quantity":1}],"payments":[{"method":"EFECTIVO","amount":5}]}
                """.formatted(branchId, milk)).andExpect(status().isUnprocessableEntity());

        // Credito: no a consumidor final; con cupo del cliente.
        sell(admin, """
                {"branchId":%d,"lines":[{"productId":%d,"quantity":1}],"credit":true}
                """.formatted(branchId, milk)).andExpect(status().isUnprocessableEntity());
        long clientId = id(send(post("/clients"), admin, """
                {"person":{"identification":"0104444444","firstName":"Jose","lastName":"Rios"},"creditLimit":5}
                """).andExpect(status().isCreated()), "clientId");
        long creditSale = id(sell(admin, """
                {"branchId":%d,"clientId":%d,"lines":[{"productId":%d,"quantity":2}],
                 "payments":[{"method":"EFECTIVO","amount":0.30}],"credit":true,"creditDays":15}
                """.formatted(branchId, clientId, milk))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CREDIT"))
                .andExpect(jsonPath("$.creditAmount").value(2.00))
                .andExpect(jsonPath("$.dueDate").value(LocalDate.now().plusDays(15).toString())), "saleId");
        sell(admin, """
                {"branchId":%d,"clientId":%d,"lines":[{"productId":%d,"quantity":3}],"credit":true}
                """.formatted(branchId, clientId, milk))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("El credito supera el cupo del cliente: disponible $3.00"));
        mvc.perform(get("/sales/" + creditSale).header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clientName").value("Jose Rios"))
                .andExpect(jsonPath("$.creditAmount").value(2.00));

        mvc.perform(get("/sales").param("branchId", String.valueOf(branchId)).header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.content[0].saleId").value(creditSale));

        // Un vendedor solo vende en su sucursal; el bodeguero no vende.
        send(post("/employees"), admin, """
                {"person":{"identification":"0103333333","firstName":"Eva","lastName":"Sanz"},
                 "hireDate":"2026-12-01","status":"ACTIVO","branchId":%d,
                 "username":"cajero1","password":"Cajero1234","roles":["VENDEDOR"]}
                """.formatted(branchId)).andExpect(status().isCreated());
        String seller = bearer(token("cajero1", "Cajero1234"));
        sell(seller, """
                {"branchId":%d,"lines":[{"productId":%d,"quantity":1}],"payments":[{"method":"QR","amount":1.15}]}
                """.formatted(branchId, milk)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("cajero1"));
        sell(seller, """
                {"branchId":%d,"lines":[{"productId":%d,"quantity":1}],"payments":[{"method":"QR","amount":1.15}]}
                """.formatted(otherBranch, milk))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("Solo puede vender en su sucursal (Sucursal Venta)"));
        send(post("/employees"), admin, """
                {"person":{"identification":"0102222222","firstName":"Luis","lastName":"Bravo"},
                 "hireDate":"2026-12-01","status":"ACTIVO","branchId":%d,
                 "username":"bodega9","password":"Bodega1234","roles":["BODEGUERO"]}
                """.formatted(branchId)).andExpect(status().isCreated());
        sell(bearer(token("bodega9", "Bodega1234")), """
                {"branchId":%d,"lines":[{"productId":%d,"quantity":1}],"payments":[{"method":"QR","amount":1.15}]}
                """.formatted(branchId, milk)).andExpect(status().isForbidden());
    }

    // ---- helpers ----

    private ResultActions sell(String auth, String body) throws Exception {
        return send(post("/sales"), auth, body);
    }

    private long product(String auth, String name, String price, String tax, long categoryId) throws Exception {
        return id(send(post("/products"), auth, """
                {"name":"%s","retailPrice":%s,"taxRate":%s,"minimumStock":0,"categoryId":%d}
                """.formatted(name, price, tax, categoryId)).andExpect(status().isCreated()), "productId");
    }

    private void stockIn(String auth, long branchId, long productId, int quantity) throws Exception {
        send(post("/inventory-movements"), auth, """
                {"branchId":%d,"productId":%d,"type":"ENTRADA","quantity":%d,"reason":"Stock inicial"}
                """.formatted(branchId, productId, quantity)).andExpect(status().isCreated());
    }

    private void assertStock(String auth, long branchId, String name, int expected) throws Exception {
        mvc.perform(get("/stock").param("branchId", String.valueOf(branchId)).param("q", name)
                .header(HttpHeaders.AUTHORIZATION, auth))
                .andExpect(jsonPath("$.content[0].stock").value(expected));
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
