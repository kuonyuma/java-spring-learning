package com.campus.barter.repository;

import com.campus.barter.entity.Enums.ReportStatus;
import com.campus.barter.entity.Enums.ReportTargetType;
import com.campus.barter.entity.ReportRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReportRecordRepository extends JpaRepository<ReportRecord, Long> {

    @EntityGraph(attributePaths = {"reporter"})
    Page<ReportRecord> findByReporterIdOrderByCreatedAtDesc(Long reporterId, Pageable pageable);

    long countByStatus(ReportStatus status);

    @EntityGraph(attributePaths = {"reporter"})
    @Query("""
            select r from ReportRecord r
            where (:status is null or r.status = :status)
              and (:targetType is null or r.targetType = :targetType)
            order by r.createdAt desc
            """)
    Page<ReportRecord> adminSearchReports(
            @Param("status") ReportStatus status,
            @Param("targetType") ReportTargetType targetType,
            Pageable pageable
    );
}
