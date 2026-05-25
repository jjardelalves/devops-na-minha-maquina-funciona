package com.ccufcg.devops261.controller;

import com.ccufcg.devops261.model.PedidoModel;
import com.ccufcg.devops261.model.StatusPedido;
import com.ccufcg.devops261.service.PedidoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class PedidoControllerTest {

    private MockMvc mockMvc;

    @Mock
    private PedidoService pedidoService;

    @InjectMocks
    private PedidoController pedidoController;

    private PedidoModel pedido;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(pedidoController).build();
        pedido = PedidoModel.builder()
                .id(1L)
                .userId(10L)
                .status(StatusPedido.CREATED)
                .totalPrice(50.0)
                .createdAt(LocalDateTime.now())
                .build();
    }

    @Test
    void createShouldReturn201() throws Exception {
        when(pedidoService.create(10L)).thenReturn(pedido);

        mockMvc.perform(post("/orders").param("userId", "10"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value(10));
    }

    @Test
    void getOrdersShouldReturnList() throws Exception {
        when(pedidoService.findAll()).thenReturn(List.of(pedido));

        mockMvc.perform(get("/orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1));
    }

    @Test
    void getOrderShouldReturnOrder() throws Exception {
        when(pedidoService.findOrder(1L)).thenReturn(pedido);

        mockMvc.perform(get("/orders/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void getHistoryShouldReturnUserOrders() throws Exception {
        when(pedidoService.getHistory(10L)).thenReturn(List.of(pedido));

        mockMvc.perform(get("/orders/users/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].userId").value(10));
    }

    @Test
    void getUserOrderShouldReturnOrder() throws Exception {
        when(pedidoService.findUserOrder(eq(1L), eq(10L))).thenReturn(pedido);

        mockMvc.perform(get("/orders/users/10/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void updateStatusShouldReturnOrder() throws Exception {
        pedido.setStatus(StatusPedido.PAID);
        when(pedidoService.advanceStatus(1L)).thenReturn(pedido);

        mockMvc.perform(patch("/orders/1/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"));
    }
}
