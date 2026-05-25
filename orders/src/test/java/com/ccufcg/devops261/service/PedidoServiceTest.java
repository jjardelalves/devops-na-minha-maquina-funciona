package com.ccufcg.devops261.service;

import com.ccufcg.devops261.dto.ItemCarrinhoDTO;
import com.ccufcg.devops261.dto.ProdutoDTO;
import com.ccufcg.devops261.model.PedidoModel;
import com.ccufcg.devops261.model.StatusPedido;
import com.ccufcg.devops261.repository.PedidoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;

import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PedidoServiceTest {

    @Mock
    private PedidoRepository pedidoRepository;

    @Mock
    private RestTemplate restTemplate;

    @InjectMocks
    private PedidoService pedidoService;

    private PedidoModel pedido;

    @BeforeEach
    void setUp() {
        pedido = PedidoModel.builder()
                .id(1L)
                .userId(10L)
                .status(StatusPedido.CREATED)
                .totalPrice(100.0)
                .createdAt(LocalDateTime.now())
                .build();
    }

    @Test
    void findAllShouldReturnList() {
        when(pedidoRepository.findAll()).thenReturn(List.of(pedido));

        List<PedidoModel> result = pedidoService.findAll();

        assertEquals(1, result.size());
        assertEquals(10L, result.get(0).getUserId());
    }

    @Test
    void findOrderShouldReturnOrder() {
        when(pedidoRepository.findById(1L)).thenReturn(Optional.of(pedido));

        PedidoModel result = pedidoService.findOrder(1L);

        assertEquals(1L, result.getId());
    }

    @Test
    void findOrderShouldThrowWhenNotFound() {
        when(pedidoRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> pedidoService.findOrder(99L)
        );

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void getHistoryShouldReturnOrdersForUser() {
        when(pedidoRepository.findByUserId(10L)).thenReturn(List.of(pedido));

        List<PedidoModel> result = pedidoService.getHistory(10L);

        assertEquals(1, result.size());
    }

    @Test
    void findUserOrderShouldReturnOrder() {
        when(pedidoRepository.findByIdAndUserId(1L, 10L)).thenReturn(Optional.of(pedido));

        PedidoModel result = pedidoService.findUserOrder(10L, 1L);

        assertEquals(1L, result.getId());
    }

    @Test
    void findUserOrderShouldThrowWhenNotFound() {
        when(pedidoRepository.findByIdAndUserId(1L, 10L)).thenReturn(Optional.empty());

        assertThrows(ResponseStatusException.class, () -> pedidoService.findUserOrder(10L, 1L));
    }

    @Test
    void advanceStatusShouldMoveCreatedToPaid() {
        when(pedidoRepository.findById(1L)).thenReturn(Optional.of(pedido));
        when(pedidoRepository.save(any(PedidoModel.class))).thenAnswer(inv -> inv.getArgument(0));

        PedidoModel result = pedidoService.advanceStatus(1L);

        assertEquals(StatusPedido.PAID, result.getStatus());
    }

    @Test
    void advanceStatusShouldThrowWhenOrderNotFound() {
        when(pedidoRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(ResponseStatusException.class, () -> pedidoService.advanceStatus(1L));
    }

    @Test
    void advanceStatusShouldThrowWhenAlreadyDelivered() {
        pedido.setStatus(StatusPedido.DELIVERED);
        when(pedidoRepository.findById(1L)).thenReturn(Optional.of(pedido));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> pedidoService.advanceStatus(1L)
        );

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void createShouldThrowWhenCartEmpty() {
        when(restTemplate.getForObject(anyString(), eq(ItemCarrinhoDTO[].class)))
                .thenReturn(new ItemCarrinhoDTO[0]);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> pedidoService.create(10L)
        );

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void createShouldThrowWhenInsufficientStock() {
        ItemCarrinhoDTO item = ItemCarrinhoDTO.builder()
                .productId(5L)
                .productName("Item")
                .productPrice(10.0)
                .quantity(3)
                .build();

        when(restTemplate.getForObject(anyString(), eq(ItemCarrinhoDTO[].class)))
                .thenReturn(new ItemCarrinhoDTO[]{item});
        when(restTemplate.getForObject(anyString(), eq(ProdutoDTO.class)))
                .thenReturn(ProdutoDTO.builder().id(5L).stock(1).build());

        assertThrows(ResponseStatusException.class, () -> pedidoService.create(10L));
    }

    @Test
    void createShouldPersistOrderWhenCartValid() {
        ItemCarrinhoDTO item = ItemCarrinhoDTO.builder()
                .productId(5L)
                .productName("Item")
                .productPrice(10.0)
                .quantity(2)
                .build();

        ProdutoDTO produto = ProdutoDTO.builder().id(5L).stock(10).build();

        when(restTemplate.getForObject(anyString(), eq(ItemCarrinhoDTO[].class)))
                .thenReturn(new ItemCarrinhoDTO[]{item});
        when(restTemplate.getForObject(anyString(), eq(ProdutoDTO.class)))
                .thenReturn(produto);
        when(restTemplate.exchange(
                anyString(),
                eq(HttpMethod.PATCH),
                any(HttpEntity.class),
                eq(ProdutoDTO.class)
        )).thenReturn(ResponseEntity.ok(produto));
        doNothing().when(restTemplate).delete(anyString());
        when(pedidoRepository.save(any(PedidoModel.class))).thenAnswer(inv -> {
            PedidoModel saved = inv.getArgument(0);
            saved.setId(1L);
            return saved;
        });

        PedidoModel result = pedidoService.create(10L);

        assertEquals(StatusPedido.CREATED, result.getStatus());
        assertEquals(20.0, result.getTotalPrice());
        assertEquals(1, result.getItens().size());
        verify(pedidoRepository).save(any(PedidoModel.class));
        verify(restTemplate).delete(anyString());
    }
}
