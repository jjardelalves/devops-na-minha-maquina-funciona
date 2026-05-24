package com.ccufcg.devops261.controller;

import com.ccufcg.devops261.service.OrderService;
import com.ccufcg.devops261.model.OrderModel;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderModel create(Long userId){
        return orderService.create(userId);
    }

    @PatchMapping("/{id}/status")
    public OrderModel updateStatusPay(
            @PathVariable Long id
    ){
        return orderService.advanceStatus(id);
    }

    @GetMapping
    public List<OrderModel> getOrders(){
        return orderService.findAll();
    }

    @GetMapping("/{id}")
    public OrderModel getOrder(
            @PathVariable Long id
    ){
        return orderService.findOrder(id);
    }

    @GetMapping("/users/{userId}")
    public List<OrderModel> getHistory(
            @PathVariable Long userId
    ){
        return orderService.getHistory(userId);
    }

    @GetMapping("/users/{userId}/{id}")
    public OrderModel getUserOrder(
            @PathVariable Long id,
            @PathVariable Long userId
            ){
        return orderService.findUserOrder(id, userId);
    }


}