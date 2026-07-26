package com.ccufcg.devops261.integration;

import com.ccufcg.devops261.dto.ItemCarrinhoDTO;
import com.ccufcg.devops261.dto.ProdutoDTO;
import com.ccufcg.devops261.model.OrderModel;
import com.ccufcg.devops261.model.StatusOrder;
import com.ccufcg.devops261.repository.OrderRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Only the outbound RestTemplate (products/cart) is mocked; everything else is real (context, H2, DispatcherServlet).
@SpringBootTest
@ActiveProfiles("test")
@DisplayName("Order — real integration tests (Spring context + H2 + DispatcherServlet)")
class OrderIntegrationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private OrderRepository orderRepository;

    @MockitoBean
    private RestTemplate externalRestTemplate;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        orderRepository.deleteAll();
    }

    @Test
    @DisplayName("POST /orders creates an order, debits stock and clears the cart when stock is available")
    void createOrder_debitsInventoryAndClearsCart_whenStockAvailable() throws Exception {
        ItemCarrinhoDTO item = ItemCarrinhoDTO.builder()
                .productId(1L).productName("Mouse").productPrice(50.0).quantity(2).build();
        ProdutoDTO produto = ProdutoDTO.builder().id(1L).name("Mouse").price(50.0).stock(10).build();

        when(externalRestTemplate.getForObject(anyString(), eq(ItemCarrinhoDTO[].class)))
                .thenReturn(new ItemCarrinhoDTO[]{item});
        when(externalRestTemplate.getForObject(anyString(), eq(ProdutoDTO.class)))
                .thenReturn(produto);

        mockMvc.perform(post("/orders").param("userId", "1"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId", is(1)))
                .andExpect(jsonPath("$.status", is("CREATED")))
                .andExpect(jsonPath("$.totalPrice", is(100.0)));

        verify(externalRestTemplate).exchange(anyString(), eq(HttpMethod.PATCH), any(), eq(ProdutoDTO.class));
        verify(externalRestTemplate).delete(anyString());
    }

    @Test
    @DisplayName("POST /orders returns 400 when the cart is empty")
    void createOrder_returnsBadRequest_whenCartIsEmpty() throws Exception {
        when(externalRestTemplate.getForObject(anyString(), eq(ItemCarrinhoDTO[].class)))
                .thenReturn(new ItemCarrinhoDTO[0]);

        mockMvc.perform(post("/orders").param("userId", "1"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /orders returns 400 when stock is insufficient")
    void createOrder_returnsBadRequest_whenStockIsInsufficient() throws Exception {
        ItemCarrinhoDTO item = ItemCarrinhoDTO.builder()
                .productId(1L).productName("Mouse").productPrice(50.0).quantity(5).build();
        ProdutoDTO produto = ProdutoDTO.builder().id(1L).name("Mouse").price(50.0).stock(1).build();

        when(externalRestTemplate.getForObject(anyString(), eq(ItemCarrinhoDTO[].class)))
                .thenReturn(new ItemCarrinhoDTO[]{item});
        when(externalRestTemplate.getForObject(anyString(), eq(ProdutoDTO.class)))
                .thenReturn(produto);

        mockMvc.perform(post("/orders").param("userId", "1"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("PATCH /orders/{id}/status advances CREATED -> PAID -> SHIPPED -> DELIVERED, then rejects further changes")
    void advanceStatus_movesThroughLifecycle_thenRejectsAfterDelivered() throws Exception {
        OrderModel order = orderRepository.save(OrderModel.builder()
                .userId(1L).status(StatusOrder.CREATED).totalPrice(10.0).createdAt(LocalDateTime.now()).build());

        for (StatusOrder expected : new StatusOrder[]{StatusOrder.PAID, StatusOrder.SHIPPED, StatusOrder.DELIVERED}) {
            mockMvc.perform(patch("/orders/" + order.getId() + "/status"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status", is(expected.name())));
        }

        mockMvc.perform(patch("/orders/" + order.getId() + "/status"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("GET /orders/{id} returns 404 for an order that does not exist")
    void getOrder_returnsNotFound_whenOrderDoesNotExist() throws Exception {
        mockMvc.perform(get("/orders/999999"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("GET /orders/users/{userId}/{id} returns the order when it belongs to that user")
    void getUserOrder_returnsOrder_whenItBelongsToTheUser() throws Exception {
        OrderModel order = orderRepository.save(OrderModel.builder()
                .userId(7L).status(StatusOrder.CREATED).totalPrice(10.0).createdAt(LocalDateTime.now()).build());

        mockMvc.perform(get("/orders/users/7/" + order.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(order.getId().intValue())))
                .andExpect(jsonPath("$.userId", is(7)));
    }

    @Test
    @DisplayName("GET /orders/users/{userId}/{id} returns 404 when the order belongs to a different user " +
            "(regression test for the swapped-argument bug in OrderController#getUserOrder)")
    void getUserOrder_returnsNotFound_whenOrderBelongsToAnotherUser() throws Exception {
        OrderModel order = orderRepository.save(OrderModel.builder()
                .userId(7L).status(StatusOrder.CREATED).totalPrice(10.0).createdAt(LocalDateTime.now()).build());

        mockMvc.perform(get("/orders/users/999/" + order.getId()))
                .andExpect(status().isNotFound());
    }
}
