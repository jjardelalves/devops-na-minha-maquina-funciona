package com.ccufcg.devops261.controller;

import com.ccufcg.devops261.model.CarrinhoModel;
import com.ccufcg.devops261.service.CarrinhoService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/cart")
@RequiredArgsConstructor
public class CarrinhoController {

    private final CarrinhoService service;

    @GetMapping("/{userId}")
    public List<CarrinhoModel> findByUserId(@PathVariable Long userId) {
        return service.findByUserId(userId);
    }

    @PostMapping("/{userId}/{productId}")
    @ResponseStatus(HttpStatus.CREATED)
    public CarrinhoModel addItem(@PathVariable Long userId, @PathVariable Long productId, @RequestBody(required = false) Map<String, Integer> body) {
        Integer quantity = (body != null && body.containsKey("quantity")) ? body.get("quantity") : 1;
        return service.addItem(userId, productId, quantity);
    }

    @PatchMapping("/{userId}/{productId}")
    public CarrinhoModel updateQuantity(@PathVariable Long userId, @PathVariable Long productId, @RequestBody Map<String, Integer> body) {
        Integer quantity = body.get("quantity");
        if (quantity == null) {
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.BAD_REQUEST, "Quantidade é obrigatória");
        }
        return service.updateQuantity(userId, productId, quantity);
    }

    @DeleteMapping("/{userId}/{productId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeItem(@PathVariable Long userId, @PathVariable Long productId) {
        service.removeItem(userId, productId);
    }

    @DeleteMapping("/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void clearCart(@PathVariable Long userId) {
        service.clearCart(userId);
    }
}
