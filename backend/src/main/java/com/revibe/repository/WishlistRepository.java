package com.revibe.repository;

import com.revibe.entity.Wishlist;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WishlistRepository extends JpaRepository<Wishlist, Long> {

    @Query("select w from Wishlist w where w.user.id = :userId")
    Optional<Wishlist> findByUserId(@Param("userId") Long userId);
}
