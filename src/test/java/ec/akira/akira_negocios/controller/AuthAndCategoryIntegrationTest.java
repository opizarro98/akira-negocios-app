package ec.akira.akira_negocios.controller;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import ec.akira.akira_negocios.AbstractIntegrationTest;
import ec.akira.akira_negocios.repository.CategoryRepo;

@AutoConfigureMockMvc
class AuthAndCategoryIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CategoryRepo categoryRepo;

    @BeforeEach
    void cleanCategories() {
        categoryRepo.deleteAll();
    }

    @Test
    void requestWithoutTokenIsRejected() throws Exception {
        mvc.perform(get("/categories"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.statusCode").value(401));
    }

    @Test
    void invalidTokenIsRejectedWith401() throws Exception {
        mvc.perform(get("/categories").header(HttpHeaders.AUTHORIZATION, "Bearer no.es.valido"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Token invalido"));
    }

    @Test
    void loginWithWrongPasswordReturns401() throws Exception {
        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"admin\",\"password\":\"incorrecta\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginReturnsTokenAndRoles() throws Exception {
        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"admin\",\"password\":\"Admin12345\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.roles", hasItem("ADMINISTRADOR")));
    }

    @Test
    void categoryCrudFlow() throws Exception {
        String auth = bearer(adminToken());

        String body = mvc.perform(post("/categories").header(HttpHeaders.AUTHORIZATION, auth)
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"  Bebidas \"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Bebidas"))
                .andReturn().getResponse().getContentAsString();
        long id = objectMapper.readTree(body).get("categoryId").asLong();

        mvc.perform(post("/categories").header(HttpHeaders.AUTHORIZATION, auth)
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"bebidas\"}"))
                .andExpect(status().isConflict());

        mvc.perform(post("/categories").header(HttpHeaders.AUTHORIZATION, auth)
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").exists());

        mvc.perform(put("/categories/" + id).header(HttpHeaders.AUTHORIZATION, auth)
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Bebidas frias\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Bebidas frias"));

        mvc.perform(delete("/categories/" + id).header(HttpHeaders.AUTHORIZATION, auth))
                .andExpect(status().isNoContent());

        mvc.perform(get("/categories").header(HttpHeaders.AUTHORIZATION, auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mvc.perform(get("/categories/999999").header(HttpHeaders.AUTHORIZATION, auth))
                .andExpect(status().isNotFound());
    }

    @Test
    void sellerCannotCreateCategories() throws Exception {
        String admin = bearer(adminToken());
        mvc.perform(post("/employees").header(HttpHeaders.AUTHORIZATION, admin)
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"person":{"identification":"0102030405","firstName":"Ana","lastName":"Lopez"},
                         "hireDate":"2026-12-01","status":"ACTIVO",
                         "username":"vendedor1","password":"Vendedor123","roles":["VENDEDOR"]}
                        """))
                .andExpect(status().isCreated());

        String seller = bearer(token("vendedor1", "Vendedor123"));
        mvc.perform(post("/categories").header(HttpHeaders.AUTHORIZATION, seller)
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Snacks\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/categories").header(HttpHeaders.AUTHORIZATION, seller))
                .andExpect(status().isOk());
    }

    private String adminToken() throws Exception {
        return token("admin", "Admin12345");
    }

    private String token(String username, String password) throws Exception {
        String body = mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode json = objectMapper.readTree(body);
        return json.get("token").asText();
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }
}
