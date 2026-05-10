package com.ccufcg.devops261.controller;

import com.ccufcg.devops261.service.PedidoService;
import com.ccufcg.devops261.model.PedidoModel;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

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
}