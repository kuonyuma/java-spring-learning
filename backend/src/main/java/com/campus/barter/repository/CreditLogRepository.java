package com.campus.barter.repository;

import com.campus.barter.entity.CreditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CreditLogRepository extends JpaRepository<CreditLog, Long> {

    Page<CreditLog> findByUserIdOrderByCreatedAtDescIdDesc(Long userId, Pageable pageable);
}
