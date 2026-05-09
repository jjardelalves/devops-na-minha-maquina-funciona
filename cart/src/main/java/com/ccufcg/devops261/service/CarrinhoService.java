package com.ccufcg.devops261.service;

import com.ccufcg.devops261.config.ApiRoutes;
import com.ccufcg.devops261.dto.ProdutoDTO;
import com.ccufcg.devops261.model.CarrinhoModel;
import com.ccufcg.devops261.repository.CarrinhoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CarrinhoService {

    private final CarrinhoRepository repository;
    private final RestTemplate restTemplate;

    public List<CarrinhoModel> findByUserId(Long userId) {
        return repository.findByUserId(userId);
    }

    @Transactional
    public CarrinhoModel addItem(Long userId, Long productId, Integer quantity) {
        ProdutoDTO produto;
        try {
            String url = ApiRoutes.PRODUCT_BY_ID.getFormatted(productId);
            produto = restTemplate.getForObject(url, ProdutoDTO.class);
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Erro ao buscar informações do produto no product-service");
        }

        if (produto == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Produto não encontrado");
        }

        return repository.findByUserIdAndProductId(userId, productId)
                .map(item -> {
                    item.setQuantity(item.getQuantity() + quantity);
                    item.setProductName(produto.getName());
                    item.setProductPrice(produto.getPrice());
                    return repository.save(item);
                })
                .orElseGet(() -> {
                    CarrinhoModel newItem = CarrinhoModel.builder()
                            .userId(userId)
                            .productId(productId)
                            .productName(produto.getName())
                            .productPrice(produto.getPrice())
                            .quantity(quantity)
                            .build();
                    return repository.save(newItem);
                });
    }

    @Transactional
    public CarrinhoModel updateQuantity(Long userId, Long productId, Integer quantity) {
        CarrinhoModel item = repository.findByUserIdAndProductId(userId, productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Item não encontrado no carrinho"));
        item.setQuantity(quantity);
        return repository.save(item);
    }

    @Transactional
    public void removeItem(Long userId, Long productId) {
        repository.deleteByUserIdAndProductId(userId, productId);
    }

    @Transactional
    public void clearCart(Long userId) {
        repository.deleteByUserId(userId);
    }
}
