package com.ccufcg.devops261.repository;

import com.ccufcg.devops261.model.CarrinhoModel;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CarrinhoRepository extends JpaRepository<CarrinhoModel, Long> {
    List<CarrinhoModel> findByUserId(Long userId);
    Optional<CarrinhoModel> findByUserIdAndProductId(Long userId, Long productId);
    void deleteByUserId(Long userId);
    void deleteByUserIdAndProductId(Long userId, Long productId);
}
