package com.ccufcg.devops261.integration;

import com.ccufcg.devops261.dto.ProdutoDTO;
import com.ccufcg.devops261.repository.CarrinhoRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Only the outbound RestTemplate (products service) is mocked; everything else is real (context, H2, DispatcherServlet).
@SpringBootTest
@ActiveProfiles("test")
@DisplayName("Carrinho — real integration tests (Spring context + H2 + DispatcherServlet)")
class CarrinhoIntegrationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private CarrinhoRepository carrinhoRepository;

    @MockitoBean
    private RestTemplate externalRestTemplate;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        carrinhoRepository.deleteAll();
    }

    @Test
    @DisplayName("POST /cart/{userId}/{productId} adds a new item, fetching product data from the products service")
    void addItem_createsNewCartItem_whenProductExists() throws Exception {
        when(externalRestTemplate.getForObject(anyString(), eq(ProdutoDTO.class)))
                .thenReturn(ProdutoDTO.builder().id(1L).name("Mouse").price(50.0).stock(10).build());

        mockMvc.perform(post("/cart/1/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\": 2}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId", is(1)))
                .andExpect(jsonPath("$.productId", is(1)))
                .andExpect(jsonPath("$.productName", is("Mouse")))
                .andExpect(jsonPath("$.quantity", is(2)));

        mockMvc.perform(get("/cart/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    @DisplayName("POST /cart/{userId}/{productId} returns 404 when the products service reports the product does not exist")
    void addItem_returnsNotFound_whenProductDoesNotExist() throws Exception {
        when(externalRestTemplate.getForObject(anyString(), eq(ProdutoDTO.class))).thenReturn(null);

        mockMvc.perform(post("/cart/1/999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\": 1}"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("POST /cart/{userId}/{productId} twice for the same product accumulates the quantity instead of duplicating the item")
    void addItem_accumulatesQuantity_whenCalledTwiceForSameProduct() throws Exception {
        when(externalRestTemplate.getForObject(anyString(), eq(ProdutoDTO.class)))
                .thenReturn(ProdutoDTO.builder().id(2L).name("Teclado").price(200.0).stock(5).build());

        mockMvc.perform(post("/cart/1/2").contentType(MediaType.APPLICATION_JSON).content("{\"quantity\": 1}"))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/cart/1/2").contentType(MediaType.APPLICATION_JSON).content("{\"quantity\": 3}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.quantity", is(4)));

        mockMvc.perform(get("/cart/1"))
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    @DisplayName("PATCH /cart/{userId}/{productId} updates the quantity of an existing item")
    void updateQuantity_changesQuantity_whenItemExists() throws Exception {
        when(externalRestTemplate.getForObject(anyString(), eq(ProdutoDTO.class)))
                .thenReturn(ProdutoDTO.builder().id(3L).name("Monitor").price(900.0).stock(2).build());
        mockMvc.perform(post("/cart/1/3").contentType(MediaType.APPLICATION_JSON).content("{\"quantity\": 1}"))
                .andExpect(status().isCreated());

        mockMvc.perform(patch("/cart/1/3").contentType(MediaType.APPLICATION_JSON).content("{\"quantity\": 5}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity", is(5)));
    }

    @Test
    @DisplayName("PATCH /cart/{userId}/{productId} returns 404 when the item is not in the cart")
    void updateQuantity_returnsNotFound_whenItemDoesNotExist() throws Exception {
        mockMvc.perform(patch("/cart/1/404").contentType(MediaType.APPLICATION_JSON).content("{\"quantity\": 5}"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("DELETE /cart/{userId}/{productId} removes a single item from the cart")
    void removeItem_deletesOnlyThatItem() throws Exception {
        when(externalRestTemplate.getForObject(anyString(), eq(ProdutoDTO.class)))
                .thenReturn(ProdutoDTO.builder().id(4L).name("Webcam").price(150.0).stock(7).build());
        mockMvc.perform(post("/cart/1/4").contentType(MediaType.APPLICATION_JSON).content("{\"quantity\": 1}"))
                .andExpect(status().isCreated());

        mockMvc.perform(delete("/cart/1/4"))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/cart/1"))
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    @DisplayName("DELETE /cart/{userId} clears the whole cart for that user")
    void clearCart_removesAllItemsForUser() throws Exception {
        when(externalRestTemplate.getForObject(anyString(), eq(ProdutoDTO.class)))
                .thenReturn(ProdutoDTO.builder().id(5L).name("Headset").price(300.0).stock(6).build())
                .thenReturn(ProdutoDTO.builder().id(6L).name("Mousepad").price(40.0).stock(20).build());

        mockMvc.perform(post("/cart/1/5").contentType(MediaType.APPLICATION_JSON).content("{\"quantity\": 1}"))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/cart/1/6").contentType(MediaType.APPLICATION_JSON).content("{\"quantity\": 2}"))
                .andExpect(status().isCreated());

        mockMvc.perform(delete("/cart/1"))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/cart/1"))
                .andExpect(jsonPath("$", hasSize(0)));
    }
}
