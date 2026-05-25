package com.ccufcg.devops261.service;

import com.ccufcg.devops261.config.ApiRoutes;
import com.ccufcg.devops261.dto.ProdutoDTO;
import com.ccufcg.devops261.dto.ItemCarrinhoDTO;
import com.ccufcg.devops261.model.StatusPedido;
import com.ccufcg.devops261.model.ItemPedidoModel;
import com.ccufcg.devops261.model.PedidoModel;
import com.ccufcg.devops261.repository.PedidoRepository;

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
public class PedidoService{

    private final PedidoRepository pedidoRepository;
    private final RestTemplate restTemplate;

    public PedidoModel create(Long userId){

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
        PedidoModel order = createOrder(userId, itensCarrinho);
        clearCart(userId);

        return pedidoRepository.save(order);
    }

    public List<PedidoModel> findAll(){
        return pedidoRepository.findAll();
    }

    public PedidoModel findOrder(Long id){
        return pedidoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Order not found"
                ));
    }

    public List<PedidoModel> getHistory(Long userId){
        return pedidoRepository.findByUserId(userId);
    }

    public PedidoModel findUserOrder(
            Long userId,
            Long orderId
    ){

        return pedidoRepository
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

    private PedidoModel createOrder(Long userId, List<ItemCarrinhoDTO> itens){

        Double totalPrice = 0.0;
        for (ItemCarrinhoDTO item : itens) {
            totalPrice += item.getProductPrice() * item.getQuantity();
        }


        PedidoModel pedido = PedidoModel.builder()
                .userId(userId)
                .status(StatusPedido.CREATED)
                .createdAt(LocalDateTime.now())
                .totalPrice(totalPrice)
                .build();

        List<ItemPedidoModel> itensPedido = itens.stream()
                .map(item -> ItemPedidoModel.builder()
                        .productId(item.getProductId())
                        .name(item.getProductName())
                        .quantity(item.getQuantity())
                        .unitPrice(item.getProductPrice())
                        .pedido(pedido)
                        .build())
                .toList();

        pedido.setItens(itensPedido);

        return pedido;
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

    public PedidoModel advanceStatus(Long id){

        PedidoModel order = pedidoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Pedido não encontrado"
                ));

        StatusPedido nextStatus = switch (order.getStatus()){

            case CREATED -> StatusPedido.PAID;

            case PAID -> StatusPedido.SHIPPED;

            case SHIPPED -> StatusPedido.DELIVERED;

            case DELIVERED -> throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Pedido já finalizado"
            );
        };

        order.setStatus(nextStatus);

        return pedidoRepository.save(order);
    }





}