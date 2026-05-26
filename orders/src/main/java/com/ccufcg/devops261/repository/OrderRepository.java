package com.ccufcg.devops261.repository;

import com.ccufcg.devops261.model.OrderModel;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<OrderModel, Long>{
    List<OrderModel> findByUserId(Long userId);
    Optional<OrderModel> findByIdAndUserId(
            Long id,
            Long userId
    );
}