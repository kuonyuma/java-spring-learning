package com.campus.barter.repository;

import com.campus.barter.entity.Tag;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TagRepository extends JpaRepository<Tag, Long> {

    List<Tag> findAllByOrderBySortOrderAscIdAsc();

    List<Tag> findByEnabledTrueOrderBySortOrderAscIdAsc();

    List<Tag> findByEnabledTrueAndCategoryIdOrderBySortOrderAscIdAsc(Long categoryId);

    Optional<Tag> findByName(String name);

    boolean existsByName(String name);
}
