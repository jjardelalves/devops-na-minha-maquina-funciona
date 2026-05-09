package com.ccufcg.devops261.service;

import com.ccufcg.devops261.config.ApiRoutes;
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
}
