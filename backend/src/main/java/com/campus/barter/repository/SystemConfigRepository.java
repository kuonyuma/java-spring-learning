package com.campus.barter.repository;

import com.campus.barter.entity.SystemConfig;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SystemConfigRepository extends JpaRepository<SystemConfig, String> {

    List<SystemConfig> findAllByOrderByConfigKeyAsc();
}
