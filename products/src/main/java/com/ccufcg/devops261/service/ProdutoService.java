package com.ccufcg.devops261.service;

import com.ccufcg.devops261.dto.ProdutoDTO;
import com.ccufcg.devops261.model.ProdutoModel;
import com.ccufcg.devops261.repository.ProdutoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProdutoService {

    private final ProdutoRepository repository;

    public List<ProdutoModel> findAll() {
        return repository.findAll();
    }

    public ProdutoModel findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Produto não encontrado"));
    }

    public List<ProdutoModel> searchByName(String name) {
        return repository.findByNameContainingIgnoreCase(name);
    }

    public ProdutoModel create(ProdutoDTO dto) {
        ProdutoModel produto = ProdutoModel.builder()
                .name(dto.getName())
                .description(dto.getDescription())
                .price(dto.getPrice())
                .stock(dto.getStock())
                .build();
        return repository.save(produto);
    }

    public ProdutoModel update(Long id, ProdutoDTO dto) {
        ProdutoModel produto = findById(id);

        if (dto.getName() != null) {
            produto.setName(dto.getName());
        }

        if (dto.getDescription() != null) {
            produto.setDescription(dto.getDescription());
        }

        if (dto.getPrice() != null) {
            produto.setPrice(dto.getPrice());
        }

        if (dto.getStock() != null) {
            produto.setStock(dto.getStock());
        }

        return repository.save(produto);
    }

    public void delete(Long id) {
        findById(id);
        repository.deleteById(id);
    }
}
