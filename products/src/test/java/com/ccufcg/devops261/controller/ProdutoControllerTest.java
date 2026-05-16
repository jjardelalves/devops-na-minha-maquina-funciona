package com.ccufcg.devops261.controller;

import com.ccufcg.devops261.dto.ProdutoDTO;
import com.ccufcg.devops261.model.ProdutoModel;
import com.ccufcg.devops261.service.ProdutoService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import java.util.Collections;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class ProdutoControllerTest {

    private MockMvc mockMvc;

    @Mock
    private ProdutoService service;

    @InjectMocks
    private ProdutoController controller;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void findAll_ShouldReturnList() throws Exception {
        ProdutoModel p1 = ProdutoModel.builder().id(1L).name("P1").price(10.0).stock(100).build();
        when(service.findAll()).thenReturn(List.of(p1));

        mockMvc.perform(get("/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("P1"))
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void findAll_ShouldReturnEmptyList() throws Exception {
        when(service.findAll()).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void findById_ShouldReturnProduct() throws Exception {
        ProdutoModel p1 = ProdutoModel.builder().id(1L).name("P1").price(10.0).stock(100).build();
        when(service.findById(1L)).thenReturn(p1);

        mockMvc.perform(get("/products/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("P1"));
    }

    @Test
    void findById_ShouldReturn404_WhenNotFound() throws Exception {
        when(service.findById(1L)).thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Produto não encontrado"));

        mockMvc.perform(get("/products/1"))
                .andExpect(status().isNotFound());
    }

    @Test
    void searchByName_ShouldReturnMatches() throws Exception {
        ProdutoModel p1 = ProdutoModel.builder().id(1L).name("Teclado").price(10.0).stock(100).build();
        when(service.searchByName("tec")).thenReturn(List.of(p1));

        mockMvc.perform(get("/products/search").param("name", "tec"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Teclado"));
    }

    @Test
    void searchByName_ShouldReturnEmptyList_WhenNoMatch() throws Exception {
        when(service.searchByName("xyz")).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/products/search").param("name", "xyz"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void create_ShouldReturn201() throws Exception {
        ProdutoDTO dto = ProdutoDTO.builder().name("Novo").price(50.0).stock(10).build();
        ProdutoModel p1 = ProdutoModel.builder().id(1L).name("Novo").price(50.0).stock(10).build();
        
        when(service.create(any(ProdutoDTO.class))).thenReturn(p1);

        mockMvc.perform(post("/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Novo"));
    }

    @Test
    void update_ShouldReturn200() throws Exception {
        ProdutoDTO dto = ProdutoDTO.builder().name("Update").build();
        ProdutoModel p1 = ProdutoModel.builder().id(1L).name("Update").price(10.0).stock(100).build();

        when(service.update(eq(1L), any(ProdutoDTO.class))).thenReturn(p1);

        mockMvc.perform(patch("/products/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Update"));
    }

    @Test
    void update_ShouldReturn404_WhenNotFound() throws Exception {
        ProdutoDTO dto = ProdutoDTO.builder().name("Update").build();
        when(service.update(eq(1L), any(ProdutoDTO.class))).thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));

        mockMvc.perform(patch("/products/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isNotFound());
    }

    @Test
    void delete_ShouldReturn204() throws Exception {
        doNothing().when(service).delete(1L);

        mockMvc.perform(delete("/products/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void delete_ShouldReturn404_WhenNotFound() throws Exception {
        doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND)).when(service).delete(1L);

        mockMvc.perform(delete("/products/1"))
                .andExpect(status().isNotFound());
    }
}
