package com.ccufcg.devops261.service;

import com.ccufcg.devops261.dto.ProdutoDTO;
import com.ccufcg.devops261.model.CarrinhoModel;
import com.ccufcg.devops261.repository.CarrinhoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CarrinhoServiceTest {

    @Mock
    private CarrinhoRepository repository;

    @Mock
    private RestTemplate restTemplate;

    @InjectMocks
    private CarrinhoService service;

    private ProdutoDTO mockProduto;

    @BeforeEach
    void setUp() {
        mockProduto = ProdutoDTO.builder()
                .id(1L)
                .name("Produto Teste")
                .price(100.0)
                .build();
    }

    @Test
    void deveAdicionarItemNovoAoCarrinho() {
        Long userId = 1L;
        Long productId = 1L;
        Integer quantity = 2;

        when(restTemplate.getForObject(anyString(), eq(ProdutoDTO.class))).thenReturn(mockProduto);
        when(repository.findByUserIdAndProductId(userId, productId)).thenReturn(Optional.empty());
        when(repository.save(any(CarrinhoModel.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CarrinhoModel resultado = service.addItem(userId, productId, quantity);

        assertNotNull(resultado);
        assertEquals(productId, resultado.getProductId());
        assertEquals(quantity, resultado.getQuantity());
        assertEquals("Produto Teste", resultado.getProductName());
        verify(repository).save(any(CarrinhoModel.class));
    }

    @Test
    void deveIncrementarQuantidadeSeItemJaExiste() {
        Long userId = 1L;
        Long productId = 1L;
        Integer quantityToAdd = 3;
        CarrinhoModel itemExistente = CarrinhoModel.builder()
                .userId(userId)
                .productId(productId)
                .quantity(2)
                .productName("Produto Teste")
                .productPrice(100.0)
                .build();

        when(restTemplate.getForObject(anyString(), eq(ProdutoDTO.class))).thenReturn(mockProduto);
        when(repository.findByUserIdAndProductId(userId, productId)).thenReturn(Optional.of(itemExistente));
        when(repository.save(any(CarrinhoModel.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CarrinhoModel resultado = service.addItem(userId, productId, quantityToAdd);

        assertEquals(5, resultado.getQuantity());
        verify(repository).save(itemExistente);
    }

    @Test
    void deveLancarBadRequestQuandoServicoDeProdutoFalha() {
        when(restTemplate.getForObject(anyString(), eq(ProdutoDTO.class))).thenThrow(new RuntimeException());
        assertThrows(ResponseStatusException.class, () -> service.addItem(1L, 1L, 1));
    }

    @Test
    void deveLancarNotFoundQuandoProdutoNaoExiste() {
        when(restTemplate.getForObject(anyString(), eq(ProdutoDTO.class))).thenReturn(null);
        assertThrows(ResponseStatusException.class, () -> service.addItem(1L, 1L, 1));
    }

    @Test
    void deveAtualizarQuantidadeComSucesso() {
        CarrinhoModel item = CarrinhoModel.builder().quantity(2).build();
        when(repository.findByUserIdAndProductId(1L, 1L)).thenReturn(Optional.of(item));
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));

        CarrinhoModel result = service.updateQuantity(1L, 1L, 10);
        assertEquals(10, result.getQuantity());
    }

    @Test
    void deveLancarNotFoundAoAtualizarItemInexistente() {
        when(repository.findByUserIdAndProductId(1L, 1L)).thenReturn(Optional.empty());
        assertThrows(ResponseStatusException.class, () -> service.updateQuantity(1L, 1L, 10));
    }

    @Test
    void deveRemoverItemComSucesso() {
        service.removeItem(1L, 1L);
        verify(repository).deleteByUserIdAndProductId(1L, 1L);
    }

    @Test
    void deveLimparCarrinhoComSucesso() {
        service.clearCart(1L);
        verify(repository).deleteByUserId(1L);
    }

    @Test
    void deveListarItensPorUserId() {
        service.findByUserId(1L);
        verify(repository).findByUserId(1L);
    }
}
