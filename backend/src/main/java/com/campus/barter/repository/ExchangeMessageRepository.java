package com.campus.barter.repository;

import com.campus.barter.entity.ExchangeMessage;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExchangeMessageRepository extends JpaRepository<ExchangeMessage, Long> {

    @EntityGraph(attributePaths = {"sender"})
    List<ExchangeMessage> findByOrderIdOrderByCreatedAtAscIdAsc(Long orderId);
}
