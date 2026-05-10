package com.ccufcg.devops261.controller;

import com.ccufcg.devops261.service.PedidoService;
import com.ccufcg.devops261.model.PedidoModel;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/orders")
@RequiredArgsConstructor
public class PedidoController {

    private final PedidoService pedidoService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PedidoModel create(Long userId){
        return pedidoService.create(userId);
    }

    @PatchMapping("/{id}/status")
    public PedidoModel updateStatusPay(
            @PathVariable Long id
    ){
        return pedidoService.advanceStatus(id);
    }

    @GetMapping
    public List<PedidoModel> getOrders(){
        return pedidoService.findAll();
    }

    @GetMapping("/{id}")
    public PedidoModel getOrder(
            @PathVariable Long id
    ){
        return pedidoService.findOrder(id);
    }

    @GetMapping("/users/{userId}")
    public List<PedidoModel> getHistory(
            @PathVariable Long userId
    ){
        return pedidoService.getHistory(userId);
    }

    @GetMapping("/users/{userId}/{id}")
    public PedidoModel getUserOrder(
            @PathVariable Long id,
            @PathVariable Long userId
            ){
        return pedidoService.findUserOrder(id, userId);
    }


}