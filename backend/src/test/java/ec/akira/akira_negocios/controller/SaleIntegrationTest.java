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
import ec.akira.akira_negocios.repository.BankAccountRepo;
import ec.akira.akira_negocios.repository.BranchProductRepo;
import ec.akira.akira_negocios.repository.ClientPaymentRepo;
import ec.akira.akira_negocios.repository.CashMovementRepo;
import ec.akira.akira_negocios.repository.CashSessionRepo;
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
    @Autowired
    private CashMovementRepo cashMovementRepo;
    @Autowired
    private CashSessionRepo cashSessionRepo;
    @Autowired
    private ClientPaymentRepo clientPaymentRepo;
    @Autowired
    private BankAccountRepo bankAccountRepo;

    @AfterEach
    void clean() {
        clientPaymentRepo.deleteAll();
        clientDebtRepo.deleteAll();
        saleRepo.deleteAll();
        cashMovementRepo.deleteAll();
        cashSessionRepo.deleteAll();
        bankAccountRepo.deleteAll();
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

        // Sin caja abierta no se vende.
        sell(admin, """
                {"branchId":%d,"lines":[{"productId":%d,"quantity":1}],"payments":[{"method":"EFECTIVO","amount":1.15}]}
                """.formatted(branchId, milk))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("Abra su caja antes de vender"));
        openCash(admin, branchId, "0");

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
        openCash(seller, branchId, "20");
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

    @Test
    void cashSessionFlow() throws Exception {
        String admin = adminAuth();
        send(put("/company"), admin, """
                {"name":"Akira Market","ruc":"0190000000001","address":"Cuenca","ivaRate":15}
                """).andExpect(status().isOk());
        long branchA = id(send(post("/branches"), admin, "{\"name\":\"Sucursal Caja A\",\"address\":\"Centro\"}")
                .andExpect(status().isCreated()), "branchId");
        long branchB = id(send(post("/branches"), admin, "{\"name\":\"Sucursal Caja B\",\"address\":\"Sur\"}")
                .andExpect(status().isCreated()), "branchId");
        long categoryId = id(send(post("/categories"), admin, "{\"name\":\"Varios caja\"}")
                .andExpect(status().isCreated()), "categoryId");
        long bread = product(admin, "Pan caja", "1.00", "0", categoryId);
        stockIn(admin, branchA, bread, 50);
        stockIn(admin, branchB, bread, 50);

        // Apertura.
        mvc.perform(get("/cash-sessions/current").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isNoContent());
        send(post("/cash-sessions"), admin, "{\"branchId\":%d,\"openingAmount\":-1}".formatted(branchA))
                .andExpect(status().isBadRequest());
        long cashId = id(openCash(admin, branchA, "50")
                .andExpect(jsonPath("$.status").value("ABIERTA"))
                .andExpect(jsonPath("$.branchName").value("Sucursal Caja A"))
                .andExpect(jsonPath("$.expectedCash").value(50.00)), "cashSessionId");
        send(post("/cash-sessions"), admin, "{\"branchId\":%d,\"openingAmount\":0}".formatted(branchB))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(startsWith("Ya tiene una caja abierta en Sucursal Caja A")));

        // Ventas: efectivo con cambio, tarjeta y credito con abono en efectivo.
        sell(admin, """
                {"branchId":%d,"lines":[{"productId":%d,"quantity":3}],
                 "payments":[{"method":"EFECTIVO","amount":3.00}],"cashReceived":5}
                """.formatted(branchA, bread)).andExpect(status().isCreated());
        sell(admin, """
                {"branchId":%d,"lines":[{"productId":%d,"quantity":2}],"payments":[{"method":"TARJETA","amount":2.00}]}
                """.formatted(branchA, bread)).andExpect(status().isCreated());
        long clientId = id(send(post("/clients"), admin, """
                {"person":{"identification":"0107171717","firstName":"Ana","lastName":"Caja"},"creditLimit":10}
                """).andExpect(status().isCreated()), "clientId");
        sell(admin, """
                {"branchId":%d,"clientId":%d,"lines":[{"productId":%d,"quantity":4}],
                 "payments":[{"method":"EFECTIVO","amount":1.00}],"credit":true}
                """.formatted(branchA, clientId, bread)).andExpect(status().isCreated());
        // La caja esta en A: no se vende en B aunque el administrador pueda vender en cualquiera.
        sell(admin, """
                {"branchId":%d,"lines":[{"productId":%d,"quantity":1}],"payments":[{"method":"EFECTIVO","amount":1}]}
                """.formatted(branchB, bread))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(startsWith("Su caja esta abierta en Sucursal Caja A")));

        // Ingresos y retiros; no se retira mas de lo que hay.
        send(post("/cash-sessions/" + cashId + "/movements"), admin, """
                {"type":"INGRESO","amount":10,"reason":"Monedas para cambio"}
                """).andExpect(status().isCreated());
        send(post("/cash-sessions/" + cashId + "/movements"), admin, """
                {"type":"RETIRO","amount":20,"reason":"Pago a proveedor de pan"}
                """).andExpect(status().isCreated());
        send(post("/cash-sessions/" + cashId + "/movements"), admin, """
                {"type":"RETIRO","amount":1000,"reason":"Demasiado"}
                """).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("No hay suficiente efectivo en caja: disponible $44.00"));

        // Resumen: esperado = 50 + 4 (efectivo) + 10 - 20 = 44.
        mvc.perform(get("/cash-sessions/current").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cashSessionId").value(cashId))
                .andExpect(jsonPath("$.salesCount").value(3))
                .andExpect(jsonPath("$.salesTotal").value(9.00))
                .andExpect(jsonPath("$.cashSales").value(4.00))
                .andExpect(jsonPath("$.cardSales").value(2.00))
                .andExpect(jsonPath("$.creditSales").value(3.00))
                .andExpect(jsonPath("$.cashIncome").value(10.00))
                .andExpect(jsonPath("$.cashWithdrawals").value(20.00))
                .andExpect(jsonPath("$.expectedCash").value(44.00))
                .andExpect(jsonPath("$.movements.length()").value(2))
                .andExpect(jsonPath("$.movements[1].reason").value("Pago a proveedor de pan"));

        // Un vendedor no ve ni cierra la caja de otro, y solo abre caja en su sucursal.
        send(post("/employees"), admin, """
                {"person":{"identification":"0107272727","firstName":"Rita","lastName":"Mena"},
                 "hireDate":"2026-12-01","status":"ACTIVO","branchId":%d,
                 "username":"cajero5","password":"Cajero1234","roles":["VENDEDOR"]}
                """.formatted(branchA)).andExpect(status().isCreated());
        String seller = bearer(token("cajero5", "Cajero1234"));
        mvc.perform(get("/cash-sessions/" + cashId).header(HttpHeaders.AUTHORIZATION, seller))
                .andExpect(status().isForbidden());
        send(post("/cash-sessions/" + cashId + "/close"), seller, "{\"countedCash\":44}")
                .andExpect(status().isForbidden());
        send(post("/cash-sessions"), seller, "{\"branchId\":%d,\"openingAmount\":0}".formatted(branchB))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("Solo puede abrir caja en su sucursal (Sucursal Caja A)"));

        // Cierre con faltante de 0.50.
        send(post("/cash-sessions/" + cashId + "/close"), admin, """
                {"countedCash":43.50,"notes":"Faltan 50 centavos"}
                """).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CERRADA"))
                .andExpect(jsonPath("$.expectedCash").value(44.00))
                .andExpect(jsonPath("$.countedCash").value(43.50))
                .andExpect(jsonPath("$.difference").value(-0.50))
                .andExpect(jsonPath("$.closedBy").value("admin"));
        send(post("/cash-sessions/" + cashId + "/close"), admin, "{\"countedCash\":44}")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("La caja ya esta cerrada"));
        sell(admin, """
                {"branchId":%d,"lines":[{"productId":%d,"quantity":1}],"payments":[{"method":"EFECTIVO","amount":1}]}
                """.formatted(branchA, bread))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("Abra su caja antes de vender"));

        // Historial: el administrador ve todas; el vendedor solo las suyas.
        mvc.perform(get("/cash-sessions").param("branchId", String.valueOf(branchA))
                .header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].difference").value(-0.50));
        mvc.perform(get("/cash-sessions").header(HttpHeaders.AUTHORIZATION, seller))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));

        // Se puede abrir una caja nueva despues del cierre.
        openCash(admin, branchB, "0");
    }

    @Test
    void voidSalesDebtPaymentsAndBankAccounts() throws Exception {
        String admin = adminAuth();
        send(put("/company"), admin, """
                {"name":"Akira Market","ruc":"0190000000001","address":"Cuenca","ivaRate":15}
                """).andExpect(status().isOk());
        long branchId = id(send(post("/branches"), admin, "{\"name\":\"Sucursal Anula\",\"address\":\"Centro\"}")
                .andExpect(status().isCreated()), "branchId");
        long categoryId = id(send(post("/categories"), admin, "{\"name\":\"Varios anula\"}")
                .andExpect(status().isCreated()), "categoryId");
        long bread = product(admin, "Pan anula", "1.00", "0", categoryId);
        stockIn(admin, branchId, bread, 50);

        // Cuentas bancarias de la empresa: el administrador las registra, el vendedor las ve.
        long bankId = objectMapper.readTree(mvc.perform(get("/banks").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get(0).get("bankId").asLong();
        String account = "{\"bankId\":%d,\"type\":\"AHORROS\",\"accountNumber\":\"2201234567\",\"holderName\":\"Akira\"}"
                .formatted(bankId);
        long accountId = id(send(post("/bank-accounts"), admin, account).andExpect(status().isCreated())
                .andExpect(jsonPath("$.label").value(org.hamcrest.Matchers.endsWith("Ahorros 2201234567"))),
                "bankAccountId");
        send(post("/bank-accounts"), admin, account).andExpect(status().isConflict());
        send(post("/employees"), admin, """
                {"person":{"identification":"0107575757","firstName":"Ines","lastName":"Lara"},
                 "hireDate":"2026-12-01","status":"ACTIVO","branchId":%d,
                 "username":"cajero7","password":"Cajero1234","roles":["VENDEDOR"]}
                """.formatted(branchId)).andExpect(status().isCreated());
        String seller = bearer(token("cajero7", "Cajero1234"));
        mvc.perform(get("/bank-accounts").header(HttpHeaders.AUTHORIZATION, seller))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        send(post("/bank-accounts"), seller, account).andExpect(status().isForbidden());

        // Ventas del administrador: efectivo, transferencia a la cuenta y credito con abono inicial.
        openCash(admin, branchId, "10");
        long cashSale = id(sell(admin, """
                {"branchId":%d,"lines":[{"productId":%d,"quantity":3}],"payments":[{"method":"EFECTIVO","amount":3}]}
                """.formatted(branchId, bread)).andExpect(status().isCreated()), "saleId");
        long transferSale = id(sell(admin, """
                {"branchId":%d,"lines":[{"productId":%d,"quantity":2}],
                 "payments":[{"method":"TRANSFERENCIA","amount":2,"bankAccountId":%d}]}
                """.formatted(branchId, bread, accountId)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.payments[0].bankAccountLabel").value(org.hamcrest.Matchers.endsWith("2201234567"))),
                "saleId");
        long clientId = id(send(post("/clients"), admin, """
                {"person":{"identification":"0107474747","firstName":"Olga","lastName":"Credito"},"creditLimit":20}
                """).andExpect(status().isCreated()), "clientId");
        long creditSale = id(sell(admin, """
                {"branchId":%d,"clientId":%d,"lines":[{"productId":%d,"quantity":5}],
                 "payments":[{"method":"EFECTIVO","amount":1}],"credit":true}
                """.formatted(branchId, clientId, bread)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.creditAmount").value(4.00)), "saleId");
        assertStock(admin, branchId, "Pan anula", 40);

        // Anular: el vendedor no anula ventas ajenas; hace falta motivo; el stock vuelve.
        openCash(seller, branchId, "0");
        send(post("/sales/" + cashSale + "/void"), seller, "{\"reason\":\"Error\"}")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("Solo puede anular sus propias ventas"));
        send(post("/sales/" + cashSale + "/void"), admin, "{\"reason\":\"\"}").andExpect(status().isBadRequest());
        send(post("/sales/" + cashSale + "/void"), admin, "{\"reason\":\"Cliente se arrepintio\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ANULADA"))
                .andExpect(jsonPath("$.voidedBy").value("admin"))
                .andExpect(jsonPath("$.voidReason").value("Cliente se arrepintio"));
        send(post("/sales/" + cashSale + "/void"), admin, "{\"reason\":\"Otra vez\"}")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("La venta ya esta anulada"));
        assertStock(admin, branchId, "Pan anula", 43);
        mvc.perform(get("/inventory-movements").param("branchId", String.valueOf(branchId))
                .param("productId", String.valueOf(bread)).header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(jsonPath("$.content[0].reason").value("Entrada por anulacion de venta #" + cashSale));
        // La venta anulada con la caja abierta deja de contar: esperado = 10 + 1 (credito) = 11.
        mvc.perform(get("/cash-sessions/current").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(jsonPath("$.salesCount").value(2))
                .andExpect(jsonPath("$.voidedCount").value(1))
                .andExpect(jsonPath("$.cashSales").value(1.00))
                .andExpect(jsonPath("$.transferSales").value(2.00))
                .andExpect(jsonPath("$.expectedCash").value(11.00));

        // Abonos a la deuda del credito.
        long debtId = objectMapper.readTree(mvc.perform(get("/client-debts").param("q", "olga")
                .header(HttpHeaders.AUTHORIZATION, seller))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].pendingAmount").value(4.00))
                .andExpect(jsonPath("$.content[0].saleId").value(creditSale))
                .andReturn().getResponse().getContentAsString()).get("content").get(0).get("clientDebtId").asLong();
        send(post("/client-debts/" + debtId + "/payments"), admin, "{\"amount\":1.50,\"method\":\"EFECTIVO\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pendingAmount").value(2.50))
                .andExpect(jsonPath("$.paidAmount").value(1.50))
                .andExpect(jsonPath("$.payments.length()").value(1));
        send(post("/client-debts/" + debtId + "/payments"), admin, "{\"amount\":3,\"method\":\"EFECTIVO\"}")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("El abono supera el saldo pendiente ($2.50)"));
        send(post("/client-debts/" + debtId + "/payments"), admin, """
                {"amount":2.50,"method":"TRANSFERENCIA","bankAccountId":%d}
                """.formatted(accountId)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PAGADO"))
                .andExpect(jsonPath("$.payments[1].bankAccountLabel").value(org.hamcrest.Matchers.endsWith("2201234567")));
        send(post("/client-debts/" + debtId + "/payments"), admin, "{\"amount\":1,\"method\":\"EFECTIVO\"}")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("La deuda ya esta pagada"));
        mvc.perform(get("/client-debts").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(jsonPath("$.totalElements").value(0));
        // Una venta con abonos no se anula.
        send(post("/sales/" + creditSale + "/void"), admin, "{\"reason\":\"Error\"}")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("El cliente ya abono a la deuda de esta venta; no se puede anular"));

        // Credito sin abonos: al anular, la deuda queda anulada y libera el cupo.
        long creditToVoid = id(sell(admin, """
                {"branchId":%d,"clientId":%d,"lines":[{"productId":%d,"quantity":2}],"credit":true}
                """.formatted(branchId, clientId, bread)).andExpect(status().isCreated()), "saleId");
        send(post("/sales/" + creditToVoid + "/void"), admin, "{\"reason\":\"Error de cliente\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.creditAmount").value(2.00))
                .andExpect(jsonPath("$.creditPending").doesNotExist());
        mvc.perform(get("/client-debts").param("clientId", String.valueOf(clientId)).param("onlyPending", "false")
                .header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[?(@.status == 'ANULADA')]").exists());

        // Los abonos entran al arqueo: 10 + 1 (venta) + 1.50 (abono en efectivo) = 12.50.
        long adminCash = objectMapper.readTree(mvc.perform(get("/cash-sessions/current")
                .header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(jsonPath("$.debtPaymentsCash").value(1.50))
                .andExpect(jsonPath("$.debtPaymentsOther").value(2.50))
                .andExpect(jsonPath("$.expectedCash").value(12.50))
                .andReturn().getResponse().getContentAsString()).get("cashSessionId").asLong();
        send(post("/cash-sessions/" + adminCash + "/close"), admin, "{\"countedCash\":12.50}")
                .andExpect(jsonPath("$.difference").value(0.00));

        // Caja cerrada: el vendedor ya no anula; el administrador si. Sin efectivo, no devuelve nada.
        send(post("/sales/" + transferSale + "/void"), admin, "{\"reason\":\"Transferencia rechazada\"}")
                .andExpect(status().isOk());

        // Venta en efectivo de una caja cerrada: se devuelve desde la caja abierta de quien anula.
        openCash(admin, branchId, "5");
        long lateSale = id(sell(admin, """
                {"branchId":%d,"lines":[{"productId":%d,"quantity":2}],"payments":[{"method":"EFECTIVO","amount":2}]}
                """.formatted(branchId, bread)).andExpect(status().isCreated()), "saleId");
        long secondCash = objectMapper.readTree(mvc.perform(get("/cash-sessions/current")
                .header(HttpHeaders.AUTHORIZATION, admin)).andReturn().getResponse().getContentAsString())
                .get("cashSessionId").asLong();
        send(post("/cash-sessions/" + secondCash + "/close"), admin, "{\"countedCash\":7}").andExpect(status().isOk());
        send(post("/sales/" + lateSale + "/void"), admin, "{\"reason\":\"Devolucion\"}")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("Abra su caja para devolver $2.00 en efectivo"));
        long thirdCash = id(openCash(admin, branchId, "0"), "cashSessionId");
        send(post("/sales/" + lateSale + "/void"), admin, "{\"reason\":\"Devolucion\"}")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(
                        "No hay suficiente efectivo en su caja para devolver $2.00: disponible $0.00"));
        send(post("/cash-sessions/" + thirdCash + "/movements"), admin,
                "{\"type\":\"INGRESO\",\"amount\":5,\"reason\":\"Sencillo\"}").andExpect(status().isCreated());
        send(post("/sales/" + lateSale + "/void"), admin, "{\"reason\":\"Devolucion\"}").andExpect(status().isOk());
        mvc.perform(get("/cash-sessions/current").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(jsonPath("$.expectedCash").value(3.00))
                .andExpect(jsonPath("$.movements[1].reason").value("Devolucion por anulacion de venta #" + lateSale));
        // En la caja cerrada la venta sigue contando: ese efectivo ya se conto al cierre.
        mvc.perform(get("/cash-sessions/" + secondCash).header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(jsonPath("$.salesCount").value(1))
                .andExpect(jsonPath("$.expectedCash").value(7.00));

        // El vendedor anula su propia venta con su caja abierta.
        long ownSale = id(sell(seller, """
                {"branchId":%d,"lines":[{"productId":%d,"quantity":1}],"payments":[{"method":"QR","amount":1}]}
                """.formatted(branchId, bread)).andExpect(status().isCreated()), "saleId");
        send(post("/sales/" + ownSale + "/void"), seller, "{\"reason\":\"Producto equivocado\"}")
                .andExpect(status().isOk());
        assertStock(admin, branchId, "Pan anula", 50 - 5);
    }

    @Test
    void dashboards() throws Exception {
        String admin = adminAuth();
        send(put("/company"), admin, """
                {"name":"Akira Market","ruc":"0190000000001","address":"Cuenca","ivaRate":15}
                """).andExpect(status().isOk());
        long branchId = id(send(post("/branches"), admin, "{\"name\":\"Sucursal Tablero\",\"address\":\"Centro\"}")
                .andExpect(status().isCreated()), "branchId");
        long categoryId = id(send(post("/categories"), admin, "{\"name\":\"Varios tablero\"}")
                .andExpect(status().isCreated()), "categoryId");
        long milk = product(admin, "Leche tablero", "1.00", "15", categoryId);
        product(admin, "Azucar tablero", "2.00", "0", categoryId);
        stockIn(admin, branchId, milk, 10);
        openCash(admin, branchId, "0");

        sell(admin, """
                {"branchId":%d,"lines":[{"productId":%d,"quantity":2}],"payments":[{"method":"EFECTIVO","amount":2.30}]}
                """.formatted(branchId, milk)).andExpect(status().isCreated());
        long clientId = id(send(post("/clients"), admin, """
                {"person":{"identification":"0107676767","firstName":"Rosa","lastName":"Tablero"},"creditLimit":10}
                """).andExpect(status().isCreated()), "clientId");
        sell(admin, """
                {"branchId":%d,"clientId":%d,"lines":[{"productId":%d,"quantity":1}],"credit":true,"creditDays":15}
                """.formatted(branchId, clientId, milk)).andExpect(status().isCreated());
        long voided = id(sell(admin, """
                {"branchId":%d,"lines":[{"productId":%d,"quantity":4}],"payments":[{"method":"TARJETA","amount":4.60}]}
                """.formatted(branchId, milk)).andExpect(status().isCreated()), "saleId");
        send(post("/sales/" + voided + "/void"), admin, "{\"reason\":\"Prueba\"}").andExpect(status().isOk());

        // Administrador, filtrado por sucursal: la venta anulada no cuenta.
        mvc.perform(get("/dashboard/admin").param("branchId", String.valueOf(branchId))
                .header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.today.count").value(2))
                .andExpect(jsonPath("$.today.total").value(3.45))
                .andExpect(jsonPath("$.receivable.count").value(1))
                .andExpect(jsonPath("$.receivable.amount").value(1.15))
                .andExpect(jsonPath("$.receivable.overdueCount").value(0))
                .andExpect(jsonPath("$.last14Days.length()").value(14))
                .andExpect(jsonPath("$.last14Days[13].total").value(3.45))
                .andExpect(jsonPath("$.last14Days[13].credit").value(1.15))
                .andExpect(jsonPath("$.paymentMethods[0].label").value("EFECTIVO"))
                .andExpect(jsonPath("$.paymentMethods[1].label").value("CREDITO"))
                .andExpect(jsonPath("$.paymentMethods.length()").value(2))
                .andExpect(jsonPath("$.topProducts[0].name").value("Leche tablero"))
                .andExpect(jsonPath("$.topProducts[0].quantity").value(3))
                .andExpect(jsonPath("$.sellers[0].amount").value(3.45))
                .andExpect(jsonPath("$.recentSales[0].saleId").value(voided))
                .andExpect(jsonPath("$.recentSales[0].status").value("ANULADA"))
                .andExpect(jsonPath("$.recentSales[1].clientName").value("Rosa Tablero"))
                .andExpect(jsonPath("$.openCash.length()").value(1));

        // Vendedor: solo lo suyo.
        mvc.perform(get("/dashboard/seller").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.today.count").value(2))
                .andExpect(jsonPath("$.last7Days.length()").value(7))
                .andExpect(jsonPath("$.receivable.amount").value(1.15))
                .andExpect(jsonPath("$.todayPayments.length()").value(2));

        // Bodega: sin branchId usa la sucursal del empleado.
        send(post("/employees"), admin, """
                {"person":{"identification":"0107878787","firstName":"Luis","lastName":"Bodega"},
                 "hireDate":"2026-12-01","status":"ACTIVO","branchId":%d,
                 "username":"bodegatablero","password":"Bodega1234","roles":["BODEGUERO"]}
                """.formatted(branchId)).andExpect(status().isCreated());
        String keeper = bearer(token("bodegatablero", "Bodega1234"));
        mvc.perform(get("/dashboard/warehouse").header(HttpHeaders.AUTHORIZATION, keeper))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.branchId").value(branchId))
                .andExpect(jsonPath("$.branchName").value("Sucursal Tablero"))
                .andExpect(jsonPath("$.totalUnits").value(7))
                .andExpect(jsonPath("$.last14Days.length()").value(14))
                .andExpect(jsonPath("$.unitsInToday").value(14))
                .andExpect(jsonPath("$.unitsOutToday").value(7))
                .andExpect(jsonPath("$.recentMovements[0].type").value("ENTRADA"))
                .andExpect(jsonPath("$.lowStockItems[?(@.name == 'Azucar tablero')].stock").value(0))
                .andExpect(jsonPath("$.stockByCategory[?(@.label == 'Varios tablero')].amount").value(7));
        // Una tienda que no controla vencimientos no los ve en el tablero.
        mvc.perform(get("/dashboard/warehouse").header(HttpHeaders.AUTHORIZATION, keeper))
                .andExpect(jsonPath("$.trackExpiration").value(true));
        send(put("/company"), admin, """
                {"name":"Akira Market","ruc":"0190000000001","address":"Cuenca","ivaRate":15,"trackExpiration":false}
                """).andExpect(status().isOk()).andExpect(jsonPath("$.trackExpiration").value(false));
        mvc.perform(get("/dashboard/warehouse").header(HttpHeaders.AUTHORIZATION, keeper))
                .andExpect(jsonPath("$.trackExpiration").value(false))
                .andExpect(jsonPath("$.expiringSoon").value(0))
                .andExpect(jsonPath("$.expiring.length()").value(0));
        // Sin el campo se conserva el valor guardado.
        send(put("/company"), admin, """
                {"name":"Akira Market","ruc":"0190000000001","address":"Cuenca","ivaRate":15}
                """).andExpect(jsonPath("$.trackExpiration").value(false));
        send(put("/company"), admin, """
                {"name":"Akira Market","ruc":"0190000000001","address":"Cuenca","ivaRate":15,"trackExpiration":true}
                """).andExpect(jsonPath("$.trackExpiration").value(true));

        mvc.perform(get("/dashboard/admin").header(HttpHeaders.AUTHORIZATION, keeper))
                .andExpect(status().isForbidden());
        mvc.perform(get("/dashboard/seller").header(HttpHeaders.AUTHORIZATION, keeper))
                .andExpect(status().isForbidden());
    }

    // ---- helpers ----

    private ResultActions openCash(String auth, long branchId, String amount) throws Exception {
        return send(post("/cash-sessions"), auth, "{\"branchId\":%d,\"openingAmount\":%s}".formatted(branchId, amount))
                .andExpect(status().isCreated());
    }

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
