package com.campus.barter.repository;

import com.campus.barter.entity.Enums.ReviewStatus;
import com.campus.barter.entity.ExchangeReview;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ExchangeReviewRepository extends JpaRepository<ExchangeReview, Long> {

    @EntityGraph(attributePaths = {"reviewer", "reviewee"})
    List<ExchangeReview> findByOrderIdOrderByCreatedAtAsc(Long orderId);

    boolean existsByOrderIdAndReviewerId(Long orderId, Long reviewerId);

    Optional<ExchangeReview> findByOrderIdAndReviewerId(Long orderId, Long reviewerId);

    long countByOrderId(Long orderId);

    @EntityGraph(attributePaths = {"reviewer", "reviewee"})
    Page<ExchangeReview> findByRevieweeIdAndStatusOrderByCreatedAtDesc(Long revieweeId, ReviewStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"reviewer", "reviewee"})
    @Query("""
            select r from ExchangeReview r
            where (:status is null or r.status = :status)
              and (:keyword is null or :keyword = ''
                or lower(coalesce(r.comment, '')) like lower(concat('%', :keyword, '%'))
                or lower(r.reviewer.nickname) like lower(concat('%', :keyword, '%'))
                or lower(r.reviewee.nickname) like lower(concat('%', :keyword, '%')))
            order by r.createdAt desc
            """)
    Page<ExchangeReview> adminSearchReviews(
            @Param("status") ReviewStatus status,
            @Param("keyword") String keyword,
            Pageable pageable
    );
}
