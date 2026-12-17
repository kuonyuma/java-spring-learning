package com.campus.barter.repository;

import com.campus.barter.entity.ItemFavorite;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ItemFavoriteRepository extends JpaRepository<ItemFavorite, Long> {

    boolean existsByUserIdAndItemId(Long userId, Long itemId);

    Optional<ItemFavorite> findByUserIdAndItemId(Long userId, Long itemId);

    @EntityGraph(attributePaths = {"item", "item.owner", "item.category", "item.ownTags", "item.desiredTags"})
    Page<ItemFavorite> findByUserIdAndItemDeletedFalseOrderByCreatedAtDesc(Long userId, Pageable pageable);

    List<ItemFavorite> findByUserId(Long userId);
}
