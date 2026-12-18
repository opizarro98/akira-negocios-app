package ec.akira.akira_negocios.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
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
import ec.akira.akira_negocios.repository.CashMovementRepo;
import ec.akira.akira_negocios.repository.CashSessionRepo;
import ec.akira.akira_negocios.repository.CategoryRepo;
import ec.akira.akira_negocios.repository.InventoryMovementRepo;
import ec.akira.akira_negocios.repository.ProductRepo;
import ec.akira.akira_negocios.repository.PurchaseRepo;
import ec.akira.akira_negocios.repository.SupplierPaymentRepo;

/** Compras a proveedor: stock, ultimo costo, pago desde la caja, credito y pagos. */
@AutoConfigureMockMvc
class PurchaseIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private PurchaseRepo purchaseRepo;
    @Autowired
    private SupplierPaymentRepo supplierPaymentRepo;
    @Autowired
    private CashMovementRepo cashMovementRepo;
    @Autowired
    private CashSessionRepo cashSessionRepo;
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
        supplierPaymentRepo.deleteAll();
        purchaseRepo.deleteAll();
        cashMovementRepo.deleteAll();
        cashSessionRepo.deleteAll();
        movementRepo.deleteAll();
        branchProductRepo.deleteAll();
        productRepo.deleteAll();
        categoryRepo.deleteAll();
    }

    @Test
    void purchaseFlow() throws Exception {
        String admin = adminAuth();
        send(put("/company"), admin, """
                {"name":"Akira Market","ruc":"0190000000001","address":"Cuenca","ivaRate":15}
                """).andExpect(status().isOk());
        long branchId = id(send(post("/branches"), admin, "{\"name\":\"Sucursal Compras\",\"address\":\"Sur\"}")
                .andExpect(status().isCreated()), "branchId");
        long otherBranch = id(send(post("/branches"), admin, "{\"name\":\"Sucursal Compras 2\",\"address\":\"Este\"}")
                .andExpect(status().isCreated()), "branchId");
        long categoryId = id(send(post("/categories"), admin, "{\"name\":\"Varios compras\"}")
                .andExpect(status().isCreated()), "categoryId");
        long milk = id(send(post("/products"), admin, """
                {"name":"Leche compras","retailPrice":1.00,"taxRate":15,"minimumStock":0,"categoryId":%d}
                """.formatted(categoryId)).andExpect(status().isCreated()), "productId");
        long rice = id(send(post("/products"), admin, """
                {"name":"Arroz compras","retailPrice":2.00,"taxRate":0,"minimumStock":0,"categoryId":%d}
                """.formatted(categoryId)).andExpect(status().isCreated()), "productId");
        long supplierId = id(send(post("/suppliers"), admin, """
                {"person":{"identification":"0108181818001","firstName":"Pedro","lastName":"Lacteos"},
                 "companyName":"Lacteos Compras","creditDays":15}
                """).andExpect(status().isCreated()), "supplierId");
        String today = LocalDate.now().toString();

        // Contado desde la caja sin caja abierta: no se guarda nada.
        String cashPurchase = """
                {"supplierId":%d,"branchId":%d,"invoiceNumber":"001-001-000000001","invoiceDate":"%s",
                 "lines":[{"productId":%d,"quantity":10,"unitCost":0.70},{"productId":%d,"quantity":4,"unitCost":1.50}],
                 "payment":{"method":"EFECTIVO","fromCash":true}}
                """.formatted(supplierId, branchId, today, milk, rice);
        send(post("/purchases"), admin, cashPurchase)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("Abra su caja para pagar $14.05 en efectivo"));
        assertThat(purchaseRepo.count()).isZero();
        assertThat(productRepo.findById(milk).orElseThrow().getPurchasePrice()).isNull();

        // Con la caja abierta: entra el stock, el costo y el retiro de la caja.
        long cashId = id(send(post("/cash-sessions"), admin, """
                {"branchId":%d,"openingAmount":50}
                """.formatted(branchId)).andExpect(status().isCreated()), "cashSessionId");
        long first = id(send(post("/purchases"), admin, cashPurchase)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PAGADA"))
                .andExpect(jsonPath("$.subtotal").value(13.00))
                .andExpect(jsonPath("$.taxTotal").value(1.05))
                .andExpect(jsonPath("$.total").value(14.05))
                .andExpect(jsonPath("$.pendingAmount").value(0))
                .andExpect(jsonPath("$.itemCount").value(2))
                .andExpect(jsonPath("$.lines[0].margin").value(30.0))
                .andExpect(jsonPath("$.lines[1].margin").value(25.0))
                .andExpect(jsonPath("$.payments[0].cashSessionId").value(cashId))
                .andExpect(jsonPath("$.payments[0].method").value("EFECTIVO")), "purchaseId");
        assertStock(admin, branchId, "Leche compras", 10);
        assertStock(admin, branchId, "Arroz compras", 4);
        var milkProduct = productRepo.findWithRelationsByProductId(milk).orElseThrow();
        assertThat(milkProduct.getPurchasePrice()).isEqualByComparingTo("0.70");
        assertThat(milkProduct.getSupplier().getSupplierId()).isEqualTo(supplierId);
        mvc.perform(get("/inventory-movements").param("branchId", String.valueOf(branchId))
                .param("productId", String.valueOf(milk)).header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(jsonPath("$.content[0].reason").value("Compra #" + first + " - Factura 001-001-000000001"))
                .andExpect(jsonPath("$.content[0].type").value("ENTRADA"));
        mvc.perform(get("/cash-sessions/" + cashId).header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(jsonPath("$.cashWithdrawals").value(14.05))
                .andExpect(jsonPath("$.expectedCash").value(35.95));

        // La misma factura del mismo proveedor no se registra dos veces.
        send(post("/purchases"), admin, cashPurchase).andExpect(status().isConflict());
        // Al contado hay que decir como se pago; con tarjeta no sale de la caja.
        send(post("/purchases"), admin, """
                {"supplierId":%d,"branchId":%d,"invoiceDate":"%s","lines":[{"productId":%d,"quantity":1,"unitCost":1}]}
                """.formatted(supplierId, branchId, today, milk)).andExpect(status().isUnprocessableEntity());
        send(post("/purchases"), admin, """
                {"supplierId":%d,"branchId":%d,"invoiceDate":"%s","lines":[{"productId":%d,"quantity":1,"unitCost":1}],
                 "payment":{"method":"TARJETA","fromCash":true}}
                """.formatted(supplierId, branchId, today, milk))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("Solo un pago en efectivo puede salir de la caja"));
        send(post("/purchases"), admin, """
                {"supplierId":%d,"branchId":%d,"invoiceDate":"%s","lines":[{"productId":%d,"quantity":1,"unitCost":1}],
                 "payment":{"method":"EFECTIVO"}}
                """.formatted(supplierId, branchId, LocalDate.now().plusDays(1), milk))
                .andExpect(status().isBadRequest());
        assertStock(admin, branchId, "Leche compras", 10);

        // El bodeguero registra una compra a credito en su sucursal; el vencimiento sale del proveedor.
        send(post("/employees"), admin, """
                {"person":{"identification":"0108282828","firstName":"Ana","lastName":"Compras"},
                 "hireDate":"2026-12-01","status":"ACTIVO","branchId":%d,
                 "username":"bodegacompras","password":"Bodega1234","roles":["BODEGUERO"]}
                """.formatted(branchId)).andExpect(status().isCreated());
        String keeper = bearer(token("bodegacompras", "Bodega1234"));
        String creditPurchase = """
                {"supplierId":%d,"branchId":%d,"invoiceNumber":"001-001-000000002","invoiceDate":"%s",
                 "lines":[{"productId":%d,"quantity":20,"unitCost":0.80}],"credit":true}
                """;
        send(post("/purchases"), keeper, creditPurchase.formatted(supplierId, otherBranch, today, milk))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("Solo puede registrar compras en su sucursal (Sucursal Compras)"));
        long credit = id(send(post("/purchases"), keeper, creditPurchase.formatted(supplierId, branchId, today, milk))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDIENTE"))
                .andExpect(jsonPath("$.total").value(18.40))
                .andExpect(jsonPath("$.pendingAmount").value(18.40))
                .andExpect(jsonPath("$.dueDate").value(LocalDate.now().plusDays(15).toString()))
                .andExpect(jsonPath("$.overdue").value(false))
                .andExpect(jsonPath("$.username").value("bodegacompras"))
                .andExpect(jsonPath("$.lines[0].previousCost").value(0.70))
                .andExpect(jsonPath("$.payments.length()").value(0)), "purchaseId");
        assertStock(admin, branchId, "Leche compras", 30);
        assertThat(productRepo.findById(milk).orElseThrow().getPurchasePrice()).isEqualByComparingTo("0.80");

        // Una compra vencida, para el resumen de cuentas por pagar.
        send(post("/purchases"), admin, """
                {"supplierId":%d,"branchId":%d,"invoiceDate":"%s","dueDate":"%s",
                 "lines":[{"productId":%d,"quantity":1,"unitCost":5}],"credit":true}
                """.formatted(supplierId, branchId, LocalDate.now().minusDays(40), LocalDate.now().minusDays(10), rice))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.overdue").value(true));
        mvc.perform(get("/purchases/payable").header(HttpHeaders.AUTHORIZATION, keeper))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(2))
                .andExpect(jsonPath("$.amount").value(23.40))
                .andExpect(jsonPath("$.overdueCount").value(1))
                .andExpect(jsonPath("$.overdueAmount").value(5.00));
        // Por pagar: la vencida primero.
        mvc.perform(get("/purchases").param("onlyPending", "true").header(HttpHeaders.AUTHORIZATION, keeper))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].overdue").value(true))
                .andExpect(jsonPath("$.content[1].purchaseId").value(credit))
                .andExpect(jsonPath("$.content[1].lines").doesNotExist());
        mvc.perform(get("/purchases").param("q", "000000001").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].purchaseId").value(first));

        // Pagos: solo el administrador, sin pasar del saldo.
        send(post("/purchases/" + credit + "/payments"), keeper, "{\"amount\":5,\"method\":\"EFECTIVO\"}")
                .andExpect(status().isForbidden());
        send(post("/purchases/" + credit + "/payments"), admin, "{\"amount\":20,\"method\":\"EFECTIVO\"}")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("El pago supera el saldo pendiente ($18.40)"));
        send(post("/purchases/" + credit + "/payments"), admin, "{\"amount\":10,\"method\":\"TRANSFERENCIA\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDIENTE"))
                .andExpect(jsonPath("$.paidAmount").value(10.00))
                .andExpect(jsonPath("$.pendingAmount").value(8.40));
        send(post("/purchases/" + credit + "/payments"), admin,
                "{\"amount\":8.40,\"method\":\"EFECTIVO\",\"fromCash\":true,\"notes\":\"Saldo\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PAGADA"))
                .andExpect(jsonPath("$.pendingAmount").value(0))
                .andExpect(jsonPath("$.payments.length()").value(2))
                .andExpect(jsonPath("$.payments[1].notes").value("Saldo"));
        send(post("/purchases/" + credit + "/payments"), admin, "{\"amount\":1,\"method\":\"EFECTIVO\"}")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("La compra ya esta pagada"));
        mvc.perform(get("/cash-sessions/" + cashId).header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(jsonPath("$.cashWithdrawals").value(22.45));

        // El vendedor no ve compras.
        send(post("/employees"), admin, """
                {"person":{"identification":"0108383838","firstName":"Jose","lastName":"Vende"},
                 "hireDate":"2026-12-01","status":"ACTIVO","branchId":%d,
                 "username":"vendecompras","password":"Vende12345","roles":["VENDEDOR"]}
                """.formatted(branchId)).andExpect(status().isCreated());
        mvc.perform(get("/purchases").header(HttpHeaders.AUTHORIZATION, bearer(token("vendecompras", "Vende12345"))))
                .andExpect(status().isForbidden());
        assertThat(supplierPaymentRepo.count()).isEqualTo(3);
        assertThat(purchaseRepo.findById(first).orElseThrow().getPendingAmount()).isEqualByComparingTo(BigDecimal.ZERO);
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
