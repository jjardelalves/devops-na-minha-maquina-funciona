package com.ccufcg.devops261.controller;

import com.ccufcg.devops261.dto.ProdutoDTO;
import com.ccufcg.devops261.model.CarrinhoModel;
import com.ccufcg.devops261.service.CarrinhoService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class CarrinhoControllerIntegrationTest {

    private MockMvc mockMvc;

    @Mock
    private CarrinhoService service;

    @InjectMocks
    private CarrinhoController controller;

    private ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void deveAdicionarItemAoCarrinho() throws Exception {
        Long userId = 1L;
        Long productId = 10L;
        CarrinhoModel mockResponse = CarrinhoModel.builder()
                .userId(userId)
                .productId(productId)
                .productName("Teclado")
                .productPrice(200.0)
                .quantity(2)
                .build();

        when(service.addItem(eq(userId), eq(productId), anyInt())).thenReturn(mockResponse);

        mockMvc.perform(post("/cart/{userId}/{productId}", userId, productId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("quantity", 2))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.productName").value("Teclado"))
                .andExpect(jsonPath("$.quantity").value(2));
    }

    @Test
    void deveListarItensDoCarrinho() throws Exception {
        Long userId = 1L;
        List<CarrinhoModel> mockList = Collections.singletonList(
                CarrinhoModel.builder().userId(userId).productName("P1").quantity(1).build()
        );

        when(service.findByUserId(userId)).thenReturn(mockList);

        mockMvc.perform(get("/cart/{userId}", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].productName").value("P1"));
    }

    @Test
    void deveAtualizarQuantidade() throws Exception {
        Long userId = 1L;
        Long productId = 10L;
        CarrinhoModel mockResponse = CarrinhoModel.builder().quantity(5).build();

        when(service.updateQuantity(eq(userId), eq(productId), eq(5))).thenReturn(mockResponse);

        mockMvc.perform(patch("/cart/{userId}/{productId}", userId, productId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("quantity", 5))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(5));
    }

    @Test
    void deveRemoverItem() throws Exception {
        Long userId = 1L;
        Long productId = 10L;

        doNothing().when(service).removeItem(userId, productId);

        mockMvc.perform(delete("/cart/{userId}/{productId}", userId, productId))
                .andExpect(status().isNoContent());
    }

    @Test
    void deveLimparCarrinho() throws Exception {
        Long userId = 1L;

        doNothing().when(service).clearCart(userId);

        mockMvc.perform(delete("/cart/{userId}", userId))
                .andExpect(status().isNoContent());
    }

    @Test
    void addItem_ShouldUseDefaultQuantity_WhenBodyIsNull() throws Exception {
        Long userId = 1L;
        Long productId = 10L;
        when(service.addItem(eq(userId), eq(productId), eq(1))).thenReturn(CarrinhoModel.builder().build());

        mockMvc.perform(post("/cart/{userId}/{productId}", userId, productId))
                .andExpect(status().isCreated());
    }

    @Test
    void addItem_ShouldReturn400_WhenServiceThrowsBadRequest() throws Exception {
        Long userId = 1L;
        Long productId = 10L;
        when(service.addItem(anyLong(), anyLong(), anyInt()))
                .thenThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST));

        mockMvc.perform(post("/cart/{userId}/{productId}", userId, productId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("quantity", 1))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateQuantity_ShouldReturn400_WhenQuantityIsMissing() throws Exception {
        mockMvc.perform(patch("/cart/1/10")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of())))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateQuantity_ShouldReturn404_WhenItemNotFound() throws Exception {
        when(service.updateQuantity(anyLong(), anyLong(), anyInt()))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));

        mockMvc.perform(patch("/cart/1/10")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("quantity", 5))))
                .andExpect(status().isNotFound());
    }
}
