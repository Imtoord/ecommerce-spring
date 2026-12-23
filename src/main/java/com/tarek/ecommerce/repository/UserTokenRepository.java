package com.tarek.ecommerce.repository;

import com.tarek.ecommerce.entity.UserToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserTokenRepository extends JpaRepository<UserToken, Long> {

    boolean existsByToken(String token);

    Optional<UserToken> findByToken(String token);

    void deleteByToken(String token);

    void deleteByUserId(Long userId);
}
