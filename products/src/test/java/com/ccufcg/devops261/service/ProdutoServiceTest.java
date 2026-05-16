package com.ccufcg.devops261.service;

import com.ccufcg.devops261.dto.ProdutoDTO;
import com.ccufcg.devops261.model.ProdutoModel;
import com.ccufcg.devops261.repository.ProdutoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProdutoServiceTest {

    @Mock
    private ProdutoRepository repository;

    @InjectMocks
    private ProdutoService service;

    private ProdutoModel mockProduto;

    @BeforeEach
    void setUp() {
        mockProduto = ProdutoModel.builder()
                .id(1L)
                .name("Produto Teste")
                .price(100.0)
                .stock(10)
                .build();
    }

    @Test
    void findAll_ShouldReturnList() {
        when(repository.findAll()).thenReturn(List.of(mockProduto));
        List<ProdutoModel> result = service.findAll();
        assertEquals(1, result.size());
        assertEquals("Produto Teste", result.get(0).getName());
    }

    @Test
    void findById_ShouldReturnProduct() {
        when(repository.findById(1L)).thenReturn(Optional.of(mockProduto));
        ProdutoModel result = service.findById(1L);
        assertNotNull(result);
        assertEquals(1L, result.getId());
    }

    @Test
    void findById_ShouldThrowNotFound() {
        when(repository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(ResponseStatusException.class, () -> service.findById(1L));
    }

    @Test
    void create_ShouldSaveProduct() {
        ProdutoDTO dto = ProdutoDTO.builder().name("Novo").price(50.0).stock(5).build();
        when(repository.save(any(ProdutoModel.class))).thenAnswer(i -> i.getArgument(0));

        ProdutoModel result = service.create(dto);
        assertEquals("Novo", result.getName());
        verify(repository).save(any(ProdutoModel.class));
    }

    @Test
    void update_ShouldModifyFields() {
        ProdutoDTO dto = ProdutoDTO.builder().name("Update").price(200.0).build();
        when(repository.findById(1L)).thenReturn(Optional.of(mockProduto));
        when(repository.save(any(ProdutoModel.class))).thenAnswer(i -> i.getArgument(0));

        ProdutoModel result = service.update(1L, dto);
        assertEquals("Update", result.getName());
        assertEquals(200.0, result.getPrice());
        assertEquals(10, result.getStock()); // Mantém o original
    }

    @Test
    void delete_ShouldCallRepository() {
        when(repository.findById(1L)).thenReturn(Optional.of(mockProduto));
        service.delete(1L);
        verify(repository).deleteById(1L);
    }
}
