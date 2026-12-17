package com.campus.barter.repository;

import com.campus.barter.entity.Enums.ConditionLevel;
import com.campus.barter.entity.Enums.ItemStatus;
import com.campus.barter.entity.Item;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ItemRepository extends JpaRepository<Item, Long> {

    @EntityGraph(attributePaths = {"owner", "category", "ownTags", "desiredTags"})
    Optional<Item> findWithDetailsByIdAndDeletedFalse(Long id);

    @EntityGraph(attributePaths = {"owner", "category", "ownTags", "desiredTags"})
    Optional<Item> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"owner", "category", "ownTags", "desiredTags"})
    List<Item> findByOwnerIdAndStatusAndDeletedFalse(Long ownerId, ItemStatus status);

    @EntityGraph(attributePaths = {"owner", "category", "ownTags", "desiredTags"})
    List<Item> findByStatusAndDeletedFalse(ItemStatus status);

    @EntityGraph(attributePaths = {"owner", "category", "ownTags", "desiredTags"})
    List<Item> findByStatusAndDeletedFalseAndOwnerIdNot(ItemStatus status, Long ownerId);

    long countByStatusAndDeletedFalse(ItemStatus status);

    long countByDeletedFalse();

    long countByCategoryIdAndDeletedFalse(Long categoryId);

    @Query("""
            select distinct i from Item i
            left join i.ownTags ot
            left join i.desiredTags dt
            where i.deleted = false
              and i.status = :status
              and (:categoryId is null or i.category.id = :categoryId)
              and (:conditionLevel is null or i.conditionLevel = :conditionLevel)
              and (:tagId is null or ot.id = :tagId or dt.id = :tagId)
              and (:keyword is null or :keyword = ''
                or lower(i.title) like lower(concat('%', :keyword, '%'))
                or lower(i.description) like lower(concat('%', :keyword, '%'))
                or lower(i.desiredDesc) like lower(concat('%', :keyword, '%'))
                or lower(coalesce(ot.name, '')) like lower(concat('%', :keyword, '%'))
                or lower(coalesce(dt.name, '')) like lower(concat('%', :keyword, '%')))
            """)
    Page<Item> searchPlaza(
            @Param("status") ItemStatus status,
            @Param("categoryId") Long categoryId,
            @Param("conditionLevel") ConditionLevel conditionLevel,
            @Param("tagId") Long tagId,
            @Param("keyword") String keyword,
            Pageable pageable
    );

    @Query("""
            select i from Item i
            where i.deleted = false
              and i.owner.id = :ownerId
              and (:status is null or i.status = :status)
            order by i.updatedAt desc
            """)
    Page<Item> findMyItems(
            @Param("ownerId") Long ownerId,
            @Param("status") ItemStatus status,
            Pageable pageable
    );

    @Query("""
            select i from Item i
            where i.deleted = false
              and (:status is null or i.status = :status)
              and (:categoryId is null or i.category.id = :categoryId)
              and (:keyword is null or :keyword = ''
                or lower(i.title) like lower(concat('%', :keyword, '%'))
                or lower(i.owner.nickname) like lower(concat('%', :keyword, '%'))
                or lower(i.owner.studentNo) like lower(concat('%', :keyword, '%')))
            order by i.createdAt desc
            """)
    Page<Item> adminSearchItems(
            @Param("status") ItemStatus status,
            @Param("categoryId") Long categoryId,
            @Param("keyword") String keyword,
            Pageable pageable
    );

    @Query("""
            select i.category.id, i.category.name, count(i.id)
            from Item i
            where i.deleted = false
            group by i.category.id, i.category.name
            order by count(i.id) desc
            """)
    List<Object[]> countItemsByCategory();
}
