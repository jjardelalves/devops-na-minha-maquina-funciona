package com.ccufcg.devops261.repository;

import com.ccufcg.devops261.model.PedidoModel;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PedidoRepository extends JpaRepository<PedidoModel, Long>{
    List<PedidoModel> findByUserId(Long userId);
    Optional<PedidoModel> findByIdAndUserId(
            Long id,
            Long userId
    );
}