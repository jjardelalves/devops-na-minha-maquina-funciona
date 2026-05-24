package com.ccufcg.devops261.integration;

import com.ccufcg.devops261.controller.OrderController;
import com.ccufcg.devops261.model.OrderModel;
import com.ccufcg.devops261.model.StatusOrder;
import com.ccufcg.devops261.service.OrderService;

import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
@Tag("integration")
@DisplayName("OrderController – Integration Tests")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class OrderControllerTest {

    @Mock
    private OrderService orderService;

    @InjectMocks
    private OrderController orderController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(orderController)
                .build();
    }

    private OrderModel fakeOrder(Long userId, StatusOrder status) {
        return OrderModel.builder()
                .userId(userId)
                .status(status)
                .createdAt(LocalDateTime.now())
                .totalPrice(150.0)
                .build();
    }

    @Test @Order(10) @Tag("create")
    @DisplayName("POST /orders - 201 Created")
    void createOrder_validUserId_returns201() throws Exception {
        when(orderService.create(1L)).thenReturn(fakeOrder(1L, StatusOrder.CREATED));

        mockMvc.perform(post("/orders").param("userId", "1").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CREATED"));
    }

    @Test @Order(11) @Tag("create") @Tag("negative")
    @DisplayName("POST /orders - 400 cart empty")
    void createOrder_emptyCart_returns400() throws Exception {
        when(orderService.create(anyLong()))
                .thenThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cart empty"));

        mockMvc.perform(post("/orders").param("userId", "1").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    @ParameterizedTest(name = "[{index}] userId={0} - 201")
    @ValueSource(longs = { 1L, 42L, 100L })
    @Order(12) @Tag("create")
    @DisplayName("POST /orders - 201 for multiple users")
    void createOrder_multipleUsers_returns201(Long userId) throws Exception {
        when(orderService.create(userId)).thenReturn(fakeOrder(userId, StatusOrder.CREATED));

        mockMvc.perform(post("/orders").param("userId", String.valueOf(userId)).contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isCreated());
    }

    @Test @Order(20) @Tag("list")
    @DisplayName("GET /orders - 200 with list")
    void getOrders_returns200() throws Exception {
        when(orderService.findAll()).thenReturn(List.of(
                fakeOrder(1L, StatusOrder.CREATED),
                fakeOrder(2L, StatusOrder.PAID)));

        mockMvc.perform(get("/orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test @Order(21) @Tag("list")
    @DisplayName("GET /orders - 200 empty list")
    void getOrders_empty_returns200() throws Exception {
        when(orderService.findAll()).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @ParameterizedTest(name = "[{index}] id={0} - 200")
    @ValueSource(longs = { 1L, 5L, 100L })
    @Order(30) @Tag("get-by-id")
    @DisplayName("GET /orders/{id} - 200")
    void getOrder_existingId_returns200(Long id) throws Exception {
        when(orderService.findOrder(id)).thenReturn(fakeOrder(1L, StatusOrder.SHIPPED));

        mockMvc.perform(get("/orders/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SHIPPED"));
    }

    @ParameterizedTest(name = "[{index}] id={0} - 404")
    @ValueSource(longs = { 999L, 0L })
    @Order(31) @Tag("get-by-id") @Tag("negative")
    @DisplayName("GET /orders/{id} - 404")
    void getOrder_missingId_returns404(Long id) throws Exception {
        when(orderService.findOrder(id))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));

        mockMvc.perform(get("/orders/{id}", id))
                .andExpect(status().isNotFound());
    }

    @ParameterizedTest(name = "[{index}] userId={0}, orders={1}")
    @CsvSource({ "1, 2", "42, 1", "7, 0" })
    @Order(40) @Tag("user-history")
    @DisplayName("GET /orders/users/{userId} - 200")
    void getHistory_returnsUserOrders(Long userId, int count) throws Exception {
        when(orderService.getHistory(userId))
                .thenReturn(Collections.nCopies(count, fakeOrder(userId, StatusOrder.CREATED)));

        mockMvc.perform(get("/orders/users/{userId}", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(count)));
    }

    @ParameterizedTest(name = "[{index}] id={0} - PAID")
    @ValueSource(longs = { 1L, 2L, 3L })
    @Order(60) @Tag("status")
    @DisplayName("PATCH /orders/{id}/status - 200")
    void updateStatus_validOrder_returns200(Long id) throws Exception {
        when(orderService.advanceStatus(id)).thenReturn(fakeOrder(1L, StatusOrder.PAID));

        mockMvc.perform(patch("/orders/{id}/status", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"));
    }

    @Test @Order(61) @Tag("status") @Tag("negative")
    @DisplayName("PATCH /orders/{id}/status - 400 already DELIVERED")
    void updateStatus_alreadyDelivered_returns400() throws Exception {
        when(orderService.advanceStatus(1L))
                .thenThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST, "Order já finalizado"));

        mockMvc.perform(patch("/orders/{id}/status", 1L))
                .andExpect(status().isBadRequest());
    }

    @Test @Order(62) @Tag("status") @Tag("negative")
    @DisplayName("PATCH /orders/{id}/status - 404 not found")
    void updateStatus_notFound_returns404() throws Exception {
        when(orderService.advanceStatus(anyLong()))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Order não encontrado"));

        mockMvc.perform(patch("/orders/{id}/status", 999L))
                .andExpect(status().isNotFound());
    }

    @ParameterizedTest(name = "[{index}] - {0}")
    @CsvSource({ "PAID, 1", "SHIPPED, 2", "DELIVERED, 3" })
    @Order(63) @Tag("status")
    @DisplayName("PATCH /orders/{id}/status - correct status in body")
    void updateStatus_returnsCorrectStatus(StatusOrder nextStatus, Long id) throws Exception {
        when(orderService.advanceStatus(id)).thenReturn(fakeOrder(1L, nextStatus));

        mockMvc.perform(patch("/orders/{id}/status", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(nextStatus.name()));
    }
}