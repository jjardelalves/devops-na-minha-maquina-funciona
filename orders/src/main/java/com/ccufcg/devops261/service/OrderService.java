package com.ccufcg.devops261.service;

import com.ccufcg.devops261.config.ApiRoutes;
import com.ccufcg.devops261.dto.ProdutoDTO;
import com.ccufcg.devops261.dto.ItemCarrinhoDTO;
import com.ccufcg.devops261.model.StatusOrder;
import com.ccufcg.devops261.model.ItemOrderModel;
import com.ccufcg.devops261.model.OrderModel;
import com.ccufcg.devops261.repository.OrderRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Arrays;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class OrderService{

    private final OrderRepository orderRepository;
    private final RestTemplate restTemplate;

    public OrderModel create(Long userId){

        ItemCarrinhoDTO[] itens = restTemplate.getForObject(
                ApiRoutes.CART_BY_USER.getFormatted(userId),
                ItemCarrinhoDTO[].class
        );

        List<ItemCarrinhoDTO> itensCarrinho = Arrays.asList(itens);

        if (itensCarrinho.isEmpty()){
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cart empty"
            );
        }
        if (!hasEnoughStock(itensCarrinho)){
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Insufficient stock"
            );
        }

        debitInventory(itensCarrinho);
        OrderModel order = createOrder(userId, itensCarrinho);
        clearCart(userId);

        return orderRepository.save(order);
    }

    public List<OrderModel> findAll(){
        return orderRepository.findAll();
    }

    public OrderModel findOrder(Long id){
        return orderRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Order not found"
                ));
    }

    public List<OrderModel> getHistory(Long userId){
        return orderRepository.findByUserId(userId);
    }

    public OrderModel findUserOrder(
            Long userId,
            Long orderId
    ){

        return orderRepository
                .findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Order not found"
                ));
    }

    private boolean hasEnoughStock(List<ItemCarrinhoDTO> itens){
        for (ItemCarrinhoDTO item : itens){
            ProdutoDTO produto = restTemplate.getForObject(
                    ApiRoutes.PRODUCT_BY_ID.getFormatted(item.getProductId()),
                    ProdutoDTO.class
            );

            if (produto.getStock() < item.getQuantity()) {
                return false;
            }
        }
        return true;
    }

    private OrderModel createOrder(Long userId, List<ItemCarrinhoDTO> itens){

        Double totalPrice = 0.0;
        for (ItemCarrinhoDTO item : itens) {
            totalPrice += item.getProductPrice() * item.getQuantity();
        }


        OrderModel order = OrderModel.builder()
                .userId(userId)
                .status(StatusOrder.CREATED)
                .createdAt(LocalDateTime.now())
                .totalPrice(totalPrice)
                .build();

        List<ItemOrderModel> itensOrder = itens.stream()
                .map(item -> ItemOrderModel.builder()
                        .productId(item.getProductId())
                        .name(item.getProductName())
                        .quantity(item.getQuantity())
                        .unitPrice(item.getProductPrice())
                        .order(order)
                        .build())
                .toList();

        order.setItens(itensOrder);

        return order;
    }

    private void debitInventory(List<ItemCarrinhoDTO> itens) {

        for (ItemCarrinhoDTO item : itens) {

            ProdutoDTO produto = restTemplate.getForObject(
                    ApiRoutes.PRODUCT_BY_ID.getFormatted(item.getProductId()),
                    ProdutoDTO.class
            );

            if (produto == null) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Produto não encontrado"
                );
            }

            produto.setStock(
                    produto.getStock() - item.getQuantity()
            );

            restTemplate.exchange(
                    ApiRoutes.PRODUCT_BY_ID.getFormatted(item.getProductId()),
                    HttpMethod.PATCH,
                    new HttpEntity<>(produto),
                    ProdutoDTO.class
            );
        }
    }

    private void clearCart(Long userId) {
        restTemplate.delete(
                ApiRoutes.CART_BY_USER.getFormatted(userId)
        );
    }

    public OrderModel advanceStatus(Long id){

        OrderModel order = orderRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Order não encontrado"
                ));

        StatusOrder nextStatus = switch (order.getStatus()){

            case CREATED -> StatusOrder.PAID;

            case PAID -> StatusOrder.SHIPPED;

            case SHIPPED -> StatusOrder.DELIVERED;

            case DELIVERED -> throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Order já finalizado"
            );
        };

        order.setStatus(nextStatus);

        return orderRepository.save(order);
    }





}