package com.campus.barter.repository;

import com.campus.barter.entity.Enums.ExchangeStatus;
import com.campus.barter.entity.ExchangeOrder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ExchangeOrderRepository extends JpaRepository<ExchangeOrder, Long> {

    @EntityGraph(attributePaths = {"initiator", "recipient", "offerItem", "offerItem.category", "targetItem", "targetItem.category"})
    Optional<ExchangeOrder> findWithDetailsById(Long id);

    @Query("""
            select count(o) > 0 from ExchangeOrder o
            where o.status in :activeStatuses
              and ((o.offerItem.id = :itemA and o.targetItem.id = :itemB)
                or (o.offerItem.id = :itemB and o.targetItem.id = :itemA))
            """)
    boolean existsDuplicateActivePair(
            @Param("itemA") Long itemA,
            @Param("itemB") Long itemB,
            @Param("activeStatuses") Collection<ExchangeStatus> activeStatuses
    );

    @Query("""
            select count(o) from ExchangeOrder o
            where o.initiator.id = :userId
              and o.status in :activeStatuses
            """)
    long countActiveInitiatedByUser(
            @Param("userId") Long userId,
            @Param("activeStatuses") Collection<ExchangeStatus> activeStatuses
    );

    @Query("""
            select count(o) > 0 from ExchangeOrder o
            where o.status in :activeStatuses
              and (o.offerItem.id = :itemId or o.targetItem.id = :itemId)
            """)
    boolean existsActiveOrderForItem(
            @Param("itemId") Long itemId,
            @Param("activeStatuses") Collection<ExchangeStatus> activeStatuses
    );

    @Query("""
            select o from ExchangeOrder o
            where o.status = :status
              and o.id <> :excludeOrderId
              and (o.offerItem.id in :itemIds or o.targetItem.id in :itemIds)
            """)
    List<ExchangeOrder> findCompetingOrders(
            @Param("status") ExchangeStatus status,
            @Param("excludeOrderId") Long excludeOrderId,
            @Param("itemIds") Collection<Long> itemIds
    );

    @Query("""
            select o from ExchangeOrder o
            where o.status = :status
              and (o.offerItem.id = :itemId or o.targetItem.id = :itemId)
            """)
    List<ExchangeOrder> findByStatusAndInvolvingItem(
            @Param("status") ExchangeStatus status,
            @Param("itemId") Long itemId
    );

    @Query("""
            select o from ExchangeOrder o
            where (:roleFilter = 'ALL' and (o.initiator.id = :userId or o.recipient.id = :userId)
                or :roleFilter = 'INITIATOR' and o.initiator.id = :userId
                or :roleFilter = 'RECIPIENT' and o.recipient.id = :userId)
              and (:status is null or o.status = :status)
            order by o.updatedAt desc
            """)
    Page<ExchangeOrder> findMyOrders(
            @Param("userId") Long userId,
            @Param("roleFilter") String roleFilter,
            @Param("status") ExchangeStatus status,
            Pageable pageable
    );

    @Query("""
            select o from ExchangeOrder o
            where (:status is null or o.status = :status)
              and (:disputeOnly = false or o.disputeFlag = true)
              and (:keyword is null or :keyword = ''
                or lower(o.orderNo) like lower(concat('%', :keyword, '%'))
                or lower(o.initiator.nickname) like lower(concat('%', :keyword, '%'))
                or lower(o.recipient.nickname) like lower(concat('%', :keyword, '%'))
                or lower(o.offerItem.title) like lower(concat('%', :keyword, '%'))
                or lower(o.targetItem.title) like lower(concat('%', :keyword, '%')))
            order by o.createdAt desc
            """)
    Page<ExchangeOrder> adminSearchOrders(
            @Param("status") ExchangeStatus status,
            @Param("disputeOnly") boolean disputeOnly,
            @Param("keyword") String keyword,
            Pageable pageable
    );

    List<ExchangeOrder> findByStatusAndCreatedAtBefore(ExchangeStatus status, LocalDateTime cutoff);

    List<ExchangeOrder> findByStatusInAndUpdatedAtBefore(Collection<ExchangeStatus> statuses, LocalDateTime cutoff);

    List<ExchangeOrder> findByStatusAndCreditSettledFalseAndCompletedAtBefore(ExchangeStatus status, LocalDateTime cutoff);

    long countByStatus(ExchangeStatus status);

    long countByDisputeFlagTrueAndStatusIn(Collection<ExchangeStatus> statuses);

    List<ExchangeOrder> findByCreatedAtGreaterThanEqualOrderByCreatedAtAsc(LocalDateTime start);

    @Query("""
            select o.targetItem.category.name, count(o.id)
            from ExchangeOrder o
            where o.status = :completedStatus
            group by o.targetItem.category.name
            order by count(o.id) desc
            """)
    List<Object[]> countCompletedExchangesByCategory(@Param("completedStatus") ExchangeStatus completedStatus);
}
