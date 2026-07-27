package com.ccufcg.devops261.integration;

import com.ccufcg.devops261.repository.ProdutoRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Real integration test: full Spring context (webAppContextSetup), real repository/H2 database, real DispatcherServlet.
@SpringBootTest
@ActiveProfiles("test")
@DisplayName("Produto — real integration tests (Spring context + H2 + DispatcherServlet)")
class ProdutoIntegrationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private ProdutoRepository produtoRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        produtoRepository.deleteAll();
    }

    @Test
    @DisplayName("POST /products creates a product and persists it in the database")
    void createProduct_persistsAndReturnsIt() throws Exception {
        String body = """
                {"name": "Teclado", "description": "Mecanico", "price": 250.0, "stock": 15}
                """;

        mockMvc.perform(post("/products").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name", is("Teclado")))
                .andExpect(jsonPath("$.stock", is(15)));

        assertThatProductWasPersisted("Teclado");
    }

    private void assertThatProductWasPersisted(String name) {
        boolean exists = produtoRepository.findByNameContainingIgnoreCase(name).stream()
                .anyMatch(p -> p.getName().equals(name));
        org.assertj.core.api.Assertions.assertThat(exists).isTrue();
    }

    @Test
    @DisplayName("GET /products lists all persisted products")
    void findAll_returnsAllPersistedProducts() throws Exception {
        createProductViaApi("Mouse", 50.0, 10);
        createProductViaApi("Monitor", 900.0, 3);

        mockMvc.perform(get("/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    @DisplayName("GET /products/{id} returns 404 for a product that does not exist")
    void findById_returnsNotFound_whenProductDoesNotExist() throws Exception {
        mockMvc.perform(get("/products/999999"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("GET /products/search filters products by name, case-insensitively")
    void searchByName_returnsMatchingProducts() throws Exception {
        createProductViaApi("Mouse Gamer", 80.0, 5);
        createProductViaApi("Teclado Mecanico", 250.0, 5);

        mockMvc.perform(get("/products/search").param("name", "mouse"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name", is("Mouse Gamer")));
    }

    @Test
    @DisplayName("PATCH /products/{id} updates only the provided fields")
    void update_changesOnlyProvidedFields() throws Exception {
        Long id = createProductViaApi("Cadeira", 500.0, 8);

        mockMvc.perform(patch("/products/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"stock\": 20}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("Cadeira")))
                .andExpect(jsonPath("$.stock", is(20)));
    }

    @Test
    @DisplayName("DELETE /products/{id} removes the product")
    void delete_removesProduct() throws Exception {
        Long id = createProductViaApi("Headset", 300.0, 4);

        mockMvc.perform(delete("/products/" + id))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/products/" + id))
                .andExpect(status().isNotFound());
    }

    private Long createProductViaApi(String name, double price, int stock) throws Exception {
        String body = String.format(
                "{\"name\": \"%s\", \"description\": \"desc\", \"price\": %s, \"stock\": %d}",
                name, price, stock);

        String response = mockMvc.perform(post("/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return new com.fasterxml.jackson.databind.ObjectMapper()
                .readTree(response)
                .get("id")
                .asLong();
    }
}
