package com.campus.barter.repository;

import com.campus.barter.entity.Announcement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AnnouncementRepository extends JpaRepository<Announcement, Long> {

    List<Announcement> findByEnabledTrueOrderByPinnedDescCreatedAtDesc();

    List<Announcement> findAllByOrderByPinnedDescCreatedAtDesc();
}
