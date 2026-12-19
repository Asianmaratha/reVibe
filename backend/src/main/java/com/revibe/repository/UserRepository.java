package com.revibe.repository;

import com.revibe.entity.User;
import com.revibe.enums.Role;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    /** A verified phone number belongs to exactly one account. */
    boolean existsByPhoneAndPhoneVerifiedTrueAndIdNot(String phone, Long id);

    long countByRole(Role role);

    @Query("""
            select u from User u
            where (:q is null or lower(u.fullName) like lower(concat('%', :q, '%'))
                   or lower(u.email) like lower(concat('%', :q, '%')))
            """)
    Page<User> search(@Param("q") String q, Pageable pageable);

    @Query("""
            select year(u.createdAt), month(u.createdAt), count(u) from User u
            where u.createdAt >= :from
            group by year(u.createdAt), month(u.createdAt)
            """)
    List<Object[]> signupsByMonth(@Param("from") LocalDateTime from);
}
