package com.ccufcg.devops261.unit;

import com.ccufcg.devops261.dto.ItemCarrinhoDTO;
import com.ccufcg.devops261.dto.ProdutoDTO;
import com.ccufcg.devops261.model.OrderModel;
import com.ccufcg.devops261.model.StatusOrder;
import com.ccufcg.devops261.repository.OrderRepository;
import com.ccufcg.devops261.service.OrderService;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
@DisplayName("OrderService – Unit Tests")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private RestTemplate restTemplate;

    @InjectMocks
    private OrderService orderService;

    private ItemCarrinhoDTO itemWith(Long productId, int quantity, double price) {
        ItemCarrinhoDTO item = new ItemCarrinhoDTO();
        item.setProductId(productId);
        item.setQuantity(quantity);
        item.setProductPrice(price);
        item.setProductName("Product-" + productId);
        return item;
    }

    private ProdutoDTO produtoWith(Long id, int stock) {
        ProdutoDTO produto = new ProdutoDTO();
        produto.setId(id);
        produto.setStock(stock);
        return produto;
    }

    private OrderModel orderWith(Long id, StatusOrder status) {
        return OrderModel.builder()
                .userId(1L)
                .status(status)
                .createdAt(LocalDateTime.now())
                .totalPrice(100.0)
                .build();
    }

    @Tag("create")
    @Test @Order(10)
    @DisplayName("create() - throws 400 when cart is empty")
    void create_emptyCart_throws400() {
        when(restTemplate.getForObject(anyString(), any()))
                .thenReturn(new ItemCarrinhoDTO[0]);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> orderService.create(1L)
        );

        assertThat(ex.getStatusCode().value()).isEqualTo(400);
        assertThat(ex.getReason()).containsIgnoringCase("Cart empty");
    }

    @Tag("create")
    @Test @Order(11)
    @DisplayName("create() - throws 400 when stock is insufficient")
    void create_insufficientStock_throws400() {
        ItemCarrinhoDTO item = itemWith(10L, 5, 20.0);

        when(restTemplate.getForObject(anyString(), any()))
                .thenReturn(new ItemCarrinhoDTO[]{ item })
                .thenReturn(produtoWith(10L, 2)); 

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> orderService.create(1L)
        );

        assertThat(ex.getStatusCode().value()).isEqualTo(400);
        assertThat(ex.getReason()).containsIgnoringCase("Insufficient stock");
    }

    @Tag("create")
    @Test @Order(12)
    @DisplayName("create() - saves and returns order when cart is valid")
    void create_validCart_savesOrder() {
        ItemCarrinhoDTO item = itemWith(10L, 2, 50.0);

        when(restTemplate.getForObject(anyString(), any()))
                .thenReturn(new ItemCarrinhoDTO[]{ item })
                .thenReturn(produtoWith(10L, 10))  
                .thenReturn(produtoWith(10L, 10)); 

        OrderModel saved = orderWith(1L, StatusOrder.CREATED);
        when(orderRepository.save(any(OrderModel.class))).thenReturn(saved);

        OrderModel result = orderService.create(1L);

        assertThat(result).isNotNull();
        assertThat(result.getStatus()).isEqualTo(StatusOrder.CREATED);
        verify(orderRepository, times(1)).save(any(OrderModel.class));
        verify(restTemplate, times(1)).delete(anyString());
    }

    @Tag("create")
    @ParameterizedTest(name = "[{index}] userId={0} - order created")
    @ValueSource(longs = { 1L, 42L, 999L })
    @Order(13)
    @DisplayName("create() - works for multiple user IDs")
    void create_multipleUsers_eachGetsOrder(Long userId) {
        ItemCarrinhoDTO item = itemWith(1L, 1, 10.0);

        when(restTemplate.getForObject(anyString(), any()))
                .thenReturn(new ItemCarrinhoDTO[]{ item })
                .thenReturn(produtoWith(1L, 5))
                .thenReturn(produtoWith(1L, 5));

        when(orderRepository.save(any())).thenReturn(orderWith(userId, StatusOrder.CREATED));

        assertThat(orderService.create(userId)).isNotNull();
    }

    @Tag("list")
    @Test @Order(20)
    @DisplayName("findAll() - delegates to repository")
    void findAll_returnsRepositoryResult() {
        List<OrderModel> expected = List.of(
                orderWith(1L, StatusOrder.CREATED),
                orderWith(2L, StatusOrder.PAID));
        when(orderRepository.findAll()).thenReturn(expected);

        assertThat(orderService.findAll()).hasSize(2);
        verify(orderRepository).findAll();
    }

    @Tag("list")
    @Test @Order(21)
    @DisplayName("findAll() - returns empty list when no orders exist")
    void findAll_noOrders_returnsEmptyList() {
        when(orderRepository.findAll()).thenReturn(Collections.emptyList());

        assertThat(orderService.findAll()).isEmpty();
    }

    @Tag("get-by-id")
    @Test @Order(30)
    @DisplayName("findOrder() - returns order when found")
    void findOrder_existingId_returnsOrder() {
        OrderModel order = orderWith(1L, StatusOrder.CREATED);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

        assertThat(orderService.findOrder(1L).getStatus()).isEqualTo(StatusOrder.CREATED);
    }

    @Tag("get-by-id") @Tag("negative")
    @ParameterizedTest(name = "[{index}] id={0} - 404")
    @ValueSource(longs = { 0L, 999L, Long.MAX_VALUE })
    @Order(31)
    @DisplayName("findOrder() - throws 404 for missing IDs")
    void findOrder_missingId_throws404(Long id) {
        when(orderRepository.findById(id)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> orderService.findOrder(id));

        assertThat(ex.getStatusCode().value()).isEqualTo(404);
        assertThat(ex.getReason()).containsIgnoringCase("Order not found");
    }

    @Tag("user-history")
    @ParameterizedTest(name = "[{index}] userId={0}, orderCount={1}")
    @CsvSource({ "1, 3", "42, 1", "7, 0" })
    @Order(40)
    @DisplayName("getHistory() - returns correct number of orders per user")
    void getHistory_returnsUserOrders(Long userId, int orderCount) {
        List<OrderModel> orders = Collections.nCopies(orderCount, orderWith(userId, StatusOrder.CREATED));
        when(orderRepository.findByUserId(userId)).thenReturn(orders);

        assertThat(orderService.getHistory(userId)).hasSize(orderCount);
        verify(orderRepository).findByUserId(userId);
    }

    @Tag("user-specific-order")
    @Test @Order(50)
    @DisplayName("findUserOrder() - returns order when userId and orderId match")
    void findUserOrder_validCombo_returnsOrder() {
        OrderModel order = orderWith(1L, StatusOrder.PAID);
        when(orderRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.of(order));

        assertThat(orderService.findUserOrder(1L, 10L).getStatus()).isEqualTo(StatusOrder.PAID);
    }

    @Tag("user-specific-order") @Tag("negative")
    @ParameterizedTest(name = "[{index}] userId={0}, orderId={1} - 404")
    @CsvSource({ "1, 999", "99, 1" })
    @Order(51)
    @DisplayName("findUserOrder() - throws 404 when combo not found")
    void findUserOrder_invalidCombo_throws404(Long userId, Long orderId) {
        when(orderRepository.findByIdAndUserId(orderId, userId)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> orderService.findUserOrder(userId, orderId));

        assertThat(ex.getStatusCode().value()).isEqualTo(404);
    }

    @Tag("status")
    @ParameterizedTest(name = "[{index}] {0} - {1}")
    @CsvSource({ "CREATED, PAID", "PAID, SHIPPED", "SHIPPED, DELIVERED" })
    @Order(60)
    @DisplayName("advanceStatus() - valid transitions succeed")
    void advanceStatus_validTransitions_updatesStatus(StatusOrder from, StatusOrder expected) {
        OrderModel order = orderWith(1L, from);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        when(orderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        assertThat(orderService.advanceStatus(1L).getStatus()).isEqualTo(expected);
        verify(orderRepository).save(order);
    }

    @Tag("status") @Tag("negative")
    @Test @Order(61)
    @DisplayName("advanceStatus() - throws 400 when order is already DELIVERED")
    void advanceStatus_alreadyDelivered_throws400() {
        when(orderRepository.findById(1L)).thenReturn(Optional.of(orderWith(1L, StatusOrder.DELIVERED)));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> orderService.advanceStatus(1L));

        assertThat(ex.getStatusCode().value()).isEqualTo(400);
        assertThat(ex.getReason()).containsIgnoringCase("finalizado");
    }

    @Tag("status") @Tag("negative")
    @Test @Order(62)
    @DisplayName("advanceStatus() - throws 404 when order not found")
    void advanceStatus_orderNotFound_throws404() {
        when(orderRepository.findById(anyLong())).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> orderService.advanceStatus(99L));

        assertThat(ex.getStatusCode().value()).isEqualTo(404);
    }

    @Tag("status")
    @Test @Order(63)
    @DisplayName("advanceStatus() - full lifecycle CREATED - PAID - SHIPPED - DELIVERED")
    void advanceStatus_fullLifecycle_succeeds() {
        OrderModel order = orderWith(1L, StatusOrder.CREATED);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        when(orderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        for (StatusOrder expected : new StatusOrder[]{ StatusOrder.PAID, StatusOrder.SHIPPED, StatusOrder.DELIVERED }) {
            assertThat(orderService.advanceStatus(1L).getStatus()).isEqualTo(expected);
        }
    }
}