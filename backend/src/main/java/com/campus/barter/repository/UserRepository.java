package com.campus.barter.repository;

import com.campus.barter.entity.Enums.CertStatus;
import com.campus.barter.entity.Enums.Role;
import com.campus.barter.entity.Enums.UserStatus;
import com.campus.barter.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByStudentNo(String studentNo);

    boolean existsByStudentNo(String studentNo);

    long countByRole(Role role);

    long countByCertStatus(CertStatus certStatus);

    List<User> findByRoleAndCreatedAtGreaterThanEqualOrderByCreatedAtAsc(Role role, LocalDateTime start);

    List<User> findByRole(Role role);

    @Query("""
            select u from User u
            where (:keyword is null or :keyword = ''
                or lower(u.studentNo) like lower(concat('%', :keyword, '%'))
                or lower(u.nickname) like lower(concat('%', :keyword, '%'))
                or lower(coalesce(u.realName, '')) like lower(concat('%', :keyword, '%'))
                or lower(coalesce(u.phone, '')) like lower(concat('%', :keyword, '%')))
              and (:status is null or u.status = :status)
              and (:certStatus is null or u.certStatus = :certStatus)
              and (:role is null or u.role = :role)
            """)
    Page<User> searchUsers(
            @Param("keyword") String keyword,
            @Param("status") UserStatus status,
            @Param("certStatus") CertStatus certStatus,
            @Param("role") Role role,
            Pageable pageable
    );
}
