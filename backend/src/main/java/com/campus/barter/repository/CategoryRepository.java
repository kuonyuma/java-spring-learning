package com.campus.barter.repository;

import com.campus.barter.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    List<Category> findAllByOrderBySortOrderAscIdAsc();

    List<Category> findByEnabledTrueOrderBySortOrderAscIdAsc();

    Optional<Category> findByName(String name);

    boolean existsByName(String name);
}
