package com.ccufcg.devops261.controller;

import com.ccufcg.devops261.dto.ProdutoDTO;
import com.ccufcg.devops261.model.ProdutoModel;
import com.ccufcg.devops261.service.ProdutoService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/products")
@RequiredArgsConstructor
public class ProdutoController {

    private final ProdutoService service;

    @GetMapping
    public List<ProdutoModel> findAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public ProdutoModel findById(@PathVariable Long id) {
        return service.findById(id);
    }

    @GetMapping("/search")
    public List<ProdutoModel> searchByName(@RequestParam String name) {
        return service.searchByName(name);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProdutoModel create(@RequestBody ProdutoDTO dto) {
        return service.create(dto);
    }

    @PatchMapping("/{id}")
    public ProdutoModel update(@PathVariable Long id, @RequestBody ProdutoDTO dto) {
        return service.update(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
