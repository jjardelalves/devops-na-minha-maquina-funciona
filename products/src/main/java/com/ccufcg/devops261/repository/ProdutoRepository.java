package com.ccufcg.devops261.repository;

import com.ccufcg.devops261.model.ProdutoModel;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ProdutoRepository extends JpaRepository<ProdutoModel, Long> {
    List<ProdutoModel> findByNameContainingIgnoreCase(String name);
    List<ProdutoModel> findByDescriptionContainingIgnoreCase(String description);
}
